package com.finalyear.stepmap.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Represents an ordered sequence of nodes on a floor. */
public class WalkablePath {

    // =====================================
    // Fields
    // =====================================

    private final String pathId;
    private final String floorId;
    private final List<String> nodeIds;

    // =====================================
    // Constructors
    // =====================================

    public WalkablePath(String pathId, String floorId, List<String> nodeIds) {
        this.pathId = pathId;
        this.floorId = floorId;
        this.nodeIds = new ArrayList<>(nodeIds);
    }

    // =====================================
    // Getters
    // =====================================

    public String getPathId() {
        return pathId;
    }

    public String getFloorId() {
        return floorId;
    }

    public List<String> getNodeIds() {
        return Collections.unmodifiableList(nodeIds);
    }
}
