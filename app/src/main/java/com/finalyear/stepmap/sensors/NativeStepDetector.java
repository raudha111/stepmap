package com.finalyear.stepmap.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

/** Counts step events reported by Android's native step detector sensor. */
public final class NativeStepDetector implements SensorEventListener {
    private static final String TAG = "StepMapSteps";

    private final SensorManager sensorManager;
    private final Sensor stepSensor;
    private int stepCount;
    private boolean registered;
    private OnStepCountChangedListener stepCountChangedListener;

    public interface OnStepCountChangedListener {
        void onStepCountChanged(int stepCount);
    }

    public NativeStepDetector(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        stepSensor = sensorManager == null
                ? null : sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        if (stepSensor == null) {
            Log.w(TAG, "step detector unavailable on this device");
        } else {
            Log.i(TAG, "step detector available: " + stepSensor.getName());
        }
    }

    /** Registers the detector once; each event contributes one detected step. */
    public void start() {
        if (registered || sensorManager == null || stepSensor == null) return;
        registered = sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL);
        if (!registered) Log.e(TAG, "step detector listener registration failed");
    }

    /** Unregisters safely and retains the running count while this instance lives. */
    public void stop() {
        if (!registered || sensorManager == null) return;
        sensorManager.unregisterListener(this, stepSensor);
        registered = false;
    }

    public boolean isAvailable() { return stepSensor != null; }

    public boolean isRegistered() { return registered; }

    public int getStepCount() { return stepCount; }

    public void setOnStepCountChangedListener(OnStepCountChangedListener listener) {
        stepCountChangedListener = listener;
    }

    /**
     * Resets the step count when a new navigation session starts.
     */
    public void resetStepCount() {
        stepCount = 0;

        Log.i(TAG, "step count reset");

        if (stepCountChangedListener != null) {
            stepCountChangedListener.onStepCountChanged(stepCount);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_STEP_DETECTOR) return;
        stepCount++;
        Log.i(TAG, "step detected timestampNs=" + event.timestamp
                + " accuracy=" + event.accuracy
                + " total=" + stepCount);
        if (stepCountChangedListener != null) {
            stepCountChangedListener.onStepCountChanged(stepCount);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        Log.i(TAG, "step detector accuracy changed=" + accuracy);
    }
}
