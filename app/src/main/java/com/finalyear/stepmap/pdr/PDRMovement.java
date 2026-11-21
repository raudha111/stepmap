package com.finalyear.stepmap.pdr;

import android.util.Log;

import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.MapCoordinate;

/** Calculates stride length, map displacement, and floor-scale movement values. */
public class PDRMovement {

    // =====================================
    // CLASS CONSTANTS
    // =====================================

    private static final String TAG = "PDR_STRIDE";
    private static final double STEP_LENGTH_HEIGHT_COEFFICIENT = 0.414;
    private static final double CENTIMETRES_PER_METRE = 100.0;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the PDR movement helper.
    public PDRMovement() {
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Estimates step length in metres from a profile height in centimetres.
    public static double estimateStepLengthMetres(double heightCentimetres) {
        if (!Double.isFinite(heightCentimetres) || heightCentimetres <= 0.0) {
            Log.e(TAG, "Invalid profile height in centimetres: " + heightCentimetres);
            throw new IllegalArgumentException("Profile height must be finite and positive");
        }

        double heightMetres = heightCentimetres / CENTIMETRES_PER_METRE;
        double stepLengthMetres = STEP_LENGTH_HEIGHT_COEFFICIENT * heightMetres;
        if (!Double.isFinite(stepLengthMetres) || stepLengthMetres <= 0.0) {
            Log.e(TAG, "Calculated step length is invalid: " + stepLengthMetres);
            throw new IllegalStateException("Calculated step length must be finite and positive");
        }

        Log.d(TAG, "heightCm=" + heightCentimetres
                + " stepLengthMetres=" + stepLengthMetres);
        return stepLengthMetres;
    }

    // Converts a valid stored step length to pixels using the selected floor scale.
    public static double calculatePixelsPerStep(
            double stepLengthMetres,
            Floor selectedFloor
    ) {
        if (!Double.isFinite(stepLengthMetres) || stepLengthMetres <= 0.0) {
            Log.e(TAG, "Invalid step length in metres: " + stepLengthMetres);
            throw new IllegalArgumentException("Step length must be finite and positive");
        }
        if (selectedFloor == null) {
            Log.e(TAG, "Cannot calculate pixels per step without a selected floor");
            throw new IllegalArgumentException("A selected floor is required");
        }

        double metresPerPixel = selectedFloor.getMetresPerPixel();
        if (!Double.isFinite(metresPerPixel) || metresPerPixel <= 0.0) {
            Log.e(TAG, "Invalid floor scale in metres per pixel: " + metresPerPixel);
            throw new IllegalArgumentException("Floor scale must be finite and positive");
        }

        double pixelsPerStep = stepLengthMetres / metresPerPixel;
        if (!Double.isFinite(pixelsPerStep) || pixelsPerStep <= 0.0) {
            Log.e(TAG, "Calculated pixels per step is invalid: " + pixelsPerStep);
            throw new IllegalStateException("Pixels per step must be finite and positive");
        }

        Log.d(TAG, "stepLengthMetres=" + stepLengthMetres
                + " metresPerPixel=" + metresPerPixel
                + " pixelsPerStep=" + pixelsPerStep);
        return pixelsPerStep;
    }

    // Converts one step and compass heading into an original-map coordinate displacement.
    public static MapCoordinate calculateDisplacementPixels(
            double pixelsPerStep,
            float headingDegrees
    ) {
        if (!Double.isFinite(pixelsPerStep) || pixelsPerStep <= 0.0) {
            Log.e(TAG, "Invalid pixels per step: " + pixelsPerStep);
            throw new IllegalArgumentException("Pixels per step must be finite and positive");
        }
        if (Float.isNaN(headingDegrees) || Float.isInfinite(headingDegrees)) {
            Log.e(TAG, "Cannot calculate displacement with an invalid heading");
            throw new IllegalArgumentException("Heading must be finite");
        }

        double normalizedHeading = (headingDegrees % 360.0 + 360.0) % 360.0;
        double headingRadians = Math.toRadians(normalizedHeading);
        double deltaX = pixelsPerStep * Math.sin(headingRadians);
        double deltaY = -pixelsPerStep * Math.cos(headingRadians);
        if (!Double.isFinite(deltaX) || !Double.isFinite(deltaY)) {
            Log.e(TAG, "Calculated map displacement is invalid");
            throw new IllegalStateException("Map displacement must be finite");
        }

        return new MapCoordinate(deltaX, deltaY);
    }
}
