package com.finalyear.stepmap.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

import java.util.Locale;

/** Estimates the phone's forward heading from Android's fused rotation vector. */
public final class HeadingEstimator implements SensorEventListener {
    private static final String TAG = "StepMapHeading";
    private static final long MIN_LOG_INTERVAL_NS = 250_000_000L;
    private static final long QUIET_LOG_INTERVAL_NS = 2_000_000_000L;
    private static final float LOG_CHANGE_DEGREES = 2.0f;
    private static final float QUIET_LOG_CHANGE_DEGREES = 0.5f;

    private final SensorManager sensorManager;
    private final Sensor rotationVectorSensor;
    private final float[] rotationMatrix = new float[9];

    private volatile float latestHeadingDegrees = Float.NaN;
    private volatile String latestCardinalDirection = "UNKNOWN";
    private volatile long latestTimestampNs;
    private volatile float latestHeadingAccuracyRadians = -1.0f;
    private volatile int latestSensorAccuracy = SensorManager.SENSOR_STATUS_UNRELIABLE;

    private boolean registered;
    private float lastLoggedHeadingDegrees = Float.NaN;
    private long lastLoggedTimestampNs;
    private OnHeadingChangedListener headingChangedListener;

    public interface OnHeadingChangedListener {
        void onHeadingChanged(float headingDegrees, String cardinalDirection);
    }

    public HeadingEstimator(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        rotationVectorSensor = sensorManager == null
                ? null : sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotationVectorSensor == null) {
            Log.w(TAG, "rotation vector sensor unavailable; heading estimation disabled");
        } else {
            Log.i(TAG, "rotation vector sensor available: " + rotationVectorSensor.getName());
        }
    }

    /** Starts rotation-vector updates once. */
    public void start() {
        if (registered || sensorManager == null || rotationVectorSensor == null) return;
        registered = sensorManager.registerListener(
                this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME);
        if (!registered) Log.e(TAG, "rotation vector listener registration failed");
    }

    /** Stops rotation-vector updates safely. */
    public void stop() {
        if (!registered || sensorManager == null) return;
        sensorManager.unregisterListener(this, rotationVectorSensor);
        registered = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR || event.values.length < 3) return;

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);

        // For the fixed upright posture, the walking-facing axis is opposite the
        // screen normal (device +Z). Transform that device axis into world space.
        float east = -rotationMatrix[2];
        float north = -rotationMatrix[5];
        if (east * east + north * north < 1.0e-6f) return;

        float heading = (float) Math.toDegrees(Math.atan2(east, north));
        heading = (heading % 360.0f + 360.0f) % 360.0f;

        latestHeadingDegrees = heading;
        latestCardinalDirection = cardinalDirectionFor(heading);
        latestTimestampNs = event.timestamp;
        latestSensorAccuracy = event.accuracy;
        latestHeadingAccuracyRadians = event.values.length > 4 ? event.values[4] : -1.0f;

        maybeLogHeading(event.timestamp, heading);
        if (headingChangedListener != null) {
            headingChangedListener.onHeadingChanged(heading, latestCardinalDirection);
        }
    }

    private void maybeLogHeading(long timestampNs, float headingDegrees) {
        if (Float.isNaN(lastLoggedHeadingDegrees)) {
            logHeading(timestampNs, headingDegrees);
            return;
        }

        long elapsedNs = timestampNs - lastLoggedTimestampNs;
        float change = angularDifferenceDegrees(headingDegrees, lastLoggedHeadingDegrees);
        if ((elapsedNs >= MIN_LOG_INTERVAL_NS && change >= LOG_CHANGE_DEGREES)
                || (elapsedNs >= QUIET_LOG_INTERVAL_NS
                && change >= QUIET_LOG_CHANGE_DEGREES)) {
            logHeading(timestampNs, headingDegrees);
        }
    }

    private void logHeading(long timestampNs, float headingDegrees) {
        Log.i(TAG, String.format(Locale.US, "Heading: %.1f° | Direction: %s",
                headingDegrees, cardinalDirectionFor(headingDegrees)));
        lastLoggedHeadingDegrees = headingDegrees;
        lastLoggedTimestampNs = timestampNs;
    }

    private static float angularDifferenceDegrees(float first, float second) {
        float difference = Math.abs(first - second) % 360.0f;
        return Math.min(difference, 360.0f - difference);
    }

    private static String cardinalDirectionFor(float headingDegrees) {
        if (headingDegrees >= 315.0f || headingDegrees < 45.0f) return "NORTH";
        if (headingDegrees < 135.0f) return "EAST";
        if (headingDegrees < 225.0f) return "SOUTH";
        return "WEST";
    }

    public float getLatestHeadingDegrees() {
        return latestHeadingDegrees;
    }

    public String getLatestCardinalDirection() {
        return latestCardinalDirection;
    }

    public long getLatestTimestampNs() {
        return latestTimestampNs;
    }

    /** Returns the estimated heading accuracy in radians, or -1 if unavailable. */
    public float getLatestHeadingAccuracyRadians() {
        return latestHeadingAccuracyRadians;
    }

    /** Returns the Android sensor accuracy status. */
    public int getLatestSensorAccuracy() {
        return latestSensorAccuracy;
    }

    public void setOnHeadingChangedListener(OnHeadingChangedListener listener) {
        headingChangedListener = listener;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) return;
        latestSensorAccuracy = accuracy;
        Log.i(TAG, "Rotation vector accuracy changed: " + accuracy);
    }
}
