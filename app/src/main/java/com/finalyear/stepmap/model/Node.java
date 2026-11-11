
package com.finalyear.stepmap.model;

public class Node {

    private final String nodeId;
    private final String name;
    private final MapCoordinate coordinate;
    private final String nodeType;
    private final String floorId;

    public Node(
            String nodeId,
            String name,
            MapCoordinate coordinate,
            String nodeType,
            String floorId
    ) {
        this.nodeId = nodeId;
        this.name = name;
        this.coordinate = coordinate;
        this.nodeType = nodeType;
        this.floorId = floorId;
    }

    // Keep the original constructor for temporary nodes
    // and any existing code that still uses four parameters.
    public Node(
            String nodeId,
            MapCoordinate coordinate,
            String nodeType,
            String floorId
    ) {
        this(nodeId, nodeId, coordinate, nodeType, floorId);
    }

    public String getNodeId() {
        return nodeId;
    }

    public String getName() {
        return name;
    }

    public MapCoordinate getCoordinate() {
        return coordinate;
    }

    public String getNodeType() {
        return nodeType;
    }

    public String getFloorId() {
        return floorId;
    }
}
