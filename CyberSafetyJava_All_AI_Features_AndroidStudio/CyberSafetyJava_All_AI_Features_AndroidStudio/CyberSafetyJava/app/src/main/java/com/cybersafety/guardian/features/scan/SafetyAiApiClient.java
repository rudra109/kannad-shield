package com.cybersafety.guardian.features.scan;

import android.content.ContentResolver;
import android.content.Context;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class SafetyAiApiClient {
    interface Callback {
        void onSuccess(JSONObject result);
        void onError(String message);
    }

    private SafetyAiApiClient() {}

    static void postForm(Context context, String endpoint, Map<String, String> fields,
                         Callback callback) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = open(endpoint);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                StringBuilder body = new StringBuilder();
                for (Map.Entry<String, String> entry : fields.entrySet()) {
                    if (body.length() > 0) body.append('&');
                    body.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
                    body.append('=');
                    body.append(URLEncoder.encode(entry.getValue() == null ? "" : entry.getValue(), "UTF-8"));
                }
                try (DataOutputStream output = new DataOutputStream(connection.getOutputStream())) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    output.flush();
                }
                deliver(connection, main, callback);
            } catch (Exception error) {
                postError(main, callback, error);
            } finally {
                if (connection != null) connection.disconnect();
            }
        }, "safety-ai-form").start();
    }

    static void postImages(Context context, String endpoint, List<SelectedImageFile> images,
                           Map<String, String> fields, Callback callback) {
        Context appContext = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        List<SelectedImageFile> safeImages = images == null ? Collections.emptyList() : images;
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String boundary = "CyberShieldAI-" + UUID.randomUUID();
                connection = open(endpoint);
                connection.setChunkedStreamingMode(512 * 1024);
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                ContentResolver resolver = appContext.getContentResolver();

                try (DataOutputStream output = new DataOutputStream(connection.getOutputStream())) {
                    for (Map.Entry<String, String> entry : fields.entrySet()) {
                        write(output, "--" + boundary + "\r\n");
                        write(output, "Content-Disposition: form-data; name=\"" + safe(entry.getKey()) + "\"\r\n\r\n");
                        write(output, entry.getValue() == null ? "" : entry.getValue());
                        write(output, "\r\n");
                    }

                    for (SelectedImageFile image : safeImages) {
                        write(output, "--" + boundary + "\r\n");
                        write(output, "Content-Disposition: form-data; name=\"files\"; filename=\""
                                + safe(image.name) + "\"\r\n");
                        write(output, "Content-Type: " + image.mimeType + "\r\n\r\n");
                        try (InputStream input = new BufferedInputStream(resolver.openInputStream(image.uri))) {
                            if (input == null) throw new IllegalStateException("A selected screenshot cannot be opened.");
                            byte[] buffer = new byte[512 * 1024];
                            int read;
                            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                        }
                        write(output, "\r\n");
                    }
                    write(output, "--" + boundary + "--\r\n");
                    output.flush();
                }
                deliver(connection, main, callback);
            } catch (Exception error) {
                postError(main, callback, error);
            } finally {
                if (connection != null) connection.disconnect();
            }
        }, "safety-ai-images").start();
    }

    private static HttpURLConnection open(String endpoint) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setUseCaches(false);
        connection.setConnectTimeout(30_000);
        connection.setReadTimeout(4 * 60_000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("ngrok-skip-browser-warning", "1");
        connection.setRequestProperty("X-CyberShield-Client", "android-java/2.0");
        return connection;
    }

    private static void deliver(HttpURLConnection connection, Handler main, Callback callback) throws Exception {
        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
        String response = readAll(stream);
        if (status < 200 || status >= 300) {
            String detail = extractError(response);
            throw new IllegalStateException("Server returned HTTP " + status
                    + (detail.isEmpty() ? "" : ": " + detail));
        }
        JSONObject object = new JSONObject(response);
        main.post(() -> callback.onSuccess(object));
    }

    private static void postError(Handler main, Callback callback, Exception error) {
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) message = error.getClass().getSimpleName();
        String finalMessage = message;
        main.post(() -> callback.onError(finalMessage));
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

    private static void write(DataOutputStream output, String value) throws Exception {
        output.write(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String safe(String value) {
        return (value == null ? "" : value)
                .replace("\"", "_")
                .replace("\r", "_")
                .replace("\n", "_");
    }
}
