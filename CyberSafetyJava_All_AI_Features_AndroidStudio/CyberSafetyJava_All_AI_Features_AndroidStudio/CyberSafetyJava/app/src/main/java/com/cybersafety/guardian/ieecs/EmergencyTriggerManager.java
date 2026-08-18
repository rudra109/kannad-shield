package com.cybersafety.guardian.ieecs;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.telephony.SmsManager;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.TrustedContact;
import java.util.List;

import androidx.core.content.ContextCompat;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Centralized entry point for all SOS trigger events (Button, Shake, Voice, Wear OS).
 * Implements strict debouncing and duplicate trigger prevention to ensure that
 * simultaneous multiple triggers logically bind to a single Emergency Evidence Session.
 */
public class EmergencyTriggerManager {

    private static final String TAG = "EmergencyTriggerManager";
    private static volatile EmergencyTriggerManager instance;

    // Defines the cooldown period (10 seconds) during which duplicate triggers are ignored.
    // This prevents Shake + Button + Voice firing 3 separate incidents simultaneously.
    private static final long DEBOUNCE_DELAY_MS = 10000;
    
    private long lastTriggerTime = 0;
    private final AtomicBoolean isSessionActive = new AtomicBoolean(false);
    
    // Store the active incident ID so secondary triggers can join it
    private String activeIncidentId = null;

    private EmergencyTriggerManager() {}

    public static EmergencyTriggerManager getInstance() {
        if (instance == null) {
            synchronized (EmergencyTriggerManager.class) {
                if (instance == null) {
                    instance = new EmergencyTriggerManager();
                }
            }
        }
        return instance;
    }

    /**
     * Handles an incoming SOS trigger safely, logging the source and preventing duplicates.
     *
     * @param context Application context.
     * @param source  The origin of the trigger (e.g., "shake_detection", "sos_button").
     * @param userId  The ID of the user.
     * @param deviceId The ID of the device.
     * @return The active Incident ID, or null if execution failed.
     */
    public synchronized String handleTrigger(Context context, String source, String userId, String deviceId, String incidentId) {
        long currentTime = SystemClock.elapsedRealtime();

        if (isSessionActive.get()) {
            Log.i(TAG, "Trigger ignored (Debounce/Active Session). Source: " + source + " joined existing Incident: " + activeIncidentId);
            // PATCH: Always fire the intent to ensure Foreground Service can upgrade its types if it transitioned to foreground
            try {
                Intent serviceIntent = new Intent(context.getApplicationContext(), EmergencyEvidenceService.class);
                serviceIntent.putExtra("USER_ID", userId);
                serviceIntent.putExtra("DEVICE_ID", deviceId);
                serviceIntent.putExtra("TRIGGER_SOURCE", source);
                serviceIntent.putExtra("INCIDENT_ID", incidentId != null ? incidentId : activeIncidentId);
                serviceIntent.putExtra("IS_UPGRADE_INTENT", true);
                ContextCompat.startForegroundService(context.getApplicationContext(), serviceIntent);
            } catch (Exception ignored) {}
            return activeIncidentId;
        }

        if (currentTime - lastTriggerTime < DEBOUNCE_DELAY_MS) {
            Log.w(TAG, "Trigger debounced within cooldown window. Source: " + source);
            return activeIncidentId;
        }

        Log.i(TAG, "Valid new SOS trigger received from: " + source);
        lastTriggerTime = currentTime;
        isSessionActive.set(true);

        // --- NATIVE SMS DISPATCH ---
        try {
            List<TrustedContact> contacts = IncidentRepository.get(context).listContacts();
            if (!contacts.isEmpty()) {
                SmsManager smsManager = SmsManager.getDefault();
                String message = "🚨 SOS ALERT 🚨 I need help! My location and audio/video are being recorded by Kanad S.H.I.E.L.D.";
                for (TrustedContact contact : contacts) {
                    if (contact.phone != null && !contact.phone.trim().isEmpty()) {
                        smsManager.sendTextMessage(contact.phone, null, message, null, null);
                        Log.i(TAG, "Sent native SOS SMS to: " + contact.name);
                    }
                }
            } else {
                Log.w(TAG, "No Trusted Contacts found locally to send native SMS.");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to send native SMS. Ensure SEND_SMS permission is granted.", e);
        }
        // ---------------------------

        try {
            // Launch the highly secure Foreground Service orchestration pipeline (Modules 1-4)
            Intent serviceIntent = new Intent(context.getApplicationContext(), EmergencyEvidenceService.class);
            serviceIntent.putExtra("USER_ID", userId);
            serviceIntent.putExtra("DEVICE_ID", deviceId);
            serviceIntent.putExtra("TRIGGER_SOURCE", source);
            if (incidentId != null) {
                serviceIntent.putExtra("INCIDENT_ID", incidentId);
            }
            
            ContextCompat.startForegroundService(context.getApplicationContext(), serviceIntent);
            
            // Note: Incident ID is formally created inside IncidentLifecycleManager when the service starts.
            // For cross-module compatibility (if old UI needs the ID), we would ideally generate it here or sync it.
            // Since the old SosActivity creates its own ID, we can optionally pass it in, but we strictly follow the new arch.
            
            return "NEW_SESSION_STARTED";
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch EmergencyEvidenceService. Other triggers will remain valid.", e);
            // Failure tolerance: Allow future triggers to re-attempt
            isSessionActive.set(false);
            return null;
        }
    }

    /**
     * Exits the current active session state, usually called when the emergency is confirmed safe.
     */
    public synchronized void resetSessionState() {
        isSessionActive.set(false);
        activeIncidentId = null;
        Log.i(TAG, "Emergency Session state reset. System ready for new triggers.");
    }
}
