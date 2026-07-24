package com.cybersafety.guardian.features.scan;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

final class DeepfakeApiClient {
    interface Callback {
        void onSuccess(ScanResult result);
        void onError(String message);
    }

    static final class ScanResult {
        final double fakeProbability;
        final String label;
        final String riskLevel;
        final String model;
        final String message;
        final String disclaimer;
        final long processingMs;
        final int framesAnalyzed;
        final int facesDetected;
        final String rawJson;

        ScanResult(double fakeProbability, String label, String riskLevel, String model,
                   String message, String disclaimer, long processingMs,
                   int framesAnalyzed, int facesDetected, String rawJson) {
            this.fakeProbability = clamp(fakeProbability);
            this.label = label;
            this.riskLevel = riskLevel;
            this.model = model;
            this.message = message;
            this.disclaimer = disclaimer;
            this.processingMs = processingMs;
            this.framesAnalyzed = framesAnalyzed;
            this.facesDetected = facesDetected;
            this.rawJson = rawJson;
        }

        int scorePercent() {
            return (int) Math.round(fakeProbability * 100d);
        }

        private static double clamp(double value) {
            if (Double.isNaN(value) || Double.isInfinite(value)) return 0.5d;
            if (value > 1d && value <= 100d) value /= 100d;
            return Math.max(0d, Math.min(1d, value));
        }
    }

    private DeepfakeApiClient() {}

    static void upload(Context context, String endpoint, Uri uri, String fileName,
                       String mimeType, Callback callback) {
        Context appContext = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String boundary = "CyberShield-" + UUID.randomUUID();
                connection = (HttpURLConnection) new URL(endpoint).openConnection();
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setUseCaches(false);
                connection.setConnectTimeout(30_000);
                connection.setReadTimeout(12 * 60_000);
                connection.setChunkedStreamingMode(1024 * 1024);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                connection.setRequestProperty("ngrok-skip-browser-warning", "1");
                connection.setRequestProperty("X-CyberShield-Client", "android-java/1.1");

                ContentResolver resolver = appContext.getContentResolver();
                try (DataOutputStream out = new DataOutputStream(connection.getOutputStream())) {
                    writeUtf8(out, "--" + boundary + "\r\n");
                    writeUtf8(out, "Content-Disposition: form-data; name=\"file\"; filename=\""
                            + safeFileName(fileName) + "\"\r\n");
                    writeUtf8(out, "Content-Type: " + (mimeType == null ? "application/octet-stream" : mimeType) + "\r\n\r\n");
                    try (InputStream in = new BufferedInputStream(resolver.openInputStream(uri))) {
                        if (in == null) throw new IllegalStateException("The selected file cannot be opened.");
                        byte[] buffer = new byte[1024 * 1024];
                        int read;
                        while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                    }
                    writeUtf8(out, "\r\n--" + boundary + "--\r\n");
                    out.flush();
                }

                int status = connection.getResponseCode();
                InputStream responseStream = status >= 200 && status < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                String response = readAll(responseStream);
                if (status < 200 || status >= 300) {
                    String detail = extractError(response);
                    throw new IllegalStateException("Server returned HTTP " + status + (detail.isEmpty() ? "" : ": " + detail));
                }
                ScanResult result = parseResult(response);
                main.post(() -> callback.onSuccess(result));
            } catch (Exception error) {
                String message = error.getMessage();
                if (message == null || message.trim().isEmpty()) message = error.getClass().getSimpleName();
                String finalMessage = message;
                main.post(() -> callback.onError(finalMessage));
            } finally {
                if (connection != null) connection.disconnect();
            }
        }, "deepfake-upload").start();
    }

    private static ScanResult parseResult(String json) throws Exception {
        JSONObject object = new JSONObject(json);
        JSONObject resultObject = object.optJSONObject("result");
        if (resultObject == null) resultObject = object;

        double probability = firstDouble(resultObject,
                "deepfake_probability", "fake_probability", "probability", "score", "confidence");
        if (Double.isNaN(probability)) probability = firstDouble(object,
                "deepfake_probability", "fake_probability", "probability", "score", "confidence");
        if (Double.isNaN(probability)) probability = 0.5d;

        String label = firstString(resultObject, "label", "prediction", "result");
        String risk = firstString(resultObject, "risk_level", "risk");
        String model = firstString(resultObject, "model", "model_name");
        String message = firstString(resultObject, "message", "summary");
        String disclaimer = firstString(resultObject, "disclaimer", "limitations");
        long processing = firstLong(resultObject, "processing_ms", "processing_time_ms", "elapsed_ms");
        int frames = (int) firstLong(resultObject, "frames_analyzed", "frames_processed");
        int faces = (int) firstLong(resultObject, "faces_detected", "face_count");

        if (label.isEmpty()) label = probability >= 0.5d ? "FAKE" : "REAL";
        if (risk.isEmpty()) {
            risk = probability >= 0.75d ? "high" : probability >= 0.4d ? "inconclusive" : "low";
        }
        if (model.isEmpty()) model = "Deepfake detector";
        if (message.isEmpty()) message = "AI-assisted media analysis completed.";
        if (disclaimer.isEmpty()) disclaimer = "This result is an automated risk indicator, not definitive proof.";

        return new ScanResult(probability, label, risk, model, message, disclaimer,
                processing, frames, faces, json);
    }

    private static double firstDouble(JSONObject object, String... keys) {
        for (String key : keys) {
            if (!object.has(key)) continue;
            Object value = object.opt(key);
            if (value instanceof Number) return ((Number) value).doubleValue();
            try { return Double.parseDouble(String.valueOf(value)); } catch (Exception ignored) {}
        }
        return Double.NaN;
    }

    private static long firstLong(JSONObject object, String... keys) {
        for (String key : keys) {
            if (!object.has(key)) continue;
            Object value = object.opt(key);
            if (value instanceof Number) return ((Number) value).longValue();
            try { return Long.parseLong(String.valueOf(value)); } catch (Exception ignored) {}
        }
        return 0L;
    }

    private static String firstString(JSONObject object, String... keys) {
        for (String key : keys) {
            String value = object.optString(key, "").trim();
            if (!value.isEmpty() && !"null".equalsIgnoreCase(value)) return value;
        }
        return "";
    }

    private static String extractError(String response) {
        try {
            JSONObject object = new JSONObject(response);
            Object detail = object.opt("detail");
            if (detail != null) return String.valueOf(detail);
            return object.optString("message", "");
        } catch (Exception ignored) {
            return response == null ? "" : response.trim();
        }
    }

    private static String readAll(InputStream stream) throws Exception {
        if (stream == null) return "";
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) builder.append(line);
        }
        return builder.toString();
    }

    private static void writeUtf8(DataOutputStream output, String value) throws Exception {
        output.write(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String safeFileName(String fileName) {
        String value = fileName == null ? "media" : fileName;
        return value.replace("\"", "_").replace("\r", "_").replace("\n", "_");
    }
}
