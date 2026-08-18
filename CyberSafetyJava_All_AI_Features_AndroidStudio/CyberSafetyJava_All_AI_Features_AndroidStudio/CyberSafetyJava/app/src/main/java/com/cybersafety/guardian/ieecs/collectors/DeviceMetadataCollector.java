package com.cybersafety.guardian.ieecs.collectors;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceCollector;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Collects static and dynamic device metadata at the time of the incident.
 * Ensures the forensic package contains hardware and network state context.
 */
public class DeviceMetadataCollector implements IEvidenceCollector {

    private final Context context;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private String currentIncidentId;

    public DeviceMetadataCollector(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public void startCollecting(String incidentId) {
        if (!isRunning.compareAndSet(false, true)) return;
        this.currentIncidentId = incidentId;
        // Metadata is a point-in-time snapshot, so actual collection happens on stop.
    }

    @Override
    public void stopCollecting(EvidenceCallback callback) {
        if (!isRunning.compareAndSet(true, false)) return;

        new Thread(() -> {
            try {
                JSONObject metadata = collectMetadata();
                File outputFile = new File(context.getCacheDir(), "metadata_" + currentIncidentId + ".json");
                try (FileWriter writer = new FileWriter(outputFile)) {
                    writer.write(metadata.toString(4));
                }
                callback.onEvidenceReady(outputFile, EvidenceType.DEVICE_METADATA);
            } catch (Exception e) {
                callback.onError(e);
            }
        }).start();
    }

    @Override
    public EvidenceType getEvidenceType() {
        return EvidenceType.DEVICE_METADATA;
    }

    @Override
    public boolean isRunning() {
        return isRunning.get();
    }

    private JSONObject collectMetadata() throws JSONException {
        JSONObject data = new JSONObject();
        data.put("incidentId", currentIncidentId);
        data.put("timestamp", System.currentTimeMillis());
        data.put("deviceModel", Build.MODEL);
        data.put("manufacturer", Build.MANUFACTURER);
        data.put("androidVersion", Build.VERSION.RELEASE);
        data.put("sdkInt", Build.VERSION.SDK_INT);

        // Victim Profile Information
        android.content.SharedPreferences prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE);
        data.put("victimName", prefs.getString("name", "Unknown"));
        data.put("victimPhone", prefs.getString("phone", "Unknown"));
        data.put("victimEmail", prefs.getString("email", "Unknown"));
        data.put("victimCity", prefs.getString("city", "Unknown"));

        // Battery
        IntentFilter ifilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = context.registerReceiver(null, ifilter);
        if (batteryStatus != null) {
            int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            float batteryPct = level * 100 / (float) scale;
            int status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                                 status == BatteryManager.BATTERY_STATUS_FULL;
            
            data.put("batteryLevel", batteryPct);
            data.put("isCharging", isCharging);
        }

        // Network
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (nc != null) {
                data.put("hasInternet", nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
                data.put("isWifi", nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
                data.put("isCellular", nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
            } else {
                data.put("hasInternet", false);
            }
        }

        return data;
    }
}
