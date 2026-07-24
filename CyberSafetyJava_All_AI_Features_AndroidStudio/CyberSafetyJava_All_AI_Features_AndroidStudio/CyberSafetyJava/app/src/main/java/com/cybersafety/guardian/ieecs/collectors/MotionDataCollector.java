package com.cybersafety.guardian.ieecs.collectors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceCollector;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Collects high-frequency motion data (Accelerometer/Gyroscope) during the incident.
 * Essential for fall detection, struggle analysis, and vehicle motion detection.
 */
public class MotionDataCollector implements IEvidenceCollector, SensorEventListener {

    private final SensorManager sensorManager;
    private final Sensor accelerometer;
    private final Sensor gyroscope;
    
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private String currentIncidentId;
    
    // In-memory buffer. For extreme duration, this should stream directly to disk.
    private final JSONArray eventBuffer = new JSONArray();
    private final Context context;

    public MotionDataCollector(Context context) {
        this.context = context.getApplicationContext();
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
    }

    @Override
    public void startCollecting(String incidentId) {
        if (!isRunning.compareAndSet(false, true)) return;
        this.currentIncidentId = incidentId;
        
        // SENSOR_DELAY_NORMAL is used to preserve battery while providing enough forensic context.
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
        if (gyroscope != null) {
            sensorManager.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    public void stopCollecting(EvidenceCallback callback) {
        if (!isRunning.compareAndSet(true, false)) return;
        
        sensorManager.unregisterListener(this);
        
        new Thread(() -> {
            try {
                File outputFile = new File(context.getCacheDir(), "motion_" + currentIncidentId + ".json");
                try (FileWriter writer = new FileWriter(outputFile)) {
                    JSONObject wrapper = new JSONObject();
                    wrapper.put("incidentId", currentIncidentId);
                    wrapper.put("events", eventBuffer);
                    writer.write(wrapper.toString(4));
                }
                callback.onEvidenceReady(outputFile, EvidenceType.MOTION_TELEMETRY);
            } catch (Exception e) {
                callback.onError(e);
            }
        }).start();
    }

    @Override
    public EvidenceType getEvidenceType() {
        return EvidenceType.MOTION_TELEMETRY;
    }

    @Override
    public boolean isRunning() {
        return isRunning.get();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!isRunning.get()) return;
        
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", event.sensor.getType() == Sensor.TYPE_ACCELEROMETER ? "ACCELEROMETER" : "GYROSCOPE");
            obj.put("timestamp", System.currentTimeMillis());
            obj.put("x", event.values[0]);
            obj.put("y", event.values[1]);
            obj.put("z", event.values[2]);
            synchronized (eventBuffer) {
                eventBuffer.put(obj);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Ignored for raw data collection
    }
}
