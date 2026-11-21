package com.finalyear.stepmap.model;

/** Stores a point in the original floor-plan coordinate system. */
public class MapCoordinate {

    // =====================================
    // Fields
    // =====================================

    public double xCoord;
    public double yCoord;

    // =====================================
    // Constructors
    // =====================================

    public MapCoordinate(double xCoord, double yCoord) {
        this.xCoord = xCoord;
        this.yCoord = yCoord;
    }

    // =====================================
    // Getters
    // =====================================

    public double getXCoord() {
        return xCoord;
    }

    public double getYCoord() {
        return yCoord;
    }
}
