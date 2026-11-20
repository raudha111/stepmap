package com.finalyear.stepmap.model;

// Model class for the individual edges for the Dijkstra's weight

public class Edge {
    public String edgeId;
    public double edgeWeight;
    public String edgeStart; // References NODE_ID
    public String edgeEnd;   // References NODE_ID
    public String connectionId;

    public Edge(String edgeId, double edgeWeight, String edgeStart, String edgeEnd) {
        this(edgeId, null, edgeWeight, edgeStart, edgeEnd);
    }

    public Edge(String edgeId, String connectionId, double edgeWeight, String edgeStart, String edgeEnd) {
        this.edgeId = edgeId;
        this.connectionId = connectionId;
        this.edgeWeight = edgeWeight;
        this.edgeStart = edgeStart;
        this.edgeEnd = edgeEnd;
    }

    public String getEdgeId() { return edgeId; }
    public String getConnectionId() { return connectionId; }
    public double getEdgeWeight() { return edgeWeight; }
    public String getEdgeStart() { return edgeStart; }
    public String getEdgeEnd() { return edgeEnd; }
}
