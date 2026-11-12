package com.finalyear.stepmap;

import com.finalyear.stepmap.algorithm.Dijkstra;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.WalkablePath;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GraphBuilder {

    public static Dijkstra buildGraph(
            String floorKey,
            NodeRepository nodeRepository,
            WalkPathRepository walkPathRepository
    ) {

        Dijkstra dijkstra = new Dijkstra();

        // Retrieve all nodes and paths for the selected floor.
        List<Node> nodes = nodeRepository.getNodes(floorKey);
        List<WalkablePath> paths = walkPathRepository.getPaths(floorKey);

        // Create a lookup table using node IDs.
        Map<String, Node> nodeLookup = new HashMap<>();

        for (Node node : nodes) {

            nodeLookup.put(node.getNodeId(), node);

            // Include every node, even if it has no connections.
            dijkstra.addNode(node.getNodeId());
        }

        int edgeCounter = 1;

        // Convert each saved path into individual graph edges.
        for (WalkablePath path : paths) {

            List<String> nodeIds = path.getNodeIds();

            // A path needs at least two nodes to form an edge.
            for (int i = 0; i < nodeIds.size() - 1; i++) {

                String startId = nodeIds.get(i);
                String endId = nodeIds.get(i + 1);

                Node startNode = nodeLookup.get(startId);
                Node endNode = nodeLookup.get(endId);

                // Skip connections with missing nodes.
                if (startNode == null || endNode == null) {
                    continue;
                }

                MapCoordinate startCoordinate =
                        startNode.getCoordinate();

                MapCoordinate endCoordinate =
                        endNode.getCoordinate();

                // Calculate Euclidean distance.
                double deltaX =
                        endCoordinate.getXCoord()
                                - startCoordinate.getXCoord();

                double deltaY =
                        endCoordinate.getYCoord()
                                - startCoordinate.getYCoord();

                double distance = Math.sqrt(
                        (deltaX * deltaX) + (deltaY * deltaY)
                );

                // Add a bidirectional edge.
                String edgeId = "EDGE_" + edgeCounter++;

                dijkstra.addEdge(
                        edgeId,
                        startId,
                        endId,
                        distance
                );
            }
        }

        return dijkstra;
    }
}
