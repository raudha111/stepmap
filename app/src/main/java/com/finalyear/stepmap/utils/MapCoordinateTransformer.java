package com.finalyear.stepmap.utils;

import android.graphics.PointF;

import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.MapMetadata;

public class MapCoordinateTransformer {

    private final MapMetadata metadata;

    public MapCoordinateTransformer(MapMetadata metadata) {
        this.metadata = metadata;
    }

    // Convert original PNG coordinates to decoded bitmap coordinates.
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

    // Convert decoded bitmap coordinates back to original PNG coordinates.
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

    // Convert decoded bitmap coordinates to original PNG coordinates.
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