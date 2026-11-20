package com.finalyear.stepmap.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/** Logs raw motion sensor samples for on-device acquisition checks. */
public final class RawSensorReader implements SensorEventListener {
    private static final String TAG = "StepMapSensors";
    private static final int SAMPLING_PERIOD_US = 20_000;
    private static final long LOG_INTERVAL_NS = 250_000_000L;

    private final SensorManager sensorManager;
    private final List<Sensor> availableSensors = new ArrayList<>();
    private final long[] lastLoggedTimestampNs = new long[3];
    private boolean registered;

    public RawSensorReader(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        addSensor(Sensor.TYPE_ACCELEROMETER, "accelerometer");
        addSensor(Sensor.TYPE_GYROSCOPE, "gyroscope");
        addSensor(Sensor.TYPE_MAGNETIC_FIELD, "magnetometer");
    }

    private void addSensor(int type, String name) {
        Sensor sensor = sensorManager == null ? null : sensorManager.getDefaultSensor(type);
        if (sensor == null) {
            Log.w(TAG, name + " unavailable on this device");
        } else {
            availableSensors.add(sensor);
            Log.i(TAG, name + " available: " + sensor.getName());
        }
    }

    /** Starts each available sensor once at a requested 50 Hz. */
    public void start() {
        if (registered || sensorManager == null || availableSensors.isEmpty()) return;
        boolean anyRegistered = false;
        for (Sensor sensor : availableSensors) {
            boolean success = sensorManager.registerListener(
                    this, sensor, SAMPLING_PERIOD_US);
            anyRegistered |= success;
            if (!success) {
                Log.e(TAG, sensorName(sensor.getType()) + " listener registration failed");
            }
        }
        registered = anyRegistered;
    }

    /** Stops all sensor callbacks; safe to call more than once. */
    public void stop() {
        if (!registered || sensorManager == null) return;
        sensorManager.unregisterListener(this);
        registered = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        int index = sensorIndex(event.sensor.getType());
        if (index < 0) return;
        long timestampNs = event.timestamp;
        if (lastLoggedTimestampNs[index] != 0
                && timestampNs - lastLoggedTimestampNs[index] < LOG_INTERVAL_NS) return;
        lastLoggedTimestampNs[index] = timestampNs;

        String accuracy = event.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE
                ? "UNRELIABLE" : String.valueOf(event.accuracy);
        Log.i(TAG, sensorName(event.sensor.getType())
                + " x=" + event.values[0]
                + " y=" + event.values[1]
                + " z=" + event.values[2]
                + " timestampNs=" + timestampNs
                + " accuracy=" + accuracy);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        Log.i(TAG, sensorName(sensor.getType()) + " accuracy changed=" + accuracy);
    }

    private static int sensorIndex(int type) {
        switch (type) {
            case Sensor.TYPE_ACCELEROMETER: return 0;
            case Sensor.TYPE_GYROSCOPE: return 1;
            case Sensor.TYPE_MAGNETIC_FIELD: return 2;
            default: return -1;
        }
    }

    private static String sensorName(int type) {
        switch (type) {
            case Sensor.TYPE_ACCELEROMETER: return "accelerometer";
            case Sensor.TYPE_GYROSCOPE: return "gyroscope";
            case Sensor.TYPE_MAGNETIC_FIELD: return "magnetometer";
            default: return "sensor-" + type;
        }
    }
}