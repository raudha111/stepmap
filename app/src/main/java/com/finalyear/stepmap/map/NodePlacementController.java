package com.finalyear.stepmap.map;

import android.content.res.Resources;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.util.Log;

import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns saved node hit testing and tap-driven selection/placement decisions.
 */
public class NodePlacementController {

    private static final String TAG = "FloorPlanView";

    public interface Listener {
        void onNodeSelected(Node node);

        void onNodePlaced(MapCoordinate coordinate);

        void onUserPositionPlaced(MapCoordinate coordinate);
    }

    private final List<Node> nodes = new ArrayList<>();
    private final FloorPlanRenderer renderer;
    private final Resources resources;

    private Listener listener;
    private boolean nodePlacementEnabled;
    private boolean userPositionPlacementEnabled;

    public NodePlacementController(
            FloorPlanRenderer renderer,
            Resources resources
    ) {
        this.renderer = renderer;
        this.resources = resources;
    }

    public List<Node> getNodes() {
        return nodes;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setNodePlacementEnabled(boolean enabled) {
        nodePlacementEnabled = enabled;
    }

    public void setUserPositionPlacementEnabled(boolean enabled) {
        userPositionPlacementEnabled = enabled;
    }

    public void setNodes(List<Node> values) {
        nodes.clear();

        if (values != null) {
            nodes.addAll(values);
        }
    }

    public void handleTap(float x, float y, Matrix imageMatrix) {
        if (userPositionPlacementEnabled) {
            MapCoordinate coordinate = renderer.screenToOriginal(
                    x,
                    y,
                    imageMatrix
            );

            if (coordinate != null && listener != null) {
                listener.onUserPositionPlaced(coordinate);
            } else {
                Log.d(TAG, "User position rejected: outside floor plan.");
            }

            return;
        }

        Node tappedNode = findNodeAt(x, y, imageMatrix);

        if (tappedNode != null) {
            if (listener != null) {
                listener.onNodeSelected(tappedNode);
            }
        } else if (nodePlacementEnabled) {
            MapCoordinate coordinate = renderer.screenToOriginal(
                    x,
                    y,
                    imageMatrix
            );

            if (coordinate != null && listener != null) {
                listener.onNodePlaced(coordinate);
                Log.d(
                        TAG,
                        "Node placement coordinate: X="
                                + coordinate.getXCoord()
                                + ", Y="
                                + coordinate.getYCoord()
                );
            } else {
                Log.d(TAG, "Node placement rejected: outside floor plan.");
            }
        } else {
            Log.d(TAG, "Tap outside a saved node.");
        }
    }

    private Node findNodeAt(float touchX, float touchY, Matrix imageMatrix) {
        float hitRadius = 28f * resources.getDisplayMetrics().density;

        for (int i = nodes.size() - 1; i >= 0; i--) {
            Node node = nodes.get(i);

            if ("__PENDING__".equals(node.getNodeId())) {
                continue;
            }

            PointF bitmapPosition = renderer.getBitmapPosition(
                    node.getCoordinate()
            );
            if (bitmapPosition == null) {
                continue;
            }

            float[] screen = {
                    bitmapPosition.x,
                    bitmapPosition.y
            };
            imageMatrix.mapPoints(screen);

            float dx = touchX - screen[0];
            float dy = touchY - screen[1];

            if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                return node;
            }
        }

        return null;
    }

    public Node findNodeNearScreen(
            float screenX,
            float screenY,
            Matrix imageMatrix,
            Node excludedNode,
            float radiusDp
    ) {
        float hitRadius = radiusDp * resources.getDisplayMetrics().density;
        float hitRadiusSquared = hitRadius * hitRadius;
        Node nearestNode = null;
        float nearestDistanceSquared = hitRadiusSquared;

        for (Node node : nodes) {
            if (node == null
                    || node.getCoordinate() == null
                    || "__PENDING__".equals(node.getNodeId())
                    || (excludedNode != null
                    && excludedNode.getNodeId().equals(node.getNodeId()))) {
                continue;
            }

            PointF bitmapPosition = renderer.getBitmapPosition(
                    node.getCoordinate()
            );
            if (bitmapPosition == null) {
                continue;
            }

            float[] nodeScreenPosition = {
                    bitmapPosition.x,
                    bitmapPosition.y
            };
            imageMatrix.mapPoints(nodeScreenPosition);

            float deltaX = screenX - nodeScreenPosition[0];
            float deltaY = screenY - nodeScreenPosition[1];
            float distanceSquared = deltaX * deltaX + deltaY * deltaY;

            if (distanceSquared <= nearestDistanceSquared) {
                nearestDistanceSquared = distanceSquared;
                nearestNode = node;
            }
        }

        return nearestNode;
    }
}
