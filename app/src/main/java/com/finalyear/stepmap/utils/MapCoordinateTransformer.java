package com.finalyear.stepmap.utils;

import android.graphics.PointF;

import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.MapMetadata;

/** Converts positions between original floor-plan and decoded bitmap coordinates. */
public class MapCoordinateTransformer {

    // =====================================
    // FIELDS
    // =====================================

    private final MapMetadata metadata;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates a transformer using the floor-plan image metadata.
    public MapCoordinateTransformer(MapMetadata metadata) {
        this.metadata = metadata;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Converts original image coordinates to decoded bitmap coordinates.
    public PointF originalToBitmap(
            double originalX,
            double originalY,
            int bitmapWidth,
            int bitmapHeight
    ) {
        float bitmapX = (float) (
                originalX * bitmapWidth / metadata.getImageWidth()
        );

        float bitmapY = (float) (
                originalY * bitmapHeight / metadata.getImageHeight()
        );

        return new PointF(bitmapX, bitmapY);
    }

    // Converts decoded bitmap coordinates to original image coordinates.
    public PointF bitmapToOriginal(
            float bitmapX,
            float bitmapY,
            int bitmapWidth,
            int bitmapHeight
    ) {
        float originalX = (float) (
                bitmapX * metadata.getImageWidth() / bitmapWidth
        );

        float originalY = (float) (
                bitmapY * metadata.getImageHeight() / bitmapHeight
        );

        return new PointF(originalX, originalY);
    }

    // Converts decoded bitmap coordinates to an original-image coordinate object.
    public MapCoordinate bitmapToOriginalCoordinate(
            float bitmapX,
            float bitmapY,
            int bitmapWidth,
            int bitmapHeight
    ) {
        double originalX =
                bitmapX * metadata.getImageWidth() / bitmapWidth;

        double originalY =
                bitmapY * metadata.getImageHeight() / bitmapHeight;

        return new MapCoordinate(originalX, originalY);
    }
}
