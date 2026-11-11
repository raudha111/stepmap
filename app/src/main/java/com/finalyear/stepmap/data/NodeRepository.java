
package com.finalyear.stepmap.data;

import com.finalyear.stepmap.model.Node;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NodeRepository {

    private final Map<String, List<Node>> nodesByFloor = new HashMap<>();

    // Retrieve all nodes belonging to a floor.
    public List<Node> getNodes(String floorKey) {
        List<Node> nodes = nodesByFloor.get(floorKey);

        if (nodes == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(nodes);
    }

    // Add a new node.
    public void addNode(String floorKey, Node node) {
        if (floorKey == null || node == null) {
            return;
        }

        nodesByFloor
                .computeIfAbsent(floorKey, key -> new ArrayList<>())
                .add(node);
    }

    public void updateNode(String floorKey, Node updatedNode) {

        List<Node> nodes = nodesByFloor.get(floorKey);

        if (nodes == null) {
            return;
        }

        for (int i = 0; i < nodes.size(); i++) {

            if (nodes.get(i).getNodeId()
                    .equals(updatedNode.getNodeId())) {

                nodes.set(i, updatedNode);
                return;
            }
        }
    }

    // Remove a node using its ID.
    public void removeNode(String floorKey, String nodeId) {
        List<Node> nodes = nodesByFloor.get(floorKey);

        if (nodes == null || nodeId == null) {
            return;
        }

        nodes.removeIf(node -> node.getNodeId().equals(nodeId));
    }

    // Check whether a floor contains any nodes.
    public boolean hasNodes(String floorKey) {
        List<Node> nodes = nodesByFloor.get(floorKey);
        return nodes != null && !nodes.isEmpty();
    }
}
