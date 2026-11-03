package com.finalyear.stepmap.model;

// Model class for individual coordinate

public class MapCoordinate {
    public double xCoord;
    public double yCoord;

    public MapCoordinate(double xCoord, double yCoord) {
        this.xCoord = xCoord;
        this.yCoord = yCoord;
    }

    public double getXCoord() { return xCoord; }
    public double getYCoord() { return yCoord; }
}