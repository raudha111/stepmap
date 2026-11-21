package com.finalyear.stepmap.utils;

import com.finalyear.stepmap.model.MapCoordinate;

import java.util.ArrayList;
import java.util.List;

/** Generates map coordinates between endpoints at the configured path spacing. */
public class IntermediateNodeGenerator {

    // =====================================
    // CLASS CONSTANTS
    // =====================================

    private static final double NODE_SPACING_METRES = 5.0;

    // =====================================
    // FIELDS
    // =====================================

    private final double metresPerPixel;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates a generator using the floor's metres-per-pixel scale.
    public IntermediateNodeGenerator(double metresPerPixel) {
        this.metresPerPixel = metresPerPixel;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Returns intermediate coordinates between the supplied endpoints.
    public List<MapCoordinate> generate(
            MapCoordinate start,
            MapCoordinate end
    ) {
        List<MapCoordinate> intermediateNodes = new ArrayList<>();

        if (start == null || end == null || metresPerPixel <= 0) {
            return intermediateNodes;
        }

        double deltaX = end.getXCoord() - start.getXCoord();
        double deltaY = end.getYCoord() - start.getYCoord();

        double pixelDistance = Math.sqrt(
                (deltaX * deltaX) + (deltaY * deltaY)
        );

        double distanceMetres = pixelDistance * metresPerPixel;

        if (distanceMetres <= NODE_SPACING_METRES) {
            return intermediateNodes;
        }

        double unitX = deltaX / pixelDistance;
        double unitY = deltaY / pixelDistance;

        double spacingInPixels = NODE_SPACING_METRES / metresPerPixel;

        for (double distance = spacingInPixels;
             distance < pixelDistance;
             distance += spacingInPixels) {

            double x = start.getXCoord() + (unitX * distance);
            double y = start.getYCoord() + (unitY * distance);

            intermediateNodes.add(new MapCoordinate(x, y));
        }

        return intermediateNodes;
    }
}
