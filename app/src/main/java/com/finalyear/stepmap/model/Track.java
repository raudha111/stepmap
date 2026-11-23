package com.finalyear.stepmap.model;

/**
 * Stores a completed pedestrian navigation session.
 */
public final class Track {

    // =====================================
    // Fields
    // =====================================

    private final String trackId;
    private final String trackStartTimestamp;
    private final String trackEndTimestamp;
    private final String trackTimestamp;
    private final String pedId;
    private final String trackRoomId;
    private final String currFloorId;
    private final String startNodeId;

    // =====================================
    // Constructor
    // =====================================

    public Track(
            String trackId,
            String trackStartTimestamp,
            String trackEndTimestamp,
            String trackTimestamp,
            String pedId,
            String trackRoomId,
            String currFloorId,
            String startNodeId
    ) {
        this.trackId = trackId;
        this.trackStartTimestamp = trackStartTimestamp;
        this.trackEndTimestamp = trackEndTimestamp;
        this.trackTimestamp = trackTimestamp;
        this.pedId = pedId;
        this.trackRoomId = trackRoomId;
        this.currFloorId = currFloorId;
        this.startNodeId = startNodeId;
    }

    // =====================================
    // Getters
    // =====================================

    public String getTrackId() {
        return trackId;
    }

    public String getTrackStartTimestamp() {
        return trackStartTimestamp;
    }

    public String getTrackEndTimestamp() {
        return trackEndTimestamp;
    }

    public String getTrackTimestamp() {
        return trackTimestamp;
    }

    public String getPedId() {
        return pedId;
    }

    public String getTrackRoomId() {
        return trackRoomId;
    }

    public String getCurrFloorId() {
        return currFloorId;
    }

    public String getStartNodeId() {
        return startNodeId;
    }
}