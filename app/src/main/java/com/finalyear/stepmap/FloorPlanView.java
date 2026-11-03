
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

    public FloorPlanView(Context context, AttributeSet attrs) {
        super(context, attrs);

        imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        imagePaint.setFilterBitmap(true);

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.GRAY);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setAlpha(120);

        // Initialize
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
            Log.d(TAG, "Original image: "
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
        imageMatrix.mapRect(imageBounds,
                new RectF(0, 0, floorPlan.getWidth(), floorPlan.getHeight()));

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

        // Keep all drawing inside the map viewport.
        canvas.clipRect(0, 0, getWidth(), getHeight());

        // Draw floor plan using its image-coordinate transformation.
        canvas.drawBitmap(floorPlan, imageMatrix, imagePaint);

        // Draw grid in original image coordinates.
        canvas.save();
        canvas.concat(imageMatrix);

        // Convert original-image grid spacing to bitmap coordinates.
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

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:
                lastTouchX = event.getX();
                lastTouchY = event.getY();

                requestParentDisallowIntercept(true);
                return true;

            case MotionEvent.ACTION_MOVE:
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
                requestParentDisallowIntercept(true);
                return true;

            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerCount() > 2) {
                    int remainingIndex = event.getActionIndex() == 0 ? 1 : 0;
                    lastTouchX = event.getX(remainingIndex);
                    lastTouchY = event.getY(remainingIndex);
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                requestParentDisallowIntercept(false);
                performClick();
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
