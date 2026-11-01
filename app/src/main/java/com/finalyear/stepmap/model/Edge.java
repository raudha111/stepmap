package com.finalyear.stepmap.model;

public class Edge {
    public String edgeId;
    public double edgeWeight;
    public String edgeStart; // References NODE_ID
    public String edgeEnd;   // References NODE_ID

    public Edge(String edgeId, double edgeWeight, String edgeStart, String edgeEnd) {
        this.edgeId = edgeId;
        this.edgeWeight = edgeWeight;
        this.edgeStart = edgeStart;
        this.edgeEnd = edgeEnd;
    }

    public String getEdgeId() { return edgeId; }
    public double getEdgeWeight() { return edgeWeight; }
    public String getEdgeStart() { return edgeStart; }
    public String getEdgeEnd() { return edgeEnd; }
}