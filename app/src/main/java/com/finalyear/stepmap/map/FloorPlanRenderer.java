package com.finalyear.stepmap.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.Log;

import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.utils.MapCoordinateTransformer;

import java.util.List;
import java.util.Set;

/**
 * Owns floor plan bitmap rendering and all map overlays.
 */
public class FloorPlanRenderer {

    private static final String TAG = "FloorPlanView";
    private static final float GRID_SPACING_ORIGINAL = 200f;

    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pathLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint searchHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint previewLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint previewMarkerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint previewMarkerOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint directionalMarkerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint directionalMarkerOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint directionalMarkerCenterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float density;
    private final Context context;
    private MapMetadata mapMetadata;
    private MapCoordinateTransformer coordinateTransformer;

    private Bitmap floorPlan;

    public FloorPlanRenderer(Context context) {
        this.context = context;
        density = context.getResources().getDisplayMetrics().density;

        imagePaint.setFilterBitmap(true);

        gridPaint.setColor(Color.GRAY);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setAlpha(0); // Yes I disable it

        // Normal nodes
        nodeFillPaint.setColor(Color.rgb(117, 83, 166)); // #7553A6
        nodeFillPaint.setStyle(Paint.Style.FILL);

        // Node outline
        nodeOutlinePaint.setColor(Color.WHITE);
        nodeOutlinePaint.setStyle(Paint.Style.STROKE);
        nodeOutlinePaint.setStrokeWidth(2f * density);

        // Route
        pathLinePaint.setColor(Color.rgb(88, 127, 181)); // #587FB5
        pathLinePaint.setStyle(Paint.Style.STROKE);
        pathLinePaint.setStrokeWidth(4f * density);
        pathLinePaint.setStrokeCap(Paint.Cap.ROUND);
        pathLinePaint.setStrokeJoin(Paint.Join.ROUND);

        // Selected node
        selectedHighlightPaint.setColor(Color.rgb(229, 172, 50)); // #E5AC32
        selectedHighlightPaint.setStyle(Paint.Style.STROKE);
        selectedHighlightPaint.setStrokeWidth(3f * density);

        // Search result
        searchHighlightPaint.setColor(Color.rgb(254, 190, 16)); // #FEBE10
        searchHighlightPaint.setStyle(Paint.Style.STROKE);
        searchHighlightPaint.setStrokeWidth(3f * density);

        previewLinePaint.setColor(Color.rgb(224, 64, 251));
        previewLinePaint.setStyle(Paint.Style.STROKE);
        previewLinePaint.setStrokeWidth(4f * density);
        previewLinePaint.setStrokeCap(Paint.Cap.ROUND);
        previewLinePaint.setPathEffect(
                new android.graphics.DashPathEffect(
                        new float[]{10f * density, 6f * density},
                        0
                )
        );

        // Preview
        previewLinePaint.setColor(Color.rgb(145, 107, 194)); // #916BC2
        previewMarkerFillPaint.setColor(Color.rgb(145, 107, 194));

        // Preview outline
        previewMarkerOutlinePaint.setColor(Color.WHITE);
        previewMarkerOutlinePaint.setStyle(Paint.Style.STROKE);
        previewMarkerOutlinePaint.setStrokeWidth(2f * density);

        // Directional marker
        directionalMarkerFillPaint.setColor(Color.rgb(117, 83, 166)); // #7553A6
        directionalMarkerOutlinePaint.setColor(Color.WHITE);
        directionalMarkerCenterPaint.setColor(Color.WHITE);
        directionalMarkerOutlinePaint.setStyle(Paint.Style.STROKE);
        directionalMarkerOutlinePaint.setStrokeWidth(2f * density);
        directionalMarkerCenterPaint.setColor(Color.WHITE);
        directionalMarkerCenterPaint.setStyle(Paint.Style.FILL);

    }

    private void loadFloorPlan(String imageReference) {
        if (floorPlan != null && !floorPlan.isRecycled()) floorPlan.recycle();
        floorPlan = null;
        if (imageReference == null || imageReference.trim().isEmpty()) return;
        int imageResource = context.getResources().getIdentifier(
                imageReference, "drawable", context.getPackageName());
        if (imageResource == 0) return;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        options.inSampleSize = 2;

        floorPlan = BitmapFactory.decodeResource(
                context.getResources(),
                imageResource,
                options
        );

        if (floorPlan != null) {
            Log.d(
                    TAG,
                    "Decoded bitmap: "
                            + floorPlan.getWidth()
                            + " x "
                            + floorPlan.getHeight()
            );
            Log.d(
                    TAG,
                    "Bitmap memory: "
                            + floorPlan.getByteCount() / (1024 * 1024)
                            + " MB"
            );
        } else {
            Log.e(TAG, "Failed to decode floor plan.");
        }
    }

    public Bitmap getFloorPlan() {
        return floorPlan;
    }

    public MapMetadata getMapMetadata() {
        return mapMetadata;
    }

    public void setMapMetadata(MapMetadata metadata) {
        if (metadata == null || metadata.getImageWidth() <= 0
                || metadata.getImageHeight() <= 0 || metadata.getMetrePerPixel() <= 0) {
            mapMetadata = null;
            coordinateTransformer = null;
            loadFloorPlan(null);
            return;
        }
        mapMetadata = metadata;
        coordinateTransformer = new MapCoordinateTransformer(metadata);
        loadFloorPlan(metadata.getImageReference());
    }

    public void release() {
        if (floorPlan != null && !floorPlan.isRecycled()) {
            floorPlan.recycle();
        }
        floorPlan = null;
    }

    public PointF getBitmapPosition(MapCoordinate coordinate) {
        if (floorPlan == null
                || coordinateTransformer == null
                || coordinate == null) {
            return null;
        }

        return coordinateTransformer.originalToBitmap(
                coordinate.getXCoord(),
                coordinate.getYCoord(),
                floorPlan.getWidth(),
                floorPlan.getHeight()
        );
    }

    public MapCoordinate screenToOriginal(
            float screenX,
            float screenY,
            Matrix imageMatrix
    ) {
        Log.d(TAG, "screenToOriginal: bitmap="
                + (floorPlan != null)
                + ", transformer="
                + (coordinateTransformer != null));

        if (floorPlan == null || coordinateTransformer == null) {
            return null;
        }

        Matrix inverse = new Matrix();
        if (!imageMatrix.invert(inverse)) {
            return null;
        }

        Log.d(TAG, "screenToOriginal: bitmap="
                + (floorPlan != null)
                + ", transformer="
                + (coordinateTransformer != null));
        float[] position = {screenX, screenY};
        inverse.mapPoints(position);

        if (position[0] < 0
                || position[1] < 0
                || position[0] > floorPlan.getWidth()
                || position[1] > floorPlan.getHeight()) {
            return null;
        }

        return coordinateTransformer.bitmapToOriginalCoordinate(
                position[0],
                position[1],
                floorPlan.getWidth(),
                floorPlan.getHeight()
        );
    }

    public void draw(
            Canvas canvas,
            int width,
            int height,
            Matrix imageMatrix,
            List<Node> nodes,
            List<Node> pathNodes,
            List<List<Node>> savedPathSegments,
            List<Node> calculatedRoute,
            Node userPosition,
            Set<String> highlightedNodeIds,
            String searchResultNodeId,
            boolean directionalUserPositionMarkerEnabled,
            float userPositionHeadingDegrees
    ) {
        if (floorPlan == null) {
            return;
        }

        canvas.save();
        canvas.clipRect(0, 0, width, height);
        canvas.drawBitmap(floorPlan, imageMatrix, imagePaint);

        canvas.save();
        canvas.concat(imageMatrix);

        if (mapMetadata != null) {
            float spacingX = GRID_SPACING_ORIGINAL * floorPlan.getWidth()
                    / (float) mapMetadata.getImageWidth();
            float spacingY = GRID_SPACING_ORIGINAL * floorPlan.getHeight()
                    / (float) mapMetadata.getImageHeight();
            if (spacingX > 0 && spacingY > 0) {
                for (float x = 0; x <= floorPlan.getWidth(); x += spacingX) {
                    canvas.drawLine(x, 0, x, floorPlan.getHeight(), gridPaint);
                }
                for (float y = 0; y <= floorPlan.getHeight(); y += spacingY) {
                    canvas.drawLine(0, y, floorPlan.getWidth(), y, gridPaint);
                }
            }
        }

        canvas.restore();

        for (List<Node> path : savedPathSegments) {
            drawPathSegment(canvas, path, imageMatrix);
        }

        drawPathSegment(canvas, pathNodes, imageMatrix);
        drawPathSegment(canvas, calculatedRoute, imageMatrix);
        List<Node> markerPathNodes = calculatedRoute == null || calculatedRoute.isEmpty()
                ? pathNodes : java.util.Collections.emptyList();
        drawNodeMarkers(canvas, nodes, markerPathNodes, savedPathSegments, imageMatrix);
        drawHighlightRings(
                canvas,
                nodes,
                highlightedNodeIds,
                searchResultNodeId,
                imageMatrix
        );
        if (directionalUserPositionMarkerEnabled) {
            drawDirectionalUserPositionMarker(
                    canvas, userPosition, imageMatrix, userPositionHeadingDegrees);
        } else {
            drawUserPositionMarker(canvas, userPosition, imageMatrix);
        }

        canvas.restore();
    }

    private void drawHighlightRings(
            Canvas canvas,
            List<Node> nodes,
            Set<String> highlightedNodeIds,
            String searchResultNodeId,
            Matrix imageMatrix
    ) {
        if ((highlightedNodeIds == null || highlightedNodeIds.isEmpty())
                && searchResultNodeId == null) {
            return;
        }

        for (Node node : nodes) {
            if (node == null || node.getCoordinate() == null
                    || node.isAutoGenerated()) {
                continue;
            }

            boolean isSearchResult = searchResultNodeId != null
                    && searchResultNodeId.equals(node.getNodeId());
            boolean isSelected = highlightedNodeIds != null
                    && highlightedNodeIds.contains(node.getNodeId());

            if (!isSearchResult && !isSelected) {
                continue;
            }

            PointF point = getBitmapPosition(node.getCoordinate());
            if (point == null) {
                continue;
            }

            float[] screen = {point.x, point.y};
            imageMatrix.mapPoints(screen);

            if (isSearchResult) {
                canvas.drawCircle(
                        screen[0],
                        screen[1],
                        13f * density,
                        searchHighlightPaint
                );
                canvas.drawCircle(
                        screen[0],
                        screen[1],
                        18f * density,
                        searchHighlightPaint
                );
            } else {
                canvas.drawCircle(
                        screen[0],
                        screen[1],
                        14f * density,
                        selectedHighlightPaint
                );
            }
        }
    }

    private void drawPathSegment(
            Canvas canvas,
            List<Node> path,
            Matrix imageMatrix
    ) {
        if (path == null || path.size() < 2) {
            return;
        }

        for (int i = 0; i < path.size() - 1; i++) {
            Node start = path.get(i);
            Node end = path.get(i + 1);

            if (start == null
                    || end == null
                    || start.getCoordinate() == null
                    || end.getCoordinate() == null) {
                continue;
            }

            PointF startPosition = getBitmapPosition(start.getCoordinate());
            PointF endPosition = getBitmapPosition(end.getCoordinate());

            if (startPosition == null || endPosition == null) {
                continue;
            }

            float[] points = {
                    startPosition.x,
                    startPosition.y,
                    endPosition.x,
                    endPosition.y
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

    private void drawNodeMarkers(
            Canvas canvas,
            List<Node> nodes,
            List<Node> pathNodes,
            List<List<Node>> savedPathSegments,
            Matrix imageMatrix
    ) {
        if (nodes.isEmpty()) {
            return;
        }

        float markerRadius = 7f * density;
        float outlineRadius = 9f * density;

        // Smaller dimensions for automatically generated nodes.
        float autoMarkerRadius = 2.5f * density;
        float autoOutlineRadius = 3.5f * density;
        float autoMarkerScale = autoMarkerScale(imageMatrix);

        for (Node node : nodes) {

            if (node == null || node.getCoordinate() == null) {
                continue;
            }

            PointF point = getBitmapPosition(node.getCoordinate());

            if (point == null) {
                continue;
            }

            float[] screen = {point.x, point.y};
            imageMatrix.mapPoints(screen);

            boolean isAutoGenerated = node.isAutoGenerated();

            // Generated nodes use a smaller outline.
            float currentOutlineRadius = isAutoGenerated
                    ? autoOutlineRadius * autoMarkerScale
                    : outlineRadius;

            float currentMarkerRadius = isAutoGenerated
                    ? autoMarkerRadius * autoMarkerScale
                    : markerRadius;

            // Outline colour.
            if (isAutoGenerated) {
                nodeOutlinePaint.setColor(Color.GRAY);
            }

            canvas.drawCircle(
                    screen[0],
                    screen[1],
                    currentOutlineRadius,
                    nodeOutlinePaint
            );

            // Fill colour.
            if (isAutoGenerated) {
                // Auto-generated nodes
                nodeOutlinePaint.setColor(Color.GRAY);
                nodeFillPaint.setColor(Color.rgb(181, 161, 212)); // #B5A1D4

            } else if ("__PENDING__".equals(node.getNodeId())) {
                nodeFillPaint.setColor(Color.rgb(229, 172, 50)); // #E5AC32

            } else if (isNodeInPath(node, pathNodes, savedPathSegments)) {
                nodeFillPaint.setColor(Color.rgb(88, 127, 181)); // #587FB5

            } else {
                nodeFillPaint.setColor(Color.rgb(117, 83, 166)); // #7553A6
            }

            canvas.drawCircle(
                    screen[0],
                    screen[1],
                    currentMarkerRadius,
                    nodeFillPaint
            );
        }
    }

    /**
     * Returns the map's area-equivalent scale, capped at 1 so generated markers
     * shrink with a zoomed-out map but never grow beyond their current size.
     * The determinant uses both axes and any skew rather than assuming the X
     * scale alone represents the full image transform.
     */
    static float autoMarkerScale(Matrix imageMatrix) {
        if (imageMatrix == null) return 1f;
        float[] values = new float[9];
        imageMatrix.getValues(values);
        double determinant = (double) values[Matrix.MSCALE_X] * values[Matrix.MSCALE_Y]
                - (double) values[Matrix.MSKEW_X] * values[Matrix.MSKEW_Y];
        double scale = Math.sqrt(Math.abs(determinant));
        if (Double.isNaN(scale) || Double.isInfinite(scale)) return 1f;
        return (float) Math.min(1d, scale);
    }

    private boolean isNodeInPath(
            Node node,
            List<Node> pathNodes,
            List<List<Node>> savedPaths
    ) {
        for (Node pathNode : pathNodes) {
            if (pathNode != null
                    && pathNode.getNodeId().equals(node.getNodeId())) {
                return true;
            }
        }

        for (List<Node> path : savedPaths) {
            for (Node pathNode : path) {
                if (pathNode != null
                        && pathNode.getNodeId().equals(node.getNodeId())) {
                    return true;
                }
            }
        }

        return false;
    }

    private void drawUserPositionMarker(
            Canvas canvas,
            Node userPosition,
            Matrix imageMatrix
    ) {
        if (userPosition == null || userPosition.getCoordinate() == null) {
            return;
        }

        PointF point = getBitmapPosition(userPosition.getCoordinate());
        if (point == null) {
            return;
        }

        float[] screen = {point.x, point.y};
        imageMatrix.mapPoints(screen);

        nodeOutlinePaint.setColor(Color.WHITE);
        canvas.drawCircle(
                screen[0],
                screen[1],
                13f * density,
                nodeOutlinePaint
        );

        nodeFillPaint.setColor(Color.rgb(67, 143, 120)); // #438F78
        canvas.drawCircle(
                screen[0],
                screen[1],
                10f * density,
                nodeFillPaint
        );
    }

    private void drawDirectionalUserPositionMarker(
            Canvas canvas,
            Node userPosition,
            Matrix imageMatrix,
            float headingDegrees
    ) {
        if (userPosition == null || userPosition.getCoordinate() == null
                || Float.isNaN(headingDegrees) || Float.isInfinite(headingDegrees)) {
            return;
        }

        PointF point = getBitmapPosition(userPosition.getCoordinate());
        if (point == null) return;

        float[] screen = {point.x, point.y};
        imageMatrix.mapPoints(screen);
        float tipY = -19f * density;
        float baseY = 11f * density;
        Path marker = new Path();
        marker.moveTo(0f, tipY);
        marker.cubicTo(-2f * density, -12f * density,
                -12f * density, -3f * density, -10f * density, 5f * density);
        marker.cubicTo(-9f * density, 14f * density,
                -4f * density, 19f * density, 0f, 19f * density);
        marker.cubicTo(4f * density, 19f * density,
                9f * density, 14f * density, 10f * density, 5f * density);
        marker.cubicTo(12f * density, -3f * density,
                2f * density, -12f * density, 0f, tipY);
        marker.close();

        canvas.save();
        canvas.translate(screen[0], screen[1]);
        canvas.rotate(headingDegrees);
        canvas.drawPath(marker, directionalMarkerFillPaint);
        canvas.drawPath(marker, directionalMarkerOutlinePaint);
        canvas.drawCircle(0f, 5f * density, 2.5f * density, directionalMarkerCenterPaint);
        canvas.restore();
    }
}
