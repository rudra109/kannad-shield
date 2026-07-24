package com.cybersafety.guardian.features.scan;

import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.NetworkUtils;
import com.cybersafety.guardian.core.SafetyAiConfig;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.features.sos.SosActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class HarassmentScannerActivity extends BaseActivity {
    private static final int PICK_IMAGES = 932;
    private static final int MAX_IMAGES = 6;
    private static final long MAX_IMAGE_BYTES = 10L * 1024L * 1024L;

    private final ArrayList<SelectedImageFile> images = new ArrayList<>();
    private EditText context;
    private CheckBox immediateDanger;
    private LinearLayout selection;
    private LinearLayout result;
    private Button chooseButton;
    private Button analyzeButton;
    private ProgressBar progress;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        render();
    }

    private void render() {
        LinearLayout screen = Ui.screen(this, getString(R.string.harass_title), getString(R.string.harass_sub));
        LinearLayout content = Ui.contentOf(screen);

        LinearLayout notice = Ui.card(this);
        notice.addView(Ui.text(this, getString(R.string.harass_notice_title), 16, Ui.DANGER, true));
        notice.addView(Ui.caption(this, getString(R.string.harass_caption)));
        content.addView(notice);

        immediateDanger = new CheckBox(this);
        immediateDanger.setText(getString(R.string.harass_immediate_danger));
        immediateDanger.setTextColor(Ui.DANGER);
        immediateDanger.setTextSize(15);
        immediateDanger.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                Ui.info(this, getString(R.string.harass_danger_title), getString(R.string.harass_danger_message));
            }
        });
        content.addView(immediateDanger);

        context = Ui.multiline(this, getString(R.string.harass_context_hint));
        context.setMinLines(3);
        content.addView(context);

        chooseButton = Ui.button(this, getString(R.string.harass_choose_images), Ui.PRIMARY);
        chooseButton.setOnClickListener(v -> chooseImages());
        content.addView(chooseButton);
        content.addView(Ui.caption(this, getString(R.string.harass_image_help)));

        selection = Ui.column(this);
        content.addView(selection);

        analyzeButton = Ui.button(this, getString(R.string.harass_analyze), Ui.SUCCESS);
        analyzeButton.setEnabled(false);
        analyzeButton.setAlpha(0.45f);
        analyzeButton.setOnClickListener(v -> analyze());
        content.addView(analyzeButton);

        LinearLayout progressCard = Ui.card(this);
        progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        pp.gravity = Gravity.CENTER;
        progressCard.addView(progress, pp);
        status = Ui.caption(this, getString(R.string.harass_ready));
        status.setGravity(Gravity.CENTER);
        progressCard.addView(status);
        content.addView(progressCard);

        result = Ui.column(this);
        content.addView(result);
        setContentView(screen);
    }

    private void chooseImages() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_IMAGES);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGES || resultCode != RESULT_OK || data == null) return;
        ArrayList<Uri> selected = collectUris(data);
        if (selected.isEmpty()) return;
        if (selected.size() > MAX_IMAGES) {
            Ui.info(this, getString(R.string.ai_too_many_images_title),
                    String.format(Locale.getDefault(), getString(R.string.ai_too_many_images), MAX_IMAGES));
            return;
        }

        ArrayList<SelectedImageFile> loaded = new ArrayList<>();
        try {
            for (Uri uri : selected) {
                try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                catch (Exception ignored) {}
                SelectedImageFile file = SelectedImageFile.read(this, uri);
                if (file.sizeBytes > MAX_IMAGE_BYTES) {
                    throw new IllegalArgumentException(getString(R.string.ai_image_too_large));
                }
                loaded.add(file);
            }
        } catch (Exception error) {
            Ui.info(this, getString(R.string.ai_image_error_title), error.getMessage());
            return;
        }

        images.clear();
        images.addAll(loaded);
        result.removeAllViews();
        showSelection();
        analyzeButton.setEnabled(true);
        analyzeButton.setAlpha(1f);
        status.setText(getString(R.string.harass_ready_to_analyze));
    }

    private ArrayList<Uri> collectUris(Intent data) {
        ArrayList<Uri> uris = new ArrayList<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri uri = clip.getItemAt(i).getUri();
                if (uri != null && !uris.contains(uri)) uris.add(uri);
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        return uris;
    }

    private void showSelection() {
        selection.removeAllViews();
        for (int index = 0; index < images.size(); index++) {
            SelectedImageFile image = images.get(index);
            LinearLayout card = Ui.card(this);
            card.addView(Ui.chip(this, String.format(Locale.getDefault(), getString(R.string.ai_screenshot_number), index + 1), Ui.DANGER));
            Bitmap bitmap = image.thumbnail(this, 520, 360);
            if (bitmap != null) {
                ImageView preview = new ImageView(this);
                preview.setImageBitmap(bitmap);
                preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, Ui.dp(this, 150));
                ip.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                card.addView(preview, ip);
            }
            card.addView(Ui.keyValue(this, getString(R.string.deepfake_filename), image.name));
            card.addView(Ui.keyValue(this, getString(R.string.deepfake_size), image.readableSize()));
            selection.addView(card);
        }
        Button clear = Ui.outlineButton(this, getString(R.string.ai_clear_images), Ui.MUTED);
        clear.setOnClickListener(v -> clearImages());
        selection.addView(clear);
    }

    private void clearImages() {
        images.clear();
        selection.removeAllViews();
        result.removeAllViews();
        analyzeButton.setEnabled(false);
        analyzeButton.setAlpha(0.45f);
        status.setText(getString(R.string.harass_ready));
    }

    private void analyze() {
        if (immediateDanger.isChecked()) {
            startActivity(new Intent(this, SosActivity.class)
                    .putExtra("silent", false)
                    .putExtra("source", "harassment_scan_manual"));
            return;
        }
        if (images.isEmpty()) return;
        if (!NetworkUtils.isOnline(this)) {
            Ui.info(this, getString(R.string.ai_offline_title), getString(R.string.ai_offline_message));
            return;
        }

        setBusy(true, getString(R.string.harass_analyzing));
        result.removeAllViews();
        SafetyAiConfig.resolve(this, config -> runOnUiThread(() -> {
            if (!config.enabled || config.baseUrl.isEmpty()) {
                setBusy(false, getString(R.string.ai_failed));
                Ui.info(this, getString(R.string.ai_unavailable_title), getString(R.string.ai_unavailable_message));
                return;
            }
            Map<String, String> fields = new HashMap<>();
            fields.put("context", context.getText().toString().trim());
            SafetyAiApiClient.postImages(this, config.harassmentUrl(), new ArrayList<>(images), fields,
                    new SafetyAiApiClient.Callback() {
                        @Override public void onSuccess(JSONObject response) {
                            setBusy(false, getString(R.string.ai_complete));
                            showResult(response, config.fromFirebase);
                        }

                        @Override public void onError(String message) {
                            setBusy(false, getString(R.string.ai_failed));
                            showError(message);
                        }
                    });
        }));
    }

    private void showResult(JSONObject response, boolean fromFirebase) {
        result.removeAllViews();
        int score = clamp(response.optInt("overall_risk_score", 50));
        int confidence = clamp(response.optInt("confidence", 50));
        String severity = response.optString("severity", score >= 80 ? "critical" : score >= 60 ? "high" : score >= 30 ? "moderate" : "low");
        boolean danger = response.optBoolean("immediate_danger", false);
        int color = riskColor(severity, score);

        LinearLayout card = Ui.card(this);
        TextView scoreView = Ui.text(this, String.valueOf(score), 50, color, true);
        scoreView.setGravity(Gravity.CENTER);
        card.addView(scoreView);
        TextView label = Ui.text(this, severity.toUpperCase(Locale.ROOT), 18, color, true);
        label.setGravity(Gravity.CENTER);
        card.addView(label);
        card.addView(Ui.keyValue(this, getString(R.string.ai_confidence), confidence + "%"));
        card.addView(Ui.keyValue(this, getString(R.string.harass_escalation), response.optString("escalation_pattern", "unclear")));
        card.addView(Ui.keyValue(this, getString(R.string.ai_model), response.optString("model", "OpenRouter vision")));
        card.addView(Ui.keyValue(this, getString(R.string.ai_endpoint_source),
                fromFirebase ? getString(R.string.deepfake_source_firebase) : getString(R.string.deepfake_source_fallback)));

        String summary = response.optString("summary", "");
        if (!summary.isEmpty()) {
            card.addView(Ui.space(this, 8));
            card.addView(Ui.text(this, summary, 14, Ui.TEXT, true));
        }
        addCategories(card, response.optJSONArray("categories"));
        addStringArray(card, getString(R.string.harass_evidence_signals), response.optJSONArray("evidence_signals"));
        addStringArray(card, getString(R.string.ai_recommended_actions), response.optJSONArray("recommended_actions"));
        card.addView(Ui.space(this, 8));
        card.addView(Ui.caption(this, response.optString("disclaimer", getString(R.string.harass_preserve))));
        result.addView(card);

        if (danger || score >= 70 || "critical".equalsIgnoreCase(severity)) {
            Button sos = Ui.button(this, getString(R.string.harass_sos), Ui.DANGER);
            sos.setOnClickListener(v -> startActivity(new Intent(this, SosActivity.class)
                    .putExtra("silent", false)
                    .putExtra("source", "harassment_scan_ai")));
            result.addView(sos);
        }
        result.addView(Ui.caption(this, getString(R.string.harass_preserve)));
    }

    private void addCategories(LinearLayout card, JSONArray values) {
        if (values == null || values.length() == 0) return;
        card.addView(Ui.space(this, 8));
        card.addView(Ui.text(this, getString(R.string.harass_categories), 14, Ui.TEXT, true));
        for (int i = 0; i < values.length(); i++) {
            JSONObject item = values.optJSONObject(i);
            if (item == null) continue;
            String name = item.optString("name", "risk").replace('_', ' ');
            int score = clamp(item.optInt("score", 0));
            String evidence = item.optString("evidence", "");
            String line = "• " + name + " (" + score + ")" + (evidence.isEmpty() ? "" : ": " + evidence);
            card.addView(Ui.text(this, line, 13, Ui.MUTED, false));
        }
    }

    private void addStringArray(LinearLayout card, String heading, JSONArray values) {
        if (values == null || values.length() == 0) return;
        card.addView(Ui.space(this, 8));
        card.addView(Ui.text(this, heading, 14, Ui.TEXT, true));
        for (int i = 0; i < values.length(); i++) {
            String value = values.optString(i, "").trim();
            if (!value.isEmpty()) card.addView(Ui.text(this, "• " + value, 13, Ui.MUTED, false));
        }
    }

    private void setBusy(boolean busy, String message) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        status.setText(message);
        chooseButton.setEnabled(!busy);
        analyzeButton.setEnabled(!busy && !images.isEmpty());
        context.setEnabled(!busy);
        immediateDanger.setEnabled(!busy);
        chooseButton.setAlpha(busy ? 0.55f : 1f);
        analyzeButton.setAlpha(analyzeButton.isEnabled() ? 1f : 0.45f);
    }

    private void showError(String message) {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, getString(R.string.ai_error_title), 16, Ui.DANGER, true));
        card.addView(Ui.caption(this, message));
        card.addView(Ui.caption(this, getString(R.string.ai_server_help)));
        result.addView(card);
    }

    private static int clamp(int value) { return Math.max(0, Math.min(100, value)); }
    private static int riskColor(String risk, int score) {
        if ("critical".equalsIgnoreCase(risk) || "high".equalsIgnoreCase(risk) || score >= 70) return Ui.DANGER;
        if ("moderate".equalsIgnoreCase(risk) || "medium".equalsIgnoreCase(risk) || score >= 35) return Ui.WARNING;
        return Ui.SUCCESS;
    }
}
