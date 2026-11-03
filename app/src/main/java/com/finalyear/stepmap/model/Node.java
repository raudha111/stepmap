package com.finalyear.stepmap.model;

public class Node {

    private final String nodeId;
    private final MapCoordinate coordinate;
    private final String nodeType;
    private final String floorId;

    public Node(
            String nodeId,
            MapCoordinate coordinate,
            String nodeType,
            String floorId
    ) {
        this.nodeId = nodeId;
        this.coordinate = coordinate;
        this.nodeType = nodeType;
        this.floorId = floorId;
    }

    public String getNodeId() {
        return nodeId;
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