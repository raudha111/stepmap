package com.finalyear.stepmap.model;

/** Room-specific data and its one-to-one navigation-node identity. */
public final class Room {
    private final String roomId;
    private final String roomPin;
    private final String floorId;
    private final String nodeId;

    public Room(String roomId, String roomPin, String floorId, String nodeId) {
        this.roomId = roomId;
        this.roomPin = roomPin;
        this.floorId = floorId;
        this.nodeId = nodeId;
    }

    public String getRoomId() { return roomId; }
    public String getRoomPin() { return roomPin; }
    public String getFloorId() { return floorId; }
    public String getNodeId() { return nodeId; }
}
