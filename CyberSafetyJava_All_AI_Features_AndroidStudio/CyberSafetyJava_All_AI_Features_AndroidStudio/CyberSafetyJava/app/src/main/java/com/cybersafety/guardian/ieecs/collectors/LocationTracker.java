package com.cybersafety.guardian.ieecs.collectors;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Looper;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceCollector;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Collects continuous high-accuracy GPS updates during an incident.
 * Ensures emergency tracking history is secured alongside media evidence.
 */
public class LocationTracker implements IEvidenceCollector {

    private final Context context;
    private final FusedLocationProviderClient fusedLocationClient;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private String currentIncidentId;
    
    private final JSONArray locationBuffer = new JSONArray();

    private final LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(LocationResult locationResult) {
            if (locationResult == null || !isRunning.get()) return;
            for (Location location : locationResult.getLocations()) {
                appendLocation(location);
            }
        }
    };

    public LocationTracker(Context context) {
        this.context = context.getApplicationContext();
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(this.context);
    }

    @SuppressLint("MissingPermission") // Foreground service implies permission is checked at entry point
    @Override
    public void startCollecting(String incidentId) {
        if (!isRunning.compareAndSet(false, true)) return;
        this.currentIncidentId = incidentId;

        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000)
                .setMinUpdateIntervalMillis(1000)
                .build();

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    @Override
    public void stopCollecting(EvidenceCallback callback) {
        if (!isRunning.compareAndSet(true, false)) return;
        
        fusedLocationClient.removeLocationUpdates(locationCallback);

        new Thread(() -> {
            try {
                File outputFile = new File(context.getCacheDir(), "gps_" + currentIncidentId + ".json");
                try (FileWriter writer = new FileWriter(outputFile)) {
                    JSONObject wrapper = new JSONObject();
                    wrapper.put("incidentId", currentIncidentId);
                    wrapper.put("locations", locationBuffer);
                    writer.write(wrapper.toString(4));
                }
                callback.onEvidenceReady(outputFile, EvidenceType.LOCATION_HISTORY);
            } catch (Exception e) {
                callback.onError(e);
            }
        }).start();
    }

    @Override
    public EvidenceType getEvidenceType() {
        return EvidenceType.LOCATION_HISTORY;
    }

    @Override
    public boolean isRunning() {
        return isRunning.get();
    }

    private void appendLocation(Location location) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("timestamp", location.getTime());
            obj.put("latitude", location.getLatitude());
            obj.put("longitude", location.getLongitude());
            obj.put("accuracy", location.getAccuracy());
            if (location.hasSpeed()) obj.put("speed", location.getSpeed());
            if (location.hasBearing()) obj.put("bearing", location.getBearing());
            
            synchronized (locationBuffer) {
                locationBuffer.put(obj);
            }
        } catch (Exception ignored) {
        }
    }
}
