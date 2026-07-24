package com.cybersafety.guardian.features.scan;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.NetworkUtils;
import com.cybersafety.guardian.core.SafetyAiConfig;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.features.report.CyberReportActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class LinkScannerActivity extends BaseActivity {
    private EditText input;
    private EditText context;
    private LinearLayout result;
    private Button scanButton;
    private ProgressBar progress;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        render();
    }

    private void render() {
        LinearLayout screen = Ui.screen(this, getString(R.string.link_title), getString(R.string.link_sub));
        LinearLayout content = Ui.contentOf(screen);

        LinearLayout warning = Ui.card(this);
        warning.addView(Ui.text(this, getString(R.string.link_warning_title), 16, Ui.WARNING, true));
        warning.addView(Ui.caption(this, getString(R.string.link_warning_msg)));
        content.addView(warning);

        input = Ui.input(this, getString(R.string.link_input));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        content.addView(input);
        context = Ui.multiline(this, getString(R.string.link_context_hint));
        context.setMinLines(3);
        content.addView(context);

        scanButton = Ui.button(this, getString(R.string.link_analyze), Ui.PRIMARY);
        scanButton.setOnClickListener(v -> scan());
        content.addView(scanButton);

        LinearLayout progressCard = Ui.card(this);
        progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        progressParams.gravity = Gravity.CENTER;
        progressCard.addView(progress, progressParams);
        status = Ui.caption(this, getString(R.string.link_ready));
        status.setGravity(Gravity.CENTER);
        progressCard.addView(status);
        content.addView(progressCard);

        result = Ui.column(this);
        content.addView(result);
        setContentView(screen);
    }

    private void scan() {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) {
            Ui.toast(this, getString(R.string.link_empty));
            return;
        }
        if (!NetworkUtils.isOnline(this)) {
            Ui.info(this, getString(R.string.ai_offline_title), getString(R.string.ai_offline_message));
            return;
        }

        setBusy(true, getString(R.string.link_analyzing));
        result.removeAllViews();
        SafetyAiConfig.resolve(this, config -> runOnUiThread(() -> {
            if (!config.enabled || config.baseUrl.isEmpty()) {
                setBusy(false, getString(R.string.ai_failed));
                Ui.info(this, getString(R.string.ai_unavailable_title), getString(R.string.ai_unavailable_message));
                return;
            }
            Map<String, String> fields = new HashMap<>();
            fields.put("url", raw);
            fields.put("context", context.getText().toString().trim());
            SafetyAiApiClient.postForm(this, config.linkUrl(), fields, new SafetyAiApiClient.Callback() {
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
        int score = clamp(response.optInt("risk_score", 50));
        int confidence = clamp(response.optInt("confidence", 50));
        String risk = response.optString("risk_level", score >= 70 ? "high" : score >= 35 ? "medium" : "low");
        int color = riskColor(risk, score);

        LinearLayout card = Ui.card(this);
        TextView scoreView = Ui.text(this, String.valueOf(score), 48, color, true);
        scoreView.setGravity(Gravity.CENTER);
        card.addView(scoreView);
        TextView label = Ui.text(this, risk.toUpperCase(Locale.ROOT) + " " + getString(R.string.link_risk_suffix), 16, color, true);
        label.setGravity(Gravity.CENTER);
        card.addView(label);
        card.addView(Ui.keyValue(this, getString(R.string.ai_confidence), confidence + "%"));
        card.addView(Ui.keyValue(this, getString(R.string.ai_model), response.optString("model", "OpenRouter")));
        card.addView(Ui.keyValue(this, getString(R.string.ai_endpoint_source),
                fromFirebase ? getString(R.string.deepfake_source_firebase) : getString(R.string.deepfake_source_fallback)));

        String summary = response.optString("summary", "");
        if (!summary.isEmpty()) {
            card.addView(Ui.space(this, 8));
            card.addView(Ui.text(this, summary, 14, Ui.TEXT, true));
        }
        addStringArray(card, getString(R.string.link_why), response.optJSONArray("indicators"));
        addStringArray(card, getString(R.string.ai_recommended_actions), response.optJSONArray("recommended_actions"));
        String limitation = response.optString("limitation", getString(R.string.link_ai_only_limitation));
        card.addView(Ui.space(this, 8));
        card.addView(Ui.caption(this, limitation));
        result.addView(card);

        Button report = Ui.button(this, getString(R.string.link_add_report), Ui.DANGER);
        report.setOnClickListener(v -> startActivity(new Intent(this, CyberReportActivity.class)));
        result.addView(report);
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
        scanButton.setEnabled(!busy);
        input.setEnabled(!busy);
        context.setEnabled(!busy);
        scanButton.setAlpha(busy ? 0.55f : 1f);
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
        if ("high".equalsIgnoreCase(risk) || "critical".equalsIgnoreCase(risk) || score >= 70) return Ui.DANGER;
        if ("medium".equalsIgnoreCase(risk) || "moderate".equalsIgnoreCase(risk) || score >= 35) return Ui.WARNING;
        return Ui.SUCCESS;
    }
}
