package com.finalyear.stepmap.model;

// Model class for the sequence

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WalkablePath {

    private final String pathId;
    private final String floorId;
    private final List<String> nodeIds;

    public WalkablePath(String pathId, String floorId, List<String> nodeIds) {
        this.pathId = pathId;
        this.floorId = floorId;
        this.nodeIds = new ArrayList<>(nodeIds);
    }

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
