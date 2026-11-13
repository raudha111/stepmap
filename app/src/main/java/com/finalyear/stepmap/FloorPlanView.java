package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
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

import java.util.ArrayList;
import java.util.List;

/** Main floor plan view; coordinates lifecycle, public API, and its map helpers. */
public class FloorPlanView extends View {
    private static final String TAG = "FloorPlanView";

    private final FloorPlanRenderer renderer;
    private final FloorPlanGestureHandler gestureHandler;
    private final NodePlacementController placementController;
    private final List<Node> pathNodes = new ArrayList<>();
    private final List<List<Node>> savedPathSegments = new ArrayList<>();
    private Node userPosition;

    private OnNodePlacedListener nodePlacedListener;
    private OnNodeSelectedListener nodeSelectedListener;
    private OnUserPositionPlacedListener userPositionPlacedListener;

    public interface OnNodePlacedListener { void onNodePlaced(MapCoordinate coordinate); }
    public interface OnNodeSelectedListener { void onNodeSelected(Node node); }
    public interface OnUserPositionPlacedListener { void onUserPositionPlaced(MapCoordinate coordinate); }

    public FloorPlanView(Context context, AttributeSet attrs) {
        super(context, attrs);
        renderer = new FloorPlanRenderer(context);
        placementController = new NodePlacementController(renderer, getResources());
        placementController.setListener(new NodePlacementController.Listener() {
            @Override public void onNodeSelected(Node node) {
                if (nodeSelectedListener != null) nodeSelectedListener.onNodeSelected(node);
            }
            @Override public void onNodePlaced(MapCoordinate coordinate) {
                if (nodePlacedListener != null) nodePlacedListener.onNodePlaced(coordinate);
            }
            @Override public void onUserPositionPlaced(MapCoordinate coordinate) {
                if (userPositionPlacedListener != null) userPositionPlacedListener.onUserPositionPlaced(coordinate);
            }
        });
        gestureHandler = new FloorPlanGestureHandler(context, this, renderer.getFloorPlan());
    }

    public void setOnNodePlacedListener(OnNodePlacedListener listener) { nodePlacedListener = listener; }
    public void setOnNodeSelectedListener(OnNodeSelectedListener listener) { nodeSelectedListener = listener; }
    public void setOnUserPositionPlacedListener(OnUserPositionPlacedListener listener) { userPositionPlacedListener = listener; }
    public void setUserPositionPlacementEnabled(boolean enabled) { placementController.setUserPositionPlacementEnabled(enabled); }
    public void setUserPosition(Node userPosition) { this.userPosition = userPosition; invalidate(); }
    public void setNodePlacementEnabled(boolean enabled) { placementController.setNodePlacementEnabled(enabled); }

    public void setNodes(List<Node> nodes) {
        placementController.setNodes(nodes);
        invalidate();
    }

    public void setPathNodes(List<Node> pathNodes) {
        this.pathNodes.clear();
        if (pathNodes != null) this.pathNodes.addAll(pathNodes);
        invalidate();
    }

    public void setSavedPathSegments(List<List<Node>> paths) {
        savedPathSegments.clear();
        if (paths != null)
            for (List<Node> path : paths)
                if (path != null && !path.isEmpty()) savedPathSegments.add(new ArrayList<>(path));
        invalidate();
    }

    public PointF getBitmapPosition(MapCoordinate coordinate) {
        return renderer.getBitmapPosition(coordinate);
    }

    public MapCoordinate screenToOriginal(float screenX, float screenY) {
        return renderer.screenToOriginal(screenX, screenY, gestureHandler.getImageMatrix());
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w == 0 || h == 0 || renderer.getFloorPlan() == null) return;
        gestureHandler.resetZoom(renderer.getFloorPlan(), w, h);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        renderer.draw(canvas, getWidth(), getHeight(), gestureHandler.getImageMatrix(),
                placementController.getNodes(), pathNodes, savedPathSegments, userPosition);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        Log.d(TAG, "View dispatch: " + MotionEvent.actionToString(event.getActionMasked()));
        return super.dispatchTouchEvent(event);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        return gestureHandler.onTouchEvent(event, renderer.getFloorPlan(), placementController);
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        renderer.release();
    }
}
