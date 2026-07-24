package com.cybersafety.guardian.ieecs.triggers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.cybersafety.guardian.ieecs.EmergencyTriggerManager;

/**
 * Acts as the IPC bridge between the Cyber Shield Gujarat app and external triggers 
 * such as Wear OS companion apps, Google Assistant Voice commands, or IoT smart rings.
 */
public class ExternalTriggerReceiver extends BroadcastReceiver {

    private static final String TAG = "ExternalTriggerReceiver";

    // Expected Intent Actions for IPC integration
    public static final String ACTION_WEAR_OS_TRIGGER = "com.cybersafety.guardian.ACTION_WEAR_OS_TRIGGER";
    public static final String ACTION_VOICE_TRIGGER = "com.cybersafety.guardian.ACTION_VOICE_TRIGGER";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;

        String action = intent.getAction();
        Log.i(TAG, "External trigger intent received: " + action);

        String source = "UNKNOWN_EXTERNAL";
        if (ACTION_WEAR_OS_TRIGGER.equals(action)) {
            source = "WEAR_OS_WATCH";
        } else if (ACTION_VOICE_TRIGGER.equals(action)) {
            source = "VOICE_ASSISTANT";
        }

        // Delegate to the IEECS Trigger Manager to handle debouncing and duplicate prevention.
        // If the user hit the SOS button on their phone and on their watch simultaneously,
        // the TriggerManager guarantees only a single Emergency Session is orchestrated.
        EmergencyTriggerManager.getInstance().handleTrigger(
                context.getApplicationContext(),
                source,
                "USER_PREF", // In production, retrieve from SharedPreferences
                "DEVICE_ID"
        );
    }
}
