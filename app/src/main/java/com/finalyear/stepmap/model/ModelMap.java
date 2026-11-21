package com.finalyear.stepmap.model;

/** Stores map identity, display, access, and demo information. */
public class ModelMap {

    // =====================================
    // Fields
    // =====================================

    public String mapId;
    public String mapName;
    public String mapCreateDate;
    public String mapPin;
    public String adminId;
    public final boolean demo;
    public final boolean restricted;

    // =====================================
    // Constructors
    // =====================================

    public ModelMap(
            String mapId,
            String mapName,
            String mapCreateDate,
            String mapPin,
            String adminId,
            boolean demo,
            boolean restricted
    ) {
        this.mapId = mapId;
        this.mapName = mapName;
        this.mapCreateDate = mapCreateDate;
        this.mapPin = mapPin;
        this.adminId = adminId;
        this.demo = demo;
        this.restricted = restricted;
    }

    // =====================================
    // Getters
    // =====================================

    public String getMapId() {
        return mapId;
    }

    public String getMapName() {
        return mapName;
    }
    public String getMapCreateDate() {
        return mapCreateDate;
    }

    public String getMapPin() {
        return mapPin;
    }

    public String getAdminId() {
        return adminId;
    }

    public boolean isDemo() {
        return demo;
    }

    public boolean isRestricted() {
        return restricted;
    }

}
