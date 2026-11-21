package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

import com.finalyear.stepmap.map.FloorPlanGestureHandler;
import com.finalyear.stepmap.map.FloorPlanRenderer;
import com.finalyear.stepmap.map.NodePlacementController;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.MapMetadata;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Main floor plan view; coordinates lifecycle, public API, and its map helpers.
 */
public class FloorPlanView extends View {

    private static final String TAG = "FloorPlanView";
    private final FloorPlanRenderer renderer;
    private final FloorPlanGestureHandler gestureHandler;
    private final NodePlacementController placementController;

    private final List<Node> pathNodes = new ArrayList<>();
    private final List<List<Node>> savedPathSegments = new ArrayList<>();
    private final List<Node> calculatedRoute = new ArrayList<>();
    private final Set<String> highlightedNodeIds = new LinkedHashSet<>();

    private String searchResultNodeId;
    private Node userPosition;
    private boolean directionalUserPositionMarkerEnabled;
    private float userPositionHeadingDegrees = Float.NaN;

    private OnNodePlacedListener nodePlacedListener;
    private OnNodeSelectedListener nodeSelectedListener;
    private OnUserPositionPlacedListener userPositionPlacedListener;

    public interface OnNodePlacedListener {
        void onNodePlaced(MapCoordinate coordinate);
    }

    public interface OnNodeSelectedListener {
        void onNodeSelected(Node node);
    }

    public interface OnUserPositionPlacedListener {
        void onUserPositionPlaced(MapCoordinate coordinate);
    }

    public FloorPlanView(Context context, AttributeSet attrs) {
        super(context, attrs);

        renderer = new FloorPlanRenderer(context);
        placementController = new NodePlacementController(renderer, getResources());

        placementController.setListener(new NodePlacementController.Listener() {
            @Override
            public void onNodeSelected(Node node) {
                if (nodeSelectedListener != null) {
                    nodeSelectedListener.onNodeSelected(node);
                }
            }

            @Override
            public void onNodePlaced(MapCoordinate coordinate) {
                if (nodePlacedListener != null) {
                    nodePlacedListener.onNodePlaced(coordinate);
                }
            }

            @Override
            public void onUserPositionPlaced(MapCoordinate coordinate) {
                if (userPositionPlacedListener != null) {
                    userPositionPlacedListener.onUserPositionPlaced(coordinate);
                }
            }
        });
        gestureHandler = new FloorPlanGestureHandler(
                context,
                this,
                renderer.getFloorPlan()
        );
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
        placementController.setUserPositionPlacementEnabled(enabled);
    }

    public void setUserPosition(Node userPosition) {
        this.userPosition = userPosition;
        invalidate();
    }

    /** Uses a heading-aware marker in place of the default user-position dot. */
    public void setDirectionalUserPositionMarkerEnabled(boolean enabled) {
        directionalUserPositionMarkerEnabled = enabled;
        invalidate();
    }

    /** Sets the heading for the directional user-position marker, or NaN to hide it. */
    public void setUserPositionHeadingDegrees(float headingDegrees) {
        userPositionHeadingDegrees = headingDegrees;
        invalidate();
    }

    public void setNodePlacementEnabled(boolean enabled) {
        placementController.setNodePlacementEnabled(enabled);
    }

    public void setNodes(List<Node> nodes) {
        placementController.setNodes(nodes);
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

    /** Sets the ordered route overlay separately from authoring paths and map markers. */
    public void setCalculatedRoute(List<Node> routeNodes) {
        calculatedRoute.clear();
        if (routeNodes != null) calculatedRoute.addAll(routeNodes);
        invalidate();
    }

    /**
     * Highlights the supplied nodes with the shared selected-node ring style.
     */
    public void setHighlightedNodeIds(List<String> nodeIds) {
        highlightedNodeIds.clear();

        if (nodeIds != null) {
            for (String nodeId : nodeIds) {
                if (nodeId != null) {
                    highlightedNodeIds.add(nodeId);
                }
            }
        }

        invalidate();
    }

    /**
     * Highlights a search result independently from authoring selection.
     */
    public void setSearchResultNodeId(String nodeId) {
        searchResultNodeId = nodeId;
        invalidate();
    }

    public void clearSearchResultHighlight() {
        setSearchResultNodeId(null);
    }

    /**
     * Centers the existing node in the current map viewport when possible.
     */
    public void focusOnNode(Node node) {
        if (node == null || node.getCoordinate() == null) {
            return;
        }

        PointF bitmapPosition = renderer.getBitmapPosition(node.getCoordinate());
        if (bitmapPosition == null) {
            return;
        }

        gestureHandler.centerOnBitmapPosition(
                renderer.getFloorPlan(),
                bitmapPosition,
                getWidth(),
                getHeight()
        );
    }

    public PointF getBitmapPosition(MapCoordinate coordinate) {
        return renderer.getBitmapPosition(coordinate);
    }

    public MapMetadata getMapMetadata() {
        return renderer.getMapMetadata();
    }

    public void setMapMetadata(MapMetadata metadata) {
        renderer.setMapMetadata(metadata);
        gestureHandler.setBitmap(renderer.getFloorPlan());
        invalidate();
    }

    public MapCoordinate screenToOriginal(float screenX, float screenY) {
        return renderer.screenToOriginal(
                screenX,
                screenY,
                gestureHandler.getImageMatrix()
        );
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        if (w == 0 || h == 0 || renderer.getFloorPlan() == null) {
            return;
        }

        gestureHandler.resetZoom(renderer.getFloorPlan(), w, h);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        renderer.draw(
                canvas,
                getWidth(),
                getHeight(),
                gestureHandler.getImageMatrix(),
                placementController.getNodes(),
                pathNodes,
                savedPathSegments,
                calculatedRoute,
                userPosition,
                highlightedNodeIds,
                searchResultNodeId,
                directionalUserPositionMarkerEnabled,
                userPositionHeadingDegrees
        );
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        Log.d(
                TAG,
                "View dispatch: "
                        + MotionEvent.actionToString(event.getActionMasked())
        );
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return gestureHandler.onTouchEvent(
                event,
                renderer.getFloorPlan(),
                placementController
        );
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        renderer.release();
    }
}
