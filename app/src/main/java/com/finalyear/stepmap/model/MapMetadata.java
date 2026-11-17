package com.finalyear.stepmap.model;

// This is the model class for FLOOR PLAN metadata

public class MapMetadata {
    private double imageWidth;
    private double imageHeight;
    private double metrePerPixel;
    private boolean scaleVerified;
    private String imageReference;

    public MapMetadata(double imageWidth, double imageHeight, double metrePerPixel, boolean scaleVerified) {
        this(null, imageWidth, imageHeight, metrePerPixel, scaleVerified);
    }

    public MapMetadata(String imageReference, double imageWidth, double imageHeight,
                       double metrePerPixel, boolean scaleVerified) {
        this.imageReference = imageReference;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.metrePerPixel = metrePerPixel;
        this.scaleVerified = scaleVerified;
    }

    public double getImageWidth() { return imageWidth; }
    public double getImageHeight() { return imageHeight; }
    public double getMetrePerPixel() { return metrePerPixel; }
    public boolean isScaleVerified() { return scaleVerified; }
    public String getImageReference() { return imageReference; }

}
