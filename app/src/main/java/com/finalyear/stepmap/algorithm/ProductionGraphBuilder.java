package com.finalyear.stepmap.algorithm;

import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.model.Edge;
import com.finalyear.stepmap.model.Node;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Builds a routing-only in-memory graph from persisted nodes and edges for one floor. */
public final class ProductionGraphBuilder {

    public ProductionFloorGraph buildForFloor(String floorId, NodeRepository nodeRepository,
                                              WalkPathRepository walkPathRepository) {
        if (floorId == null || nodeRepository == null || walkPathRepository == null) {
            throw new IllegalArgumentException("Floor and database repositories are required");
        }
        return build(floorId, nodeRepository.getNodes(floorId), walkPathRepository.getEdges(floorId));
    }

    /** Exposed for focused tests; production screens should use buildForFloor(). */
    public ProductionFloorGraph build(String floorId, List<Node> floorNodes, List<Edge> edges) {
        if (floorId == null || floorNodes == null || edges == null) {
            throw new IllegalArgumentException("Floor graph data is required");
        }
        Map<String, Node> nodesById = new LinkedHashMap<>();
        Dijkstra dijkstra = new Dijkstra();
        for (Node node : floorNodes) {
            if (node == null || node.getNodeId() == null || !floorId.equals(node.getFloorId())) {
                throw new IllegalArgumentException("Every graph node must belong to the selected floor");
            }
            if (nodesById.put(node.getNodeId(), node) != null) {
                throw new IllegalArgumentException("Duplicate node ID in floor graph: " + node.getNodeId());
            }
            dijkstra.addNode(node.getNodeId());
        }

        List<Edge> acceptedEdges = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge == null || edge.getEdgeId() == null || edge.getEdgeStart() == null
                    || edge.getEdgeEnd() == null || edge.getEdgeStart().equals(edge.getEdgeEnd())) {
                throw new IllegalArgumentException("Graph edge has invalid endpoints");
            }
            if (!nodesById.containsKey(edge.getEdgeStart()) || !nodesById.containsKey(edge.getEdgeEnd())) {
                throw new IllegalArgumentException("Edge " + edge.getEdgeId()
                        + " references a node outside the selected floor graph");
            }
            double weight = edge.getEdgeWeight();
            if (!(weight > 0) || Double.isInfinite(weight) || Double.isNaN(weight)) {
                throw new IllegalArgumentException("Edge " + edge.getEdgeId() + " has an invalid metre weight");
            }
            dijkstra.addEdge(edge.getEdgeId(), edge.getEdgeStart(), edge.getEdgeEnd(), weight);
            acceptedEdges.add(edge);
        }
        return new ProductionFloorGraph(floorId, nodesById, acceptedEdges, dijkstra);
    }
}
