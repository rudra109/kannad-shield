package com.cybersafety.guardian.features.settings;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.telephony.SmsManager;
import com.cybersafety.guardian.CyberSafetyApp;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.TrustedContact;
import com.cybersafety.guardian.features.sos.SosActivity;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * VoiceTriggerService — One-shot keyword detector.
 *
 * DESIGN:
 *  - Listens in rolling 5-second windows using Android SpeechRecognizer.
 *  - When keyword detected → STOP everything → send SMS → optionally open SOS.
 *  - triggered flag is atomic: fires exactly ONCE then service dies.
 *  - Uses START_NOT_STICKY so Android does NOT auto-restart after stopSelf().
 *  - Test mode: sends ACTION_TEST_STOP so VoiceTriggerActivity can pause the
 *    service during a local test and restart it after.
 */
public class VoiceTriggerService extends Service {

    public static final String ACTION_TEST_PAUSE  = "com.cybersafety.guardian.VOICE_TEST_PAUSE";
    public static final String ACTION_TEST_RESUME = "com.cybersafety.guardian.VOICE_TEST_RESUME";

    private static final int NOTIFICATION_ID = 4203;

    private SpeechRecognizer recognizer;
    private Intent recognizerIntent;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private volatile boolean triggered  = false;   // fired SOS — block everything
    private volatile boolean paused     = false;    // paused for test dialog
    private volatile boolean destroying = false;    // service shutting down

    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void onCreate() {
        super.onCreate();
        buildRecognizerIntent();
    }

    private void buildRecognizerIntent() {
        recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        // Give user enough time to say the phrase
        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L);
        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L);
        recognizerIntent.putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 500L);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Handle pause/resume from test dialog
        if (intent != null) {
            String action = intent.getAction();
            if (ACTION_TEST_PAUSE.equals(action)) {
                pauseListening();
                return START_NOT_STICKY;
            }
            if (ACTION_TEST_RESUME.equals(action)) {
                resumeListening();
                return START_NOT_STICKY;
            }
        }

        // Fresh arm — reset all flags
        triggered  = false;
        paused     = false;
        destroying = false;

        if (android.os.Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, buildNotification(),
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(NOTIFICATION_ID, buildNotification());
        }

        startListeningWindow();
        // NOT sticky — after stopSelf() Android won't restart it automatically
        return START_NOT_STICKY;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Recognition window management
    // ─────────────────────────────────────────────────────────────────────────

    private void startListeningWindow() {
        handler.post(() -> {
            if (triggered || destroying || paused) return;
            if (!AppPrefs.voiceEnabled(VoiceTriggerService.this)) {
                shutdownService();
                return;
            }
            try {
                destroyRecognizer();
                recognizer = SpeechRecognizer.createSpeechRecognizer(VoiceTriggerService.this);
                if (recognizer == null) {
                    scheduleRetry(2000);
                    return;
                }
                recognizer.setRecognitionListener(new KeywordListener());
                recognizer.startListening(recognizerIntent);
            } catch (Exception e) {
                android.util.Log.e("VoiceTrigger", "startListeningWindow failed", e);
                scheduleRetry(2000);
            }
        });
    }

    private void scheduleRetry(long delayMs) {
        handler.postDelayed(() -> {
            if (!triggered && !destroying && !paused) startListeningWindow();
        }, delayMs);
    }

    private void pauseListening() {
        paused = true;
        handler.removeCallbacksAndMessages(null);
        destroyRecognizer();
        android.util.Log.d("VoiceTrigger", "Paused for test");
    }

    private void resumeListening() {
        if (triggered || destroying) return;
        paused = false;
        android.util.Log.d("VoiceTrigger", "Resumed after test");
        startListeningWindow();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // RecognitionListener
    // ─────────────────────────────────────────────────────────────────────────

    private class KeywordListener implements RecognitionListener {
        @Override public void onReadyForSpeech(Bundle p) {}
        @Override public void onBeginningOfSpeech() {}
        @Override public void onRmsChanged(float v) {}
        @Override public void onBufferReceived(byte[] b) {}
        @Override public void onEndOfSpeech() {}
        @Override public void onEvent(int t, Bundle p) {}

        @Override
        public void onPartialResults(Bundle partial) {
            if (triggered || paused || destroying) return;
            ArrayList<String> m = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (matchesPhrase(m, AppPrefs.voicePhrase(VoiceTriggerService.this))) {
                fireSOS();
            }
        }

        @Override
        public void onResults(Bundle results) {
            if (triggered || paused || destroying) return;
            ArrayList<String> m = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (matchesPhrase(m, AppPrefs.voicePhrase(VoiceTriggerService.this))) {
                fireSOS();
            } else {
                // Keyword not in this window — open next window immediately
                startListeningWindow();
            }
        }

        @Override
        public void onError(int error) {
            if (triggered || destroying) return;
            if (paused) return;
            // Error 8 = recognizer busy (another recognizer in use — wait longer)
            int delay = (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) ? 2000 : 800;
            scheduleRetry(delay);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Phrase matching
    // ─────────────────────────────────────────────────────────────────────────

    public static boolean matchesPhrase(ArrayList<String> matches, String targetPhrase) {
        if (matches == null || targetPhrase == null) return false;
        String target = targetPhrase.toLowerCase(Locale.ROOT).trim();
        if (target.isEmpty()) return false;
        for (String m : matches) {
            if (m != null && m.toLowerCase(Locale.ROOT).contains(target)) return true;
        }
        return false;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Fire SOS — ONCE, then shut down
    // ─────────────────────────────────────────────────────────────────────────

    private void fireSOS() {
        if (triggered) return;   // guard against double-fire from partial + final
        triggered = true;

        android.util.Log.i("VoiceTrigger", "Keyword detected — firing SOS");

        // 1. Immediately stop recognizer
        handler.post(this::destroyRecognizer);

        // 2. DO NOT disarm — user wants it to keep working next time without re-enabling
        // AppPrefs.setVoiceEnabled(this, false);

        // 3. Send SMS to ALL trusted contacts (works offline)
        sendEmergencySMS();

        // 4. MODULE 5 IEECS INTEGRATION: Launch background evidence collection instantly
        com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().handleTrigger(this, "voice_keyword", "USER_PREF", "DEVICE_ID", null);

        // 5. Open SOS screen — only if user wants screen (not silent-trigger-only)
        if (!AppPrefs.voiceSmsOnly(this)) {
            Intent sos = new Intent(this, SosActivity.class);
            sos.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            sos.putExtra("silent", AppPrefs.silentVoice(this));
            sos.putExtra("source", "voice_keyword");
            startActivity(sos);
        }

        // 5. Restart listening after a 10-second cooldown so it doesn't spam
        handler.postDelayed(() -> {
            triggered = false;
            startListeningWindow();
        }, 10000);
    }

    private void sendEmergencySMS() {
        try {
            List<TrustedContact> contacts = IncidentRepository.get(this).listContacts();
            if (contacts.isEmpty()) {
                android.util.Log.w("VoiceTrigger", "No trusted contacts — SMS skipped");
                return;
            }
            String location  = AppPrefs.lastLocation(this);
            if (location == null || location.trim().isEmpty()) location = "Location unavailable";
            String timestamp  = new SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.getDefault())
                    .format(new Date());
            String phrase     = AppPrefs.voicePhrase(this);
            String body       = "🆘 CyberShield EMERGENCY ALERT\n"
                    + "Keyword: \"" + phrase + "\" detected\n"
                    + "Time: " + timestamp + "\n"
                    + "Location: " + location + "\n"
                    + "Please check on me immediately!";

            SmsManager sms = SmsManager.getDefault();
            for (TrustedContact c : contacts) {
                if (c.phone == null || c.phone.trim().isEmpty()) continue;
                try {
                    ArrayList<String> parts = sms.divideMessage(body);
                    sms.sendMultipartTextMessage(c.phone.trim(), null, parts, null, null);
                    android.util.Log.i("VoiceTrigger", "SMS → " + c.name);
                } catch (Exception e) {
                    android.util.Log.e("VoiceTrigger", "SMS failed for " + c.phone, e);
                }
            }
        } catch (Exception e) {
            android.util.Log.e("VoiceTrigger", "sendEmergencySMS error", e);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Shutdown helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void shutdownService() {
        destroying = true;
        handler.removeCallbacksAndMessages(null);
        destroyRecognizer();
        stopForeground(true);
        stopSelf();
    }

    private void destroyRecognizer() {
        if (recognizer != null) {
            try { recognizer.stopListening();  } catch (Exception ignored) {}
            try { recognizer.cancel();         } catch (Exception ignored) {}
            try { recognizer.destroy();        } catch (Exception ignored) {}
            recognizer = null;
        }
    }

    @Override
    public void onDestroy() {
        destroying = true;
        handler.removeCallbacksAndMessages(null);
        destroyRecognizer();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    // ─────────────────────────────────────────────────────────────────────────
    // Notification
    // ─────────────────────────────────────────────────────────────────────────

    private Notification buildNotification() {
        Intent open = new Intent(this, VoiceTriggerActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 3, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        String phrase = AppPrefs.voicePhrase(this);
        return new Notification.Builder(this, CyberSafetyApp.CHANNEL_STATUS)
                .setSmallIcon(com.cybersafety.guardian.R.drawable.ic_shield)
                .setContentTitle("🎙 Voice SOS Armed")
                .setContentText("Say \"" + phrase + "\" to trigger SOS + SMS")
                .setOngoing(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(pi)
                .build();
    }
}
