package com.cybersafety.guardian.ieecs;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.lifecycle.LifecycleService;

import com.cybersafety.guardian.ieecs.collectors.CameraCaptureManager;
import com.cybersafety.guardian.ieecs.collectors.DeviceMetadataCollector;
import com.cybersafety.guardian.ieecs.collectors.LocationTracker;
import com.cybersafety.guardian.ieecs.collectors.MotionDataCollector;

import com.cybersafety.guardian.ieecs.network.SecureUploadManager;
import com.cybersafety.guardian.ieecs.security.EvidenceHasher;
import com.cybersafety.guardian.ieecs.security.SecureVaultStorage;

/**
 * The Android Foreground Service scaffolding for the IEECS.
 * Extends LifecycleService to natively support CameraX lifecycle binding.
 */
public class EmergencyEvidenceService extends LifecycleService {

    private static final String CHANNEL_ID = "emergency_evidence_channel";
    private static final int NOTIFICATION_ID = 911;

    private EmergencySessionManager sessionManager;
    private IncidentLifecycleManager lifecycleManager;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        
        lifecycleManager = new IncidentLifecycleManager();
        sessionManager = new EmergencySessionManager(lifecycleManager);
        
        // Inject Module 3 Security Dependencies
        sessionManager.setSecurityDependencies(new SecureVaultStorage(this), new EvidenceHasher());
        
        // Inject Module 4 Upload Manager
        sessionManager.setUploadManager(new SecureUploadManager(this));
        
        // Register Module 2 Collectors
        sessionManager.registerCollector(new CameraCaptureManager(this, this));
        sessionManager.registerCollector(new LocationTracker(this));
        sessionManager.registerCollector(new MotionDataCollector(this));
        sessionManager.registerCollector(new DeviceMetadataCollector(this));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // MUST call super so LifecycleService can propagate ON_START to CameraX
        super.onStartCommand(intent, flags, startId);

        // TEMPORARY 30-SECOND LIMIT FOR TESTING
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            android.util.Log.i("EmergencyEvidenceService", "30-second test limit reached. Stopping service.");
            stopSelf();
        }, 30000);

        startSafeForeground();

        boolean isUpgrade = intent != null && intent.getBooleanExtra("IS_UPGRADE_INTENT", false);
        if (!isUpgrade) {
            // Extract identifiers from the triggering Intent
            String userId = intent != null ? intent.getStringExtra("USER_ID") : "UNKNOWN_USER";
            String deviceId = intent != null ? intent.getStringExtra("DEVICE_ID") : "UNKNOWN_DEVICE";
            String incidentId = intent != null ? intent.getStringExtra("INCIDENT_ID") : null;

            // Begin the emergency orchestration
            sessionManager.startSession(userId, deviceId, incidentId);
        }

        // If the service is killed by the OS under extreme memory pressure, 
        // START_REDELIVER_INTENT ensures it restarts and attempts to resume the session.
        return START_REDELIVER_INTENT;
    }

    private void startSafeForeground() {
        if (Build.VERSION.SDK_INT >= 34) {
            int types = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
            if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                types |= android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            }
            if (checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                types |= android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
            }
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                types |= android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            }
            
            try {
                // Attempt to start with all allowed types.
                // May fail if app is currently in background (foreground-only eligibility restriction).
                startForeground(NOTIFICATION_ID, buildNotification(), types);
            } catch (SecurityException e) {
                // Fallback for background launches (e.g., Shake/Voice triggers while screen is off).
                // Location and Special Use are often permitted from the background depending on permissions.
                int safeTypes = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
                if (checkSelfPermission(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    safeTypes |= android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
                }
                try {
                    startForeground(NOTIFICATION_ID, buildNotification(), safeTypes);
                } catch (SecurityException ex) {
                    // Absolute fallback to guarantee the service survives the crash
                    startForeground(NOTIFICATION_ID, buildNotification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                }
            }
        } else {
            startForeground(NOTIFICATION_ID, buildNotification());
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sessionManager != null) {
            sessionManager.stopSession();
            sessionManager.destroy();
        }
        com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().resetSessionState();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        // This is a started service, not a bound service.
        return null;
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Emergency Mode Active")
                .setContentText("Collecting encrypted digital evidence...")
                .setSmallIcon(android.R.drawable.ic_secure) // Fallback icon, replace with specific app icon
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Emergency Evidence Collection",
                    NotificationManager.IMPORTANCE_HIGH
            );
            serviceChannel.setDescription("Actively recording and transmitting emergency evidence.");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }
}
