package com.finalyear.stepmap.model;

/** Database-backed floor identity and source map calibration. */
public final class Floor {

    // =====================================
    // Fields
    // =====================================

    private final String floorId;
    private final int floorNumber;
    private final String mapImage;
    private final String pinHash;
    private final int originalImageWidth;
    private final int originalImageHeight;
    private final double metresPerPixel;
    private final String buildingId;
    private final String adminId;

    // =====================================
    // Constructors
    // =====================================

    public Floor(
            String floorId,
            int floorNumber,
            String mapImage,
            String pinHash,
            int originalImageWidth,
            int originalImageHeight,
            double metresPerPixel,
            String buildingId,
            String adminId
    ) {
        this.floorId = floorId;
        this.floorNumber = floorNumber;
        this.mapImage = mapImage;
        this.pinHash = pinHash;
        this.originalImageWidth = originalImageWidth;
        this.originalImageHeight = originalImageHeight;
        this.metresPerPixel = metresPerPixel;
        this.buildingId = buildingId;
        this.adminId = adminId;
    }

    // =====================================
    // Getters
    // =====================================

    public String getFloorId() {
        return floorId;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public String getMapImage() {
        return mapImage;
    }

    public String getPinHash() {
        return pinHash;
    }

    public int getOriginalImageWidth() {
        return originalImageWidth;
    }

    public int getOriginalImageHeight() {
        return originalImageHeight;
    }

    public double getMetresPerPixel() {
        return metresPerPixel;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public String getAdminId() {
        return adminId;
    }

    public MapMetadata getMapMetadata() {
        return new MapMetadata(
                mapImage,
                originalImageWidth,
                originalImageHeight,
                metresPerPixel,
                false
        );
    }
}
