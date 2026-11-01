package com.finalyear.stepmap.model;

import java.util.List;

public final class Building {
    public final String buildId;
    public final String mapId;
    public final String adminId;
    public final String buildName;
    public final String buildSubtitle;
    public final String buildPin;
    public final Integer floorCount;
    public final List<String> floorNumbers;
    public final boolean demo;
    public final boolean restricted;

    public Building(String buildId, String mapId, String adminId, String buildName,
                    String buildSubtitle, String buildPin, Integer floorCount,
                    List<String> floorNumbers, boolean demo, boolean restricted) {
        this.buildId = buildId;
        this.mapId = mapId;
        this.adminId = adminId;
        this.buildName = buildName;
        this.buildSubtitle = buildSubtitle;
        this.buildPin = buildPin;
        this.floorCount = floorCount;
        this.floorNumbers = floorNumbers;
        this.demo = demo;
        this.restricted = restricted;
    }

    // Getters
    public String getBuildId() {
        return buildId;
    }

    public String getMapId() {
        return mapId;
    }

    public String getAdminId() {
        return adminId;
    }

    public String getBuildName() {
        return buildName;
    }

    public String getBuildSubtitle() {
        return buildSubtitle;
    }

    public String getBuildPin() {
        return buildPin;
    }

    public Integer getFloorCount() {
        return floorCount;
    }

    public List<String> getFloorNumbers() {
        return floorNumbers;
    }

    public boolean isDemo() {
        return demo;
    }

    public boolean isRestricted() {
        return restricted;
    }
}