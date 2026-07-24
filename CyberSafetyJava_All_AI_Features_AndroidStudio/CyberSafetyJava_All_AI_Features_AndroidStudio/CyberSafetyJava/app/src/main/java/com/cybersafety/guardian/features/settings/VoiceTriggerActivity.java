package com.cybersafety.guardian.features.settings;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import java.util.ArrayList;

public class VoiceTriggerActivity extends BaseActivity {

    private Switch  enableSwitch;
    private TextView statusLabel;
    private Button  rearmBtn;
    private EditText phraseInput;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout screen = Ui.screen(this,
                getString(R.string.voice_title),
                getString(R.string.voice_subtitle));
        LinearLayout c = Ui.contentOf(screen);

        // ── How it works ─────────────────────────────────────────────────────
        LinearLayout how = Ui.card(this);
        how.addView(Ui.text(this, getString(R.string.voice_how_title), 16, Ui.PRIMARY, true));
        how.addView(Ui.space(this, 6));
        how.addView(step("1", getString(R.string.voice_step1)));
        how.addView(step("2", getString(R.string.voice_step2)));
        how.addView(step("3", getString(R.string.voice_step3)));
        how.addView(step("4", getString(R.string.voice_step4)));
        how.addView(step("5", getString(R.string.voice_step5)));
        c.addView(how);

        // ── Live status ───────────────────────────────────────────────────────
        LinearLayout statusCard = Ui.card(this);
        statusLabel = Ui.text(this, statusText(), 15, statusColor(), true);
        statusLabel.setGravity(Gravity.CENTER);
        statusLabel.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));
        statusCard.addView(statusLabel);
        statusCard.addView(Ui.caption(this, getString(R.string.voice_after_note)));
        c.addView(statusCard);

        // ── Keyword phrase ────────────────────────────────────────────────────
        LinearLayout phraseCard = Ui.card(this);
        phraseCard.addView(Ui.text(this, getString(R.string.voice_keyword_label), 14, Ui.MUTED, false));
        phraseCard.addView(Ui.space(this, 4));
        phraseInput = Ui.input(this, getString(R.string.voice_keyword_hint));
        phraseInput.setText(AppPrefs.voicePhrase(this));
        phraseInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int c2, int a) {}
            @Override public void onTextChanged(CharSequence s, int i, int b, int c2) {}
            @Override public void afterTextChanged(Editable s) {
                AppPrefs.setVoicePhrase(VoiceTriggerActivity.this, s.toString().trim());
            }
        });
        phraseCard.addView(phraseInput);
        phraseCard.addView(Ui.caption(this, getString(R.string.voice_keyword_tip)));
        c.addView(phraseCard);

        // ── Settings ──────────────────────────────────────────────────────────
        LinearLayout settingsCard = Ui.card(this);
        settingsCard.addView(Ui.text(this, getString(R.string.voice_settings_label), 14, Ui.MUTED, false));
        settingsCard.addView(Ui.space(this, 4));

        Switch silentSwitch = makeSwitch(getString(R.string.voice_silent_toggle), AppPrefs.silentVoice(this));
        silentSwitch.setOnCheckedChangeListener((b, on) -> AppPrefs.setSilentVoice(this, on));
        settingsCard.addView(silentSwitch);

        Switch smsOnlySwitch = makeSwitch(getString(R.string.voice_sms_only_toggle), AppPrefs.voiceSmsOnly(this));
        smsOnlySwitch.setOnCheckedChangeListener((b, on) -> AppPrefs.setVoiceSmsOnly(this, on));
        settingsCard.addView(smsOnlySwitch);
        settingsCard.addView(Ui.caption(this, getString(R.string.voice_sms_only_desc)));

        settingsCard.addView(Ui.space(this, 6));
        enableSwitch = makeSwitch(getString(R.string.voice_enable_toggle), AppPrefs.voiceEnabled(this));
        enableSwitch.setOnCheckedChangeListener((b, on) -> {
            if (on) armVoiceSOS(); else disarmVoiceSOS();
        });
        settingsCard.addView(enableSwitch);
        c.addView(settingsCard);

        // ── Re-arm button ─────────────────────────────────────────────────────
        rearmBtn = Ui.button(this, getString(R.string.voice_rearm), Ui.SUCCESS);
        rearmBtn.setOnClickListener(v -> armVoiceSOS());
        rearmBtn.setVisibility(AppPrefs.voiceEnabled(this)
                ? android.view.View.GONE : android.view.View.VISIBLE);
        c.addView(rearmBtn);

        // ── Test button ───────────────────────────────────────────────────────
        Button testBtn = Ui.outlineButton(this, getString(R.string.voice_test), Ui.PRIMARY);
        testBtn.setOnClickListener(v -> runTest());
        c.addView(testBtn);

        // ── Grant permission ──────────────────────────────────────────────────
        Button grantBtn = Ui.outlineButton(this, getString(R.string.voice_grant_mic), Ui.MUTED);
        grantBtn.setOnClickListener(v ->
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 611));
        c.addView(grantBtn);

        c.addView(Ui.space(this, 8));
        c.addView(Ui.caption(this, getString(R.string.voice_sms_note)));

        setContentView(screen);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Arm / Disarm
    // ─────────────────────────────────────────────────────────────────────────

    private void armVoiceSOS() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Ui.toast(this, getString(R.string.voice_mic_required));
            syncSwitchState();
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 611);
            return;
        }
        String phrase = phraseInput != null
                ? phraseInput.getText().toString().trim()
                : AppPrefs.voicePhrase(this);
        if (phrase.length() < 2) {
            Ui.toast(this, getString(R.string.voice_phrase_short));
            syncSwitchState();
            return;
        }
        AppPrefs.setVoicePhrase(this, phrase);
        AppPrefs.setVoiceEnabled(this, true);
        try {
            startForegroundService(new Intent(this, VoiceTriggerService.class));
            Ui.toast(this, String.format(getString(R.string.voice_armed_toast), phrase));
        } catch (Exception e) {
            AppPrefs.setVoiceEnabled(this, false);
            Ui.toast(this, "Could not start voice service: " + e.getMessage());
        }
        refreshStatus();
    }

    private void disarmVoiceSOS() {
        AppPrefs.setVoiceEnabled(this, false);
        try { stopService(new Intent(this, VoiceTriggerService.class)); } catch (Exception ignored) {}
        Ui.toast(this, getString(R.string.voice_disarmed_toast));
        refreshStatus();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Test — pause background service → listen once → show result → resume
    // ─────────────────────────────────────────────────────────────────────────

    private void runTest() {
        String phrase = phraseInput != null
                ? phraseInput.getText().toString().trim()
                : AppPrefs.voicePhrase(this);
        if (phrase.length() < 2) {
            Ui.toast(this, getString(R.string.voice_phrase_short)); return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Ui.toast(this, getString(R.string.voice_mic_required));
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 611);
            return;
        }

        // PAUSE background service so its recognizer frees the mic (fixes Error 8)
        boolean wasArmed = AppPrefs.voiceEnabled(this);
        if (wasArmed) {
            Intent pause = new Intent(this, VoiceTriggerService.class);
            pause.setAction(VoiceTriggerService.ACTION_TEST_PAUSE);
            startForegroundService(pause);
        }

        final SpeechRecognizer[] testRec = {null};
        final boolean[] matched = {false};
        final Handler ui = new Handler(Looper.getMainLooper());

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.voice_test_listening));
        builder.setMessage(String.format(getString(R.string.voice_test_say), phrase));
        builder.setNegativeButton(getString(R.string.cancel), (d, w) -> {
            stopTestRecognizer(testRec[0]);
            resumeServiceIfNeeded(wasArmed);
        });
        android.app.AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            stopTestRecognizer(testRec[0]);
            resumeServiceIfNeeded(wasArmed);
        });
        dialog.show();

        // Wait 400ms for service to release mic, then start test recognizer
        ui.postDelayed(() -> {
            if (!dialog.isShowing()) return;
            try {
                testRec[0] = SpeechRecognizer.createSpeechRecognizer(this);
                Intent testIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                testIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                testIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

                testRec[0].setRecognitionListener(new RecognitionListener() {
                    @Override public void onReadyForSpeech(Bundle p) {
                        ui.post(() -> { if (dialog.isShowing())
                            dialog.setMessage(String.format(getString(R.string.voice_test_ready), phrase)); });
                    }
                    @Override public void onBeginningOfSpeech() {}
                    @Override public void onRmsChanged(float v) {}
                    @Override public void onBufferReceived(byte[] b) {}
                    @Override public void onEndOfSpeech() {}
                    @Override public void onEvent(int t, Bundle p) {}

                    @Override
                    public void onPartialResults(Bundle partial) {
                        if (matched[0]) return;
                        ArrayList<String> m = partial.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION);
                        if (VoiceTriggerService.matchesPhrase(m, phrase)) {
                            matched[0] = true;
                            ui.post(() -> {
                                dialog.setMessage(String.format(
                                        getString(R.string.voice_test_matched), phrase));
                                ui.postDelayed(dialog::dismiss, 2000);
                            });
                        }
                    }

                    @Override
                    public void onResults(Bundle results) {
                        if (matched[0]) return;
                        ArrayList<String> m = results.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION);
                        String heard = (m != null && !m.isEmpty()) ? m.get(0) : "(nothing heard)";
                        ui.post(() -> {
                            if (!dialog.isShowing()) return;
                            if (VoiceTriggerService.matchesPhrase(m, phrase)) {
                                matched[0] = true;
                                dialog.setMessage(String.format(
                                        getString(R.string.voice_test_matched), phrase));
                                ui.postDelayed(dialog::dismiss, 2000);
                            } else {
                                dialog.setMessage(String.format(
                                        getString(R.string.voice_test_not_matched), heard, phrase));
                            }
                        });
                    }

                    @Override
                    public void onError(int error) {
                        ui.post(() -> {
                            if (!dialog.isShowing()) return;
                            String msg = error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                                    ? getString(R.string.voice_test_busy)
                                    : String.format(getString(R.string.voice_test_error), error);
                            dialog.setMessage(msg);
                        });
                    }
                });
                testRec[0].startListening(testIntent);
            } catch (Exception e) {
                ui.post(() -> {
                    Ui.toast(this, "Could not initialize test recognizer: " + e.getMessage());
                    dialog.dismiss();
                });
            }
        }, 400);
    }

    private void resumeServiceIfNeeded(boolean wasArmed) {
        if (wasArmed && AppPrefs.voiceEnabled(this)) {
            Intent resume = new Intent(this, VoiceTriggerService.class);
            resume.setAction(VoiceTriggerService.ACTION_TEST_RESUME);
            try { startForegroundService(resume); } catch (Exception ignored) {}
        }
    }

    private void stopTestRecognizer(SpeechRecognizer rec) {
        if (rec != null) {
            try { rec.stopListening(); } catch (Exception ignored) {}
            try { rec.cancel();       } catch (Exception ignored) {}
            try { rec.destroy();      } catch (Exception ignored) {}
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Status helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void refreshStatus() {
        if (statusLabel != null) {
            statusLabel.setText(statusText());
            statusLabel.setTextColor(statusColor());
        }
        syncSwitchState();
        if (rearmBtn != null) {
            rearmBtn.setVisibility(AppPrefs.voiceEnabled(this)
                    ? android.view.View.GONE : android.view.View.VISIBLE);
        }
    }

    private void syncSwitchState() {
        if (enableSwitch != null) {
            enableSwitch.setOnCheckedChangeListener(null);
            enableSwitch.setChecked(AppPrefs.voiceEnabled(this));
            enableSwitch.setOnCheckedChangeListener((b, on) -> {
                if (on) armVoiceSOS(); else disarmVoiceSOS();
            });
        }
    }

    private String statusText() {
        boolean armed  = AppPrefs.voiceEnabled(this);
        boolean hasMic = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        String phrase  = AppPrefs.voicePhrase(this);
        if (armed && hasMic && !phrase.isEmpty())
            return String.format(getString(R.string.voice_status_armed), phrase);
        if (armed && !hasMic) return getString(R.string.voice_status_no_mic);
        return getString(R.string.voice_status_disarmed);
    }

    private int statusColor() {
        boolean armed  = AppPrefs.voiceEnabled(this);
        boolean hasMic = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        if (armed && hasMic)  return Ui.SUCCESS;
        if (armed)            return Ui.WARNING;
        return Ui.MUTED;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Lifecycle
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == 611) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                Ui.toast(this, getString(R.string.voice_mic_granted));
            } else {
                Ui.toast(this, getString(R.string.voice_mic_denied));
            }
            refreshStatus();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // UI helpers
    // ─────────────────────────────────────────────────────────────────────────

    private LinearLayout step(String num, String text) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        TextView n = Ui.text(this, num + ".", 13, Ui.PRIMARY, true);
        n.setMinWidth(Ui.dp(this, 20));
        row.addView(n, new LinearLayout.LayoutParams(-2, -2));
        TextView t = Ui.text(this, text, 13, Ui.TEXT, false);
        t.setPadding(Ui.dp(this, 6), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private Switch makeSwitch(String label, boolean checked) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(Ui.TEXT);
        s.setTextSize(14);
        s.setPadding(4, Ui.dp(this, 10), 4, Ui.dp(this, 10));
        s.setChecked(checked);
        return s;
    }
}
