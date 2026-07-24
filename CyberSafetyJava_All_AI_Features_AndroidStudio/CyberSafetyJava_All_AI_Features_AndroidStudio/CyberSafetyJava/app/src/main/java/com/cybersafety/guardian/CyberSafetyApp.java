package com.cybersafety.guardian;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.system.OfflineSyncJobService;

public class CyberSafetyApp extends Application {
    public static final String CHANNEL_EMERGENCY = "emergency_active";
    public static final String CHANNEL_STATUS = "incident_status";
    public static final String CHANNEL_SYNC = "offline_sync";

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.cybersafety.guardian.core.LocaleManager.wrap(base));
    }

    @Override public void onCreate() {
        super.onCreate();
        android.util.Log.d("CyberSafetyApp", "Application.onCreate() started");
        createChannels();
        new Thread(() -> {
            android.util.Log.d("CyberSafetyApp", "Background initialization started");
            try {
                IncidentRepository.get(this).seedDemoData();
                OfflineSyncJobService.schedule(this);
                android.util.Log.d("CyberSafetyApp", "Background initialization finished");
            } catch (Exception e) {
                android.util.Log.e("CyberSafetyApp", "Error in background initialization", e);
            }
        }).start();
        android.util.Log.d("CyberSafetyApp", "Application.onCreate() finished");
    }

    private void createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel emergency = new NotificationChannel(CHANNEL_EMERGENCY, "Active emergency", NotificationManager.IMPORTANCE_HIGH);
        emergency.setDescription("Live location and active SOS status");
        emergency.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        NotificationChannel status = new NotificationChannel(CHANNEL_STATUS, "Incident updates", NotificationManager.IMPORTANCE_HIGH);
        status.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        NotificationChannel sync = new NotificationChannel(CHANNEL_SYNC, "Offline synchronization", NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(emergency);
        nm.createNotificationChannel(status);
        nm.createNotificationChannel(sync);
    }
}
