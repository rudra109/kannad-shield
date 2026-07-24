package com.cybersafety.guardian.features.scan;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.DeepfakeApiConfig;
import com.cybersafety.guardian.core.NetworkUtils;
import com.cybersafety.guardian.core.Ui;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.Locale;

public class DeepfakeScannerActivity extends BaseActivity {
    private static final int PICK_IMAGE = 812;
    private static final int PICK_VIDEO = 813;
    private static final long MAX_IMAGE_BYTES = 20L * 1024L * 1024L;
    private static final long MAX_VIDEO_BYTES = 120L * 1024L * 1024L;
    private static final long MAX_VIDEO_DURATION_MS = 30_000L;

    private LinearLayout selectedContainer;
    private LinearLayout resultContainer;
    private Button analyzeButton;
    private Button chooseImageButton;
    private Button chooseVideoButton;
    private ProgressBar progressBar;
    private TextView progressText;

    private Uri selectedUri;
    private String selectedName;
    private String selectedMime;
    private long selectedSize;
    private long selectedDurationMs;
    private boolean selectedVideo;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        render();
    }

    private void render() {
        LinearLayout screen = Ui.screen(this, getString(R.string.deepfake_title), getString(R.string.deepfake_sub));
        LinearLayout content = Ui.contentOf(screen);

        LinearLayout notice = Ui.card(this);
        notice.addView(Ui.text(this, getString(R.string.deepfake_notice_title), 16, Ui.SUCCESS, true));
        notice.addView(Ui.caption(this, getString(R.string.deepfake_notice_msg)));
        content.addView(notice);

        content.addView(Ui.section(this, getString(R.string.deepfake_select_media)));
        chooseImageButton = Ui.button(this, getString(R.string.deepfake_choose_image), Ui.PRIMARY);
        chooseImageButton.setOnClickListener(v -> pickMedia(false));
        content.addView(chooseImageButton);

        chooseVideoButton = Ui.outlineButton(this, getString(R.string.deepfake_choose_video), Ui.PRIMARY);
        chooseVideoButton.setOnClickListener(v -> pickMedia(true));
        content.addView(chooseVideoButton);
        content.addView(Ui.caption(this, getString(R.string.deepfake_video_recommendation)));

        selectedContainer = Ui.column(this);
        content.addView(selectedContainer);

        analyzeButton = Ui.button(this, getString(R.string.deepfake_analyze), Ui.SUCCESS);
        analyzeButton.setEnabled(false);
        analyzeButton.setAlpha(0.45f);
        analyzeButton.setOnClickListener(v -> analyzeSelected());
        content.addView(analyzeButton);

        LinearLayout progressCard = Ui.card(this);
        progressBar = new ProgressBar(this);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
        pp.gravity = Gravity.CENTER;
        progressCard.addView(progressBar, pp);
        progressText = Ui.text(this, getString(R.string.deepfake_ready), 13, Ui.MUTED, false);
        progressText.setGravity(Gravity.CENTER);
        progressText.setPadding(0, Ui.dp(this, 8), 0, 0);
        progressCard.addView(progressText);
        content.addView(progressCard);

        resultContainer = Ui.column(this);
        content.addView(resultContainer);
        setContentView(screen);
    }

    private void pickMedia(boolean video) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(video ? "video/*" : "image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, video ? PICK_VIDEO : PICK_IMAGE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode != PICK_IMAGE && requestCode != PICK_VIDEO)
                || resultCode != RESULT_OK || data == null || data.getData() == null) return;

        Uri uri = data.getData();
        boolean video = requestCode == PICK_VIDEO;
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}

        MediaInfo info = readMediaInfo(uri, video);
        if (info == null) return;
        long max = video ? MAX_VIDEO_BYTES : MAX_IMAGE_BYTES;
        if (info.size > max) {
            Ui.info(this, getString(R.string.deepfake_file_too_large_title),
                    String.format(Locale.getDefault(), getString(R.string.deepfake_file_too_large),
                            video ? 120 : 20));
            return;
        }
        if (video && info.durationMs > MAX_VIDEO_DURATION_MS) {
            Ui.info(this, getString(R.string.deepfake_video_too_long_title),
                    getString(R.string.deepfake_video_too_long));
            return;
        }

        selectedUri = uri;
        selectedVideo = video;
        selectedName = info.name;
        selectedMime = info.mime;
        selectedSize = info.size;
        selectedDurationMs = info.durationMs;
        resultContainer.removeAllViews();
        showSelection();
        analyzeButton.setEnabled(true);
        analyzeButton.setAlpha(1f);
        progressText.setText(getString(R.string.deepfake_ready_to_analyze));
    }

    private MediaInfo readMediaInfo(Uri uri, boolean video) {
        String name = video ? "recorded-video.mp4" : "screenshot.jpg";
        String mime = getContentResolver().getType(uri);
        long size = 0L;
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex);
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex);
            }
        } catch (Exception ignored) {}

        long duration = 0L;
        if (video) {
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            try {
                retriever.setDataSource(this, uri);
                String value = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (value != null) duration = Long.parseLong(value);
            } catch (Exception error) {
                Ui.info(this, getString(R.string.deepfake_file_error_title), getString(R.string.deepfake_video_read_error));
                return null;
            } finally {
                try { retriever.release(); } catch (Exception ignored) {}
            }
        }

        if (mime == null) mime = video ? "video/mp4" : "image/jpeg";
        try (InputStream stream = getContentResolver().openInputStream(uri)) {
            if (stream == null) throw new FileNotFoundException();
        } catch (Exception error) {
            Ui.info(this, getString(R.string.deepfake_file_error_title), getString(R.string.deepfake_file_read_error));
            return null;
        }
        return new MediaInfo(name, mime, size, duration);
    }

    private void showSelection() {
        selectedContainer.removeAllViews();
        LinearLayout card = Ui.card(this);
        TextView type = Ui.chip(this,
                selectedVideo ? getString(R.string.deepfake_video_selected) : getString(R.string.deepfake_image_selected),
                selectedVideo ? Ui.WARNING : Ui.PRIMARY);
        card.addView(type);

        if (!selectedVideo) {
            ImageView preview = new ImageView(this);
            preview.setImageURI(selectedUri);
            preview.setAdjustViewBounds(true);
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            preview.setBackgroundColor(0xFFE9EDF4);
            LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(-1, Ui.dp(this, 190));
            imageParams.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            card.addView(preview, imageParams);
        }

        card.addView(Ui.keyValue(this, getString(R.string.deepfake_filename), selectedName));
        card.addView(Ui.keyValue(this, getString(R.string.deepfake_type), selectedMime));
        card.addView(Ui.keyValue(this, getString(R.string.deepfake_size), formatSize(selectedSize)));
        if (selectedVideo) {
            card.addView(Ui.keyValue(this, getString(R.string.deepfake_duration), formatDuration(selectedDurationMs)));
        }
        selectedContainer.addView(card);
    }

    private void analyzeSelected() {
        if (selectedUri == null) return;
        if (!NetworkUtils.isOnline(this)) {
            Ui.info(this, getString(R.string.deepfake_offline_title), getString(R.string.deepfake_offline_message));
            return;
        }
        setBusy(true, getString(R.string.deepfake_fetching_endpoint));
        resultContainer.removeAllViews();

        DeepfakeApiConfig.resolve(this, config -> runOnUiThread(() -> {
            if (!config.enabled) {
                setBusy(false, getString(R.string.deepfake_disabled));
                Ui.info(this, getString(R.string.deepfake_unavailable_title), getString(R.string.deepfake_disabled));
                return;
            }
            if (config.baseUrl == null || config.baseUrl.trim().isEmpty()) {
                setBusy(false, getString(R.string.deepfake_endpoint_missing));
                Ui.info(this, getString(R.string.deepfake_unavailable_title), getString(R.string.deepfake_endpoint_missing));
                return;
            }
            progressText.setText(selectedVideo
                    ? getString(R.string.deepfake_uploading_video)
                    : getString(R.string.deepfake_uploading_image));
            DeepfakeApiClient.upload(this, config.endpointFor(selectedVideo), selectedUri,
                    selectedName, selectedMime, new DeepfakeApiClient.Callback() {
                        @Override public void onSuccess(DeepfakeApiClient.ScanResult result) {
                            setBusy(false, getString(R.string.deepfake_complete));
                            showResult(result, config.fromFirebase);
                        }

                        @Override public void onError(String message) {
                            setBusy(false, getString(R.string.deepfake_failed));
                            showError(message);
                        }
                    });
        }));
    }

    private void setBusy(boolean busy, String status) {
        progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
        progressText.setText(status);
        chooseImageButton.setEnabled(!busy);
        chooseVideoButton.setEnabled(!busy);
        analyzeButton.setEnabled(!busy && selectedUri != null);
        float alpha = busy ? 0.55f : 1f;
        chooseImageButton.setAlpha(alpha);
        chooseVideoButton.setAlpha(alpha);
        analyzeButton.setAlpha(analyzeButton.isEnabled() ? 1f : 0.45f);
    }

    private void showResult(DeepfakeApiClient.ScanResult result, boolean fromFirebase) {
        resultContainer.removeAllViews();
        LinearLayout card = Ui.card(this);
        int color = riskColor(result.fakeProbability);
        TextView score = Ui.text(this, result.scorePercent() + "%", 43, color, true);
        score.setGravity(Gravity.CENTER);
        card.addView(score);

        TextView risk = Ui.text(this, riskLabel(result), 17, color, true);
        risk.setGravity(Gravity.CENTER);
        card.addView(risk);
        card.addView(Ui.space(this, 8));
        card.addView(Ui.keyValue(this, getString(R.string.deepfake_model), result.model));
        card.addView(Ui.keyValue(this, getString(R.string.deepfake_server_label), result.label));
        if (result.framesAnalyzed > 0) {
            card.addView(Ui.keyValue(this, getString(R.string.deepfake_frames), String.valueOf(result.framesAnalyzed)));
        }
        if (result.facesDetected > 0) {
            card.addView(Ui.keyValue(this, getString(R.string.deepfake_faces), String.valueOf(result.facesDetected)));
        }
        if (result.processingMs > 0) {
            card.addView(Ui.keyValue(this, getString(R.string.deepfake_processing_time),
                    String.format(Locale.getDefault(), "%.1f s", result.processingMs / 1000d)));
        }
        card.addView(Ui.keyValue(this, getString(R.string.deepfake_endpoint_source),
                fromFirebase ? getString(R.string.deepfake_source_firebase) : getString(R.string.deepfake_source_fallback)));
        TextView message = Ui.text(this, result.message, 14, Ui.TEXT, true);
        message.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        card.addView(message);
        card.addView(Ui.caption(this, result.disclaimer));
        resultContainer.addView(card);
    }

    private void showError(String message) {
        resultContainer.removeAllViews();
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, getString(R.string.deepfake_server_error_title), 16, Ui.DANGER, true));
        card.addView(Ui.caption(this, message));
        card.addView(Ui.space(this, 6));
        card.addView(Ui.caption(this, getString(R.string.deepfake_server_error_help)));
        resultContainer.addView(card);
    }

    private int riskColor(double probability) {
        if (probability >= 0.75d) return Ui.DANGER;
        if (probability >= 0.40d) return Ui.WARNING;
        return Ui.SUCCESS;
    }

    private String riskLabel(DeepfakeApiClient.ScanResult result) {
        String risk = result.riskLevel == null ? "" : result.riskLevel.toLowerCase(Locale.ROOT);
        if (risk.contains("high") || result.fakeProbability >= 0.75d) return getString(R.string.deepfake_risk_high);
        if (risk.contains("low") || result.fakeProbability < 0.40d) return getString(R.string.deepfake_risk_low);
        return getString(R.string.deepfake_risk_inconclusive);
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return getString(R.string.deepfake_unknown_size);
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024L * 1024L) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024d);
        return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024d * 1024d));
    }

    private String formatDuration(long milliseconds) {
        long seconds = Math.max(0, milliseconds / 1000L);
        return String.format(Locale.getDefault(), "%d:%02d", seconds / 60L, seconds % 60L);
    }

    private static final class MediaInfo {
        final String name;
        final String mime;
        final long size;
        final long durationMs;

        MediaInfo(String name, String mime, long size, long durationMs) {
            this.name = name;
            this.mime = mime;
            this.size = size;
            this.durationMs = durationMs;
        }
    }
}
