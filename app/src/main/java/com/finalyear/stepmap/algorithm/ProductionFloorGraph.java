package com.finalyear.stepmap.algorithm;

import com.finalyear.stepmap.model.Edge;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** In-memory routing graph for one floor, built only from persisted graph records. */
public final class ProductionFloorGraph {
    private final String floorId;
    private final Map<String, Node> nodesById;
    private final List<Edge> persistedEdges;
    private final Dijkstra dijkstra;

    ProductionFloorGraph(String floorId, Map<String, Node> nodesById,
                         List<Edge> persistedEdges, Dijkstra dijkstra) {
        this.floorId = floorId;
        this.nodesById = Collections.unmodifiableMap(new LinkedHashMap<>(nodesById));
        this.persistedEdges = Collections.unmodifiableList(new ArrayList<>(persistedEdges));
        this.dijkstra = dijkstra;
    }

    public String getFloorId() { return floorId; }
    public List<Node> getNodes() { return new ArrayList<>(nodesById.values()); }
    public Node findNode(String nodeId) { return nodesById.get(nodeId); }
    public List<Edge> getEdges() { return new ArrayList<>(persistedEdges); }

    /** Indicates whether a node participates in at least one persisted physical edge. */
    public boolean hasIncidentEdges(String nodeId) {
        if (nodeId == null) return false;
        for (Edge edge : persistedEdges) {
            if (nodeId.equals(edge.getEdgeStart()) || nodeId.equals(edge.getEdgeEnd())) return true;
        }
        return false;
    }

    /** Finds the closest coordinate-bearing node in original-image space, including AUTO and isolated nodes. */
    public Node findNearestNode(MapCoordinate position) {
        if (position == null || !isFinite(position.getXCoord()) || !isFinite(position.getYCoord())) {
            return null;
        }
        Node nearest = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (Node candidate : nodesById.values()) {
            if (candidate == null || candidate.getCoordinate() == null
                    || !floorId.equals(candidate.getFloorId())) continue;
            double dx = candidate.getCoordinate().getXCoord() - position.getXCoord();
            double dy = candidate.getCoordinate().getYCoord() - position.getYCoord();
            if (!isFinite(dx) || !isFinite(dy)) continue;
            double distance = Math.hypot(dx, dy);
            if (!isFinite(distance)) continue;
            if (distance < nearestDistance
                    || (Double.compare(distance, nearestDistance) == 0
                    && (nearest == null || candidate.getNodeId().compareTo(nearest.getNodeId()) < 0))) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /** Returns an empty route when either endpoint is missing or the destination is unreachable. */
    public Route findRoute(String startNodeId, String destinationNodeId) {
        if (!nodesById.containsKey(startNodeId) || !nodesById.containsKey(destinationNodeId)) {
            return Route.unreachable();
        }
        if (!hasIncidentEdges(destinationNodeId)) return Route.unreachable();
        List<String> ids = dijkstra.findShortestPath(startNodeId, destinationNodeId);
        if (ids.isEmpty()) return Route.unreachable();
        List<Node> orderedNodes = new ArrayList<>();
        for (String id : ids) {
            Node node = nodesById.get(id);
            if (node == null || node.getCoordinate() == null) return Route.unreachable();
            orderedNodes.add(node);
        }
        return new Route(orderedNodes, dijkstra.getPathDistance(ids));
    }

    private boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    public static final class Route {
        private final List<Node> nodes;
        private final double distanceMetres;

        private Route(List<Node> nodes, double distanceMetres) {
            this.nodes = Collections.unmodifiableList(new ArrayList<>(nodes));
            this.distanceMetres = distanceMetres;
        }

        static Route unreachable() { return new Route(Collections.emptyList(), Double.POSITIVE_INFINITY); }
        public boolean isReachable() { return !nodes.isEmpty(); }
        public List<Node> getNodes() { return new ArrayList<>(nodes); }
        public double getDistanceMetres() { return distanceMetres; }
    }
}
