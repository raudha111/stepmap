package com.finalyear.stepmap.model;

/** Represents a weighted connection between two graph nodes. */
public class Edge {

    // =====================================
    // Fields
    // =====================================

    public String edgeId;
    public double edgeWeight;
    public String edgeStart;
    public String edgeEnd;
    public String connectionId;

    // =====================================
    // Constructors
    // =====================================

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

    // =====================================
    // Getters
    // =====================================

    public String getEdgeId() {
        return edgeId;
    }

    public String getConnectionId() {
        return connectionId;
    }

    public double getEdgeWeight() {
        return edgeWeight;
    }

    public String getEdgeStart() {
        return edgeStart;
    }

    public String getEdgeEnd() {
        return edgeEnd;
    }
}
