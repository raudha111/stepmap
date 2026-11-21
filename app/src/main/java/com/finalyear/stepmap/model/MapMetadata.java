package com.finalyear.stepmap.model;

/** Stores the source image dimensions and calibration used to render a floor plan. */
public class MapMetadata {

    // =====================================
    // Fields
    // =====================================

    private double imageWidth;
    private double imageHeight;
    private double metrePerPixel;
    private boolean scaleVerified;
    private String imageReference;

    // =====================================
    // Constructors
    // =====================================

    public MapMetadata(
            double imageWidth,
            double imageHeight,
            double metrePerPixel,
            boolean scaleVerified
    ) {
        this(null, imageWidth, imageHeight, metrePerPixel, scaleVerified);
    }

    public MapMetadata(
            String imageReference,
            double imageWidth,
            double imageHeight,
            double metrePerPixel,
            boolean scaleVerified
    ) {
        this.imageReference = imageReference;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.metrePerPixel = metrePerPixel;
        this.scaleVerified = scaleVerified;
    }

    // =====================================
    // Getters
    // =====================================

    public double getImageWidth() {
        return imageWidth;
    }

    public double getImageHeight() {
        return imageHeight;
    }

    public double getMetrePerPixel() {
        return metrePerPixel;
    }

    public boolean isScaleVerified() {
        return scaleVerified;
    }

    public String getImageReference() {
        return imageReference;
    }
}
