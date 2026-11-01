package com.finalyear.stepmap.model;

public class Room {
    public String roomId;
    public String roomNumName;
    public String roomPin;
    public String roomEntrance;
    public String floorId;

    public Room(String roomId, String roomNumName, String roomPin, String roomEntrance, String floorId) {
        this.roomId = roomId;
        this.roomNumName = roomNumName;
        this.roomPin = roomPin;
        this.roomEntrance = roomEntrance;
        this.floorId = floorId;
    }

    public String getRoomId() { return roomId; }
    public String getRoomNumName() { return roomNumName; }
    public String getRoomPin() { return roomPin; }
    public String getRoomEntrance() { return roomEntrance; }
    public String getFloorId() { return floorId; }
}