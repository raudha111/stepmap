
package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewConfiguration;

import java.util.ArrayList;
import java.util.List;

import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.utils.MapCoordinateTransformer;

public class FloorPlanView extends View {

    private static final String TAG = "FloorPlanView";
    private static final float GRID_SPACING_ORIGINAL = 200f;
    private static final float ORIGINAL_IMAGE_WIDTH = 6069f;
    private static final float ORIGINAL_IMAGE_HEIGHT = 4233f;
    private static final float MAX_ZOOM = 5f;

    private Bitmap floorPlan;
    private Paint imagePaint;
    private Paint gridPaint;
    private Paint nodeFillPaint;
    private Paint nodeOutlinePaint;
    private Paint pathLinePaint;

    private final List<Node> pathNodes = new ArrayList<>();
    private final List<List<Node>> savedPathSegments = new ArrayList<>();
    private final List<Node> nodes = new ArrayList<>();

    private Node userPosition;
    private boolean userPositionPlacementEnabled = false;
    private OnUserPositionPlacedListener userPositionPlacedListener;

    private final Matrix imageMatrix = new Matrix();
    private final RectF imageBounds = new RectF();
    private final RectF viewportBounds = new RectF();

    private MapMetadata mapMetadata;
    private MapCoordinateTransformer coordinateTransformer;
    private ScaleGestureDetector scaleDetector;

    private float fitScale = 1f;
    private float currentScale = 1f;
    private float lastTouchX;
    private float lastTouchY;
    private boolean nodePlacementEnabled = false;

    private float downX;
    private float downY;

    private int touchSlop;
    private boolean gestureMoved = false;

    private OnNodePlacedListener nodePlacedListener;
    private OnNodeSelectedListener nodeSelectedListener;

    public interface OnNodePlacedListener {
        void onNodePlaced(MapCoordinate coordinate);
    }

    public interface OnNodeSelectedListener {
        void onNodeSelected(Node node);
    }

    public interface OnUserPositionPlacedListener {
        void onUserPositionPlaced(MapCoordinate coordinate);
    }

    public void setOnNodePlacedListener(OnNodePlacedListener listener) {
        nodePlacedListener = listener;

    }

    public void setOnNodeSelectedListener(OnNodeSelectedListener listener) {
        nodeSelectedListener = listener;
    }

    public void setOnUserPositionPlacedListener(
            OnUserPositionPlacedListener listener
    ) {
        userPositionPlacedListener = listener;
    }

    public void setUserPositionPlacementEnabled(boolean enabled) {
        userPositionPlacementEnabled = enabled;
    }

    public void setUserPosition(Node userPosition) {
        this.userPosition = userPosition;
        invalidate();
    }

    public void setNodePlacementEnabled(boolean enabled) {
        nodePlacementEnabled = enabled;
    }

    public void setNodes(List<Node> nodes) {

        this.nodes.clear();

        if (nodes != null) {
            this.nodes.addAll(nodes);
        }

        invalidate();
    }

    public void setPathNodes(List<Node> pathNodes) {

        this.pathNodes.clear();

        if (pathNodes != null) {
            this.pathNodes.addAll(pathNodes);
        }

        invalidate();
    }

    public void setSavedPathSegments(List<List<Node>> paths) {

        savedPathSegments.clear();

        if (paths != null) {
            for (List<Node> path : paths) {
                if (path != null && !path.isEmpty()) {
                    savedPathSegments.add(new ArrayList<>(path));
                }
            }
        }

        invalidate();
    }

    private Node findNodeAt(float touchX, float touchY) {

        float hitRadius = 28f * getResources()
                .getDisplayMetrics().density;

        for (int i = nodes.size() - 1; i >= 0; i--) {

            Node node = nodes.get(i);

            // Pending marker is not a saved node.
            if ("__PENDING__".equals(node.getNodeId())) {
                continue;
            }

            PointF bitmapPosition = getBitmapPosition(node.getCoordinate());

            // Null safety
            if (bitmapPosition == null) {
                continue;
            }

            float[] screenPosition = {
                    bitmapPosition.x,
                    bitmapPosition.y
            };

            imageMatrix.mapPoints(screenPosition);

            float dx = touchX - screenPosition[0];
            float dy = touchY - screenPosition[1];

            if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                return node;
            }
        }

        return null;
    }

    public FloorPlanView(Context context, AttributeSet attrs) {
        super(context, attrs);

        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        //Image Paint
        imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        imagePaint.setFilterBitmap(true);

        // Grid Paint
        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.GRAY);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setAlpha(120);

        // Node Paint
        float density = getResources().getDisplayMetrics().density;

        nodeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        nodeFillPaint.setColor(Color.rgb(112, 67, 225));
        nodeFillPaint.setStyle(Paint.Style.FILL);

        nodeOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        nodeOutlinePaint.setColor(Color.WHITE);
        nodeOutlinePaint.setStyle(Paint.Style.STROKE);
        nodeOutlinePaint.setStrokeWidth(2f * density);

        pathLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pathLinePaint.setColor(Color.rgb(74, 144, 226));
        pathLinePaint.setStyle(Paint.Style.STROKE);
        pathLinePaint.setStrokeWidth(4f * density);
        pathLinePaint.setStrokeCap(Paint.Cap.ROUND);
        pathLinePaint.setStrokeJoin(Paint.Join.ROUND);

        mapMetadata = new MapMetadata(
                ORIGINAL_IMAGE_WIDTH,
                ORIGINAL_IMAGE_HEIGHT,
                0.054834,
                false
        );

        coordinateTransformer = new MapCoordinateTransformer(mapMetadata);

        scaleDetector = new ScaleGestureDetector(
                context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        float factor = detector.getScaleFactor();

                        float newScale = currentScale * factor;
                        float minScale = fitScale;
                        float maxScale = fitScale * MAX_ZOOM;

                        newScale = Math.max(minScale,
                                Math.min(newScale, maxScale));

                        float adjustedFactor = newScale / currentScale;

                        imageMatrix.postScale(
                                adjustedFactor,
                                adjustedFactor,
                                detector.getFocusX(),
                                detector.getFocusY()
                        );

                        currentScale = newScale;
                        clampImagePosition();
                        invalidate();

                        return true;
                    }
                }
        );

        loadFloorPlan();
    }

    private void loadFloorPlan() {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        options.inSampleSize = 2;

        floorPlan = BitmapFactory.decodeResource(
                getResources(),
                R.drawable.floor_plan_redraw,
                options
        );

        if (floorPlan != null) {
            Log.d(TAG, "Decoded bitmap: "
                    + floorPlan.getWidth() + " x " + floorPlan.getHeight());

            Log.d(TAG, "Bitmap memory: "
                    + floorPlan.getByteCount() / (1024 * 1024) + " MB");
        } else {
            Log.e(TAG, "Failed to decode floor plan.");
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        if (floorPlan == null || w == 0 || h == 0) {
            return;
        }

        resetZoom();
    }

    private void resetZoom() {
        if (floorPlan == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }

        float scaleX = (float) getWidth() / floorPlan.getWidth();
        float scaleY = (float) getHeight() / floorPlan.getHeight();

        fitScale = Math.min(scaleX, scaleY);
        currentScale = fitScale;

        float imageWidth = floorPlan.getWidth() * fitScale;
        float imageHeight = floorPlan.getHeight() * fitScale;

        float left = (getWidth() - imageWidth) / 2f;
        float top = (getHeight() - imageHeight) / 2f;

        imageMatrix.reset();
        imageMatrix.setScale(fitScale, fitScale);
        imageMatrix.postTranslate(left, top);

        invalidate();
    }

    private void clampImagePosition() {
        imageMatrix.mapRect(
                imageBounds,
                new RectF(0, 0, floorPlan.getWidth(), floorPlan.getHeight())
        );

        float dx = 0;
        float dy = 0;

        if (imageBounds.width() <= getWidth()) {
            dx = (getWidth() - imageBounds.width()) / 2f
                    - imageBounds.left;
        } else if (imageBounds.left > 0) {
            dx = -imageBounds.left;
        } else if (imageBounds.right < getWidth()) {
            dx = getWidth() - imageBounds.right;
        }

        if (imageBounds.height() <= getHeight()) {
            dy = (getHeight() - imageBounds.height()) / 2f
                    - imageBounds.top;
        } else if (imageBounds.top > 0) {
            dy = -imageBounds.top;
        } else if (imageBounds.bottom < getHeight()) {
            dy = getHeight() - imageBounds.bottom;
        }

        imageMatrix.postTranslate(dx, dy);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (floorPlan == null) {
            return;
        }

        canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());

        canvas.drawBitmap(floorPlan, imageMatrix, imagePaint);

        canvas.save();
        canvas.concat(imageMatrix);

        float gridSpacingX = GRID_SPACING_ORIGINAL
                * floorPlan.getWidth() / ORIGINAL_IMAGE_WIDTH;

        float gridSpacingY = GRID_SPACING_ORIGINAL
                * floorPlan.getHeight() / ORIGINAL_IMAGE_HEIGHT;

        // Draw vertical grid lines.
        for (float x = 0; x <= floorPlan.getWidth(); x += gridSpacingX) {
            canvas.drawLine(
                    x, 0,
                    x, floorPlan.getHeight(),
                    gridPaint
            );
        }

        // Draw horizontal grid lines.
        for (float y = 0; y <= floorPlan.getHeight(); y += gridSpacingY) {
            canvas.drawLine(
                    0, y,
                    floorPlan.getWidth(), y,
                    gridPaint
            );
        }

        canvas.restore();

        // Draw path lines first so node markers appear above them.
        drawPathLines(canvas);

        // Draw so node markers appear above them.
        drawNodeMarkers(canvas);

        // Draw user position marker
        drawUserPositionMarker(canvas);

        canvas.restore();
    }

    public PointF getBitmapPosition(MapCoordinate coordinate) {
        if (floorPlan == null || coordinateTransformer == null) {
            return null;
        }

        return coordinateTransformer.originalToBitmap(
                coordinate.getXCoord(),
                coordinate.getYCoord(),
                floorPlan.getWidth(),
                floorPlan.getHeight()
        );
    }

    private void drawPathLines(Canvas canvas) {

        // Draw every previously saved path.
        for (List<Node> path : savedPathSegments) {
            drawPathSegment(canvas, path);
        }

        // Draw the path currently being created.
        drawPathSegment(canvas, pathNodes);
    }

    private void drawPathSegment(Canvas canvas, List<Node> path) {

        if (path == null || path.size() < 2) {
            return;
        }

        for (int i = 0; i < path.size() - 1; i++) {

            Node startNode = path.get(i);
            Node endNode = path.get(i + 1);

            if (startNode == null || endNode == null
                    || startNode.getCoordinate() == null
                    || endNode.getCoordinate() == null) {
                continue;
            }

            PointF startPosition = getBitmapPosition(
                    startNode.getCoordinate()
            );

            PointF endPosition = getBitmapPosition(
                    endNode.getCoordinate()
            );

            if (startPosition == null || endPosition == null) {
                continue;
            }

            float[] points = {
                    startPosition.x, startPosition.y,
                    endPosition.x, endPosition.y
            };

            imageMatrix.mapPoints(points);

            canvas.drawLine(
                    points[0],
                    points[1],
                    points[2],
                    points[3],
                    pathLinePaint
            );
        }
    }

    private void drawNodeMarkers(Canvas canvas) {

        if (nodes.isEmpty()) {
            return;
        }

        float density = getResources().getDisplayMetrics().density;

        float markerRadius = 7f * density;
        float outlineRadius = 9f * density;

        for (Node node : nodes) {

            if (node == null || node.getCoordinate() == null) {
                continue;
            }

            // Convert original-image coordinates to bitmap coordinates.
            PointF bitmapPosition = getBitmapPosition(node.getCoordinate());

            if (bitmapPosition == null) {
                continue;
            }

            // Convert bitmap coordinates to screen coordinates.
            float[] screenPosition = {
                    bitmapPosition.x,
                    bitmapPosition.y
            };

            imageMatrix.mapPoints(screenPosition);

            float screenX = screenPosition[0];
            float screenY = screenPosition[1];

            // Draw the white outline first.
            canvas.drawCircle(
                    screenX,
                    screenY,
                    outlineRadius,
                    nodeOutlinePaint
            );

            // Use orange for the pending marker and purple for saved nodes.
            // Pending = orange, selected path node = blue, saved node = purple.
            if ("__PENDING__".equals(node.getNodeId())) {

                nodeFillPaint.setColor(Color.rgb(255, 152, 0));

            } else if (isNodeInPath(node)) {

                nodeFillPaint.setColor(Color.rgb(74, 144, 226));

            } else {

                nodeFillPaint.setColor(Color.rgb(112, 67, 225));
            }

            // Draw the white outline.
            canvas.drawCircle(
                    screenX,
                    screenY,
                    outlineRadius,
                    nodeOutlinePaint
            );

            // Draw the marker.
            canvas.drawCircle(
                    screenX,
                    screenY,
                    markerRadius,
                    nodeFillPaint
            );
        }
    }

    private void drawUserPositionMarker(Canvas canvas) {

        if (userPosition == null
                || userPosition.getCoordinate() == null) {
            return;
        }

        PointF bitmapPosition = getBitmapPosition(
                userPosition.getCoordinate()
        );

        if (bitmapPosition == null) {
            return;
        }

        float[] screenPosition = {
                bitmapPosition.x,
                bitmapPosition.y
        };

        imageMatrix.mapPoints(screenPosition);

        float density = getResources().getDisplayMetrics().density;

        float centerX = screenPosition[0];
        float centerY = screenPosition[1];

        // White outline.
        canvas.drawCircle(
                centerX,
                centerY,
                13f * density,
                nodeOutlinePaint
        );

        // Green user-position marker.
        nodeFillPaint.setColor(Color.rgb(46, 180, 100));

        canvas.drawCircle(
                centerX,
                centerY,
                10f * density,
                nodeFillPaint
        );
    }

    private boolean isNodeInPath(Node node) {

        if (node == null) {
            return false;
        }

        // Check the currently selected path.
        for (Node pathNode : pathNodes) {

            if (pathNode != null
                    && pathNode.getNodeId().equals(node.getNodeId())) {
                return true;
            }
        }

        // Check all previously saved paths.
        for (List<Node> savedPath : savedPathSegments) {

            for (Node pathNode : savedPath) {

                if (pathNode != null
                        && pathNode.getNodeId().equals(node.getNodeId())) {
                    return true;
                }
            }
        }

        return false;
    }

    public MapCoordinate screenToOriginal(float screenX, float screenY) {
        if (floorPlan == null || coordinateTransformer == null) {
            return null;
        }

        Matrix inverseMatrix = new Matrix();

        if (!imageMatrix.invert(inverseMatrix)) {
            return null;
        }

        float[] bitmapPosition = {screenX, screenY};
        inverseMatrix.mapPoints(bitmapPosition);

        float bitmapX = bitmapPosition[0];
        float bitmapY = bitmapPosition[1];

        if (bitmapX < 0 || bitmapY < 0
                || bitmapX > floorPlan.getWidth()
                || bitmapY > floorPlan.getHeight()) {
            return null;
        }

        return coordinateTransformer.bitmapToOriginalCoordinate(
                bitmapX,
                bitmapY,
                floorPlan.getWidth(),
                floorPlan.getHeight()
        );
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        Log.d(TAG, "View dispatch: "
                + MotionEvent.actionToString(event.getActionMasked()));

        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {

        scaleDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:

                downX = event.getX();
                downY = event.getY();

                lastTouchX = downX;
                lastTouchY = downY;

                gestureMoved = false;

                requestParentDisallowIntercept(true);
                return true;

            case MotionEvent.ACTION_MOVE:

                float distanceX = event.getX() - downX;
                float distanceY = event.getY() - downY;

                if (Math.hypot(distanceX, distanceY) > touchSlop) {
                    gestureMoved = true;
                }

                if (!scaleDetector.isInProgress()
                        && event.getPointerCount() == 1) {

                    float dx = event.getX() - lastTouchX;
                    float dy = event.getY() - lastTouchY;

                    imageMatrix.postTranslate(dx, dy);
                    clampImagePosition();

                    lastTouchX = event.getX();
                    lastTouchY = event.getY();

                    invalidate();
                }

                return true;

            case MotionEvent.ACTION_POINTER_DOWN:

                gestureMoved = true;
                requestParentDisallowIntercept(true);
                return true;

            case MotionEvent.ACTION_POINTER_UP:

                gestureMoved = true;

                if (event.getPointerCount() > 2) {
                    int remainingIndex =
                            event.getActionIndex() == 0 ? 1 : 0;

                    lastTouchX = event.getX(remainingIndex);
                    lastTouchY = event.getY(remainingIndex);
                }

                return true;

            case MotionEvent.ACTION_UP:

                if (!gestureMoved) {

                    // User-position placement takes priority over admin node selection.
                    if (userPositionPlacementEnabled) {

                        MapCoordinate coordinate = screenToOriginal(
                                event.getX(),
                                event.getY()
                        );

                        if (coordinate != null
                                && userPositionPlacedListener != null) {

                            userPositionPlacedListener.onUserPositionPlaced(
                                    coordinate
                            );

                        } else {
                            Log.d(TAG,
                                    "User position rejected: outside floor plan.");
                        }

                    } else {

                        // Existing admin node selection and placement behaviour.
                        Node tappedNode = findNodeAt(
                                event.getX(),
                                event.getY()
                        );

                        if (tappedNode != null) {

                            if (nodeSelectedListener != null) {
                                nodeSelectedListener.onNodeSelected(tappedNode);
                            }

                        } else if (nodePlacementEnabled) {

                            // No saved node was tapped.
                            // Treat this as a new or replacement position.
                            MapCoordinate coordinate = screenToOriginal(
                                    event.getX(),
                                    event.getY()
                            );

                            if (coordinate != null && nodePlacedListener != null) {

                                nodePlacedListener.onNodePlaced(coordinate);

                                Log.d(TAG, "Node placement coordinate: X="
                                        + coordinate.getXCoord()
                                        + ", Y=" + coordinate.getYCoord());

                            } else {
                                Log.d(TAG, "Node placement rejected: outside floor plan.");
                            }

                        } else {

                            Log.d(TAG, "Tap outside a saved node.");
                        }
                    }
                }

                requestParentDisallowIntercept(false);
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:

                gestureMoved = true;
                requestParentDisallowIntercept(false);
                return true;
        }

        return true;
    }

    private void requestParentDisallowIntercept(boolean disallow) {
        ViewParent parent = getParent();

        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(disallow);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();

        if (floorPlan != null && !floorPlan.isRecycled()) {
            floorPlan.recycle();
            floorPlan = null;
        }
    }
}
