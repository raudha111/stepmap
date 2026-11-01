package com.finalyear.stepmap.model;

public class Node {
    public String nodeId;
    public double xCoord;
    public double yCoord;
    public String nodeType;
    public String floorId;

    public Node(String nodeId, double xCoord, double yCoord, String nodeType, String floorId) {
        this.nodeId = nodeId;
        this.xCoord = xCoord;
        this.yCoord = yCoord;
        this.nodeType = nodeType;
        this.floorId = floorId;
    }

    public String getNodeId() { return nodeId; }
    public double getXCoord() { return xCoord; }
    public double getYCoord() { return yCoord; }
    public String getNodeType() { return nodeType; }
    public String getFloorId() { return floorId; }
}