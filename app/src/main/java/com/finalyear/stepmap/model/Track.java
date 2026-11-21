package com.finalyear.stepmap.model;

/** Stores a recorded pedestrian position and its timing information. */
public class Track {

    // =====================================
    // Fields
    // =====================================

    public String trackId;
    public double currX;
    public double currY;
    public String trackRoomId;
    public String pedId;
    public String currFloorId;
    public String trackTimestamp;
    public String trackStartTimestamp;
    public String trackEndTimestamp;

    // =====================================
    // Constructors
    // =====================================

    public Track(String trackId, double currX, double currY, String trackRoomId,
                 String pedId, String currFloorId, String trackTimestamp,
                 String trackStartTimestamp, String trackEndTimestamp) {
        this.trackId = trackId;
        this.currX = currX;
        this.currY = currY;
        this.trackRoomId = trackRoomId;
        this.pedId = pedId;
        this.currFloorId = currFloorId;
        this.trackTimestamp = trackTimestamp;
        this.trackStartTimestamp = trackStartTimestamp;
        this.trackEndTimestamp = trackEndTimestamp;
    }

    // =====================================
    // Getters
    // =====================================

    public String getTrackId() {
        return trackId;
    }

    public double getCurrX() {
        return currX;
    }

    public double getCurrY() {
        return currY;
    }

    public String getTrackRoomId() {
        return trackRoomId;
    }

    public String getPedId() {
        return pedId;
    }

    public String getCurrFloorId() {
        return currFloorId;
    }

    public String getTrackTimestamp() {
        return trackTimestamp;
    }

    public String getTrackStartTimestamp() {
        return trackStartTimestamp;
    }

    public String getTrackEndTimestamp() {
        return trackEndTimestamp;
    }
}
