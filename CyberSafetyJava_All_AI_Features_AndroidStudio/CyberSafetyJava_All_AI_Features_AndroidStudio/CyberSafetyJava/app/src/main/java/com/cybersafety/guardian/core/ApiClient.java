package com.cybersafety.guardian.core;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.IOException;
import java.util.UUID;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class ApiClient {
    private static final String TAG = "ApiClient";
    
    // Hardcoded IP for Android Emulator loopback
    private static final String SOS_BASE_URL = com.cybersafety.guardian.BuildConfig.API_BASE_URL;
    private static final String CYBER_BASE_URL = com.cybersafety.guardian.BuildConfig.API_BASE_URL;
    private static final String WS_SOS_URL = com.cybersafety.guardian.BuildConfig.API_BASE_URL.replace("https://", "wss://").replace("http://", "ws://") + "/ws/track";

    private static String cachedToken = null;

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .pingInterval(java.time.Duration.ofSeconds(30))
            .build();
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface ApiCallback {
        void onSuccess(JSONObject response);
        void onError(Exception e);
    }
    
    public interface TokenCallback {
        void onToken(String token);
        void onError(Exception e);
    }

    // Authenticates a dummy user transparently to get a real JWT
    private static void ensureAuth(TokenCallback callback) {
        if (cachedToken != null) {
            callback.onToken(cachedToken);
            return;
        }

        new Thread(() -> {
            try {
                // We'll use a fixed phone and password for this device session
                String phone = "9999999999"; 
                String password = "dummy_password_123";
                
                // Try to register first (ignore if it fails due to already exists)
                JSONObject regPayload = new JSONObject();
                regPayload.put("phone", phone);
                regPayload.put("full_name", "Android Demo User");
                regPayload.put("password", password);
                
                Request regReq = new Request.Builder()
                        .url(SOS_BASE_URL + "/api/auth/register")
                        .post(RequestBody.create(regPayload.toString(), JSON))
                        .build();
                
                try (Response resp = client.newCall(regReq).execute()) {
                    // Ignore response, we just want to ensure it exists
                }

                // Now login to get the token
                JSONObject loginPayload = new JSONObject();
                loginPayload.put("phone", phone);
                loginPayload.put("password", password);
                
                Request loginReq = new Request.Builder()
                        .url(SOS_BASE_URL + "/api/auth/login")
                        .post(RequestBody.create(loginPayload.toString(), JSON))
                        .build();

                try (Response loginResp = client.newCall(loginReq).execute()) {
                    if (loginResp.isSuccessful()) {
                        String respBody = loginResp.body().string();
                        JSONObject json = new JSONObject(respBody);
                        cachedToken = json.getString("access_token");
                        callback.onToken(cachedToken);
                    } else {
                        callback.onError(new Exception("Login failed: " + loginResp.code()));
                    }
                }
            } catch (Exception e) {
                callback.onError(e);
            }
        }).start();
    }

    public static void submitCyberReport(String category, String title, String description, String account, String amount, ApiCallback callback) {
        ensureAuth(new TokenCallback() {
            @Override
            public void onToken(String token) {
                new Thread(() -> {
                    try {
                        JSONObject payload = new JSONObject();
                        // Map frontend categories to backend categories
                        String backCategory = "other";
                        String catLower = category.toLowerCase();
                        if (catLower.contains("stalking")) backCategory = "stalking";
                        else if (catLower.contains("harass")) backCategory = "harassment";
                        else if (catLower.contains("fraud") || catLower.contains("scam")) backCategory = "fraud";
                        else if (catLower.contains("deepfake")) backCategory = "deepfake";
                        else if (catLower.contains("fake")) backCategory = "fake_profile";
                        else if (catLower.contains("phish")) backCategory = "phishing";
                        
                        payload.put("category", backCategory);
                        payload.put("description", description + "\nTitle: " + title + "\nAccount: " + account + "\nAmount: " + amount);
                        
                        RequestBody body = RequestBody.create(payload.toString(), JSON);
                        Request request = new Request.Builder()
                                .url(CYBER_BASE_URL + "/api/cyber/report")
                                .addHeader("Authorization", "Bearer " + token)
                                .post(body)
                                .build();

                        try (Response response = client.newCall(request).execute()) {
                            if (!response.isSuccessful()) {
                                mainHandler.post(() -> callback.onError(new Exception("HTTP Error: " + response.code())));
                                return;
                            }
                            String responseData = response.body().string();
                            JSONObject json = new JSONObject(responseData);
                            mainHandler.post(() -> callback.onSuccess(json));
                        }
                    } catch (Exception e) {
                        mainHandler.post(() -> callback.onError(e));
                    }
                }).start();
            }

            @Override
            public void onError(Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static void triggerSos(double lat, double lng, boolean silent, ApiCallback callback) {
        ensureAuth(new TokenCallback() {
            @Override
            public void onToken(String token) {
                new Thread(() -> {
                    try {
                        JSONObject payload = new JSONObject();
                        payload.put("lat", lat);
                        payload.put("lng", lng);
                        payload.put("silent", silent);
                        payload.put("description", "SOS Triggered from Android App");

                        RequestBody body = RequestBody.create(payload.toString(), JSON);
                        Request request = new Request.Builder()
                                .url(SOS_BASE_URL + "/api/sos/trigger")
                                .addHeader("Authorization", "Bearer " + token)
                                .post(body)
                                .build();

                        try (Response response = client.newCall(request).execute()) {
                            if (!response.isSuccessful()) {
                                mainHandler.post(() -> callback.onError(new Exception("HTTP Error: " + response.code())));
                                return;
                            }
                            String responseData = response.body().string();
                            JSONObject json = new JSONObject(responseData);
                            mainHandler.post(() -> callback.onSuccess(json));
                        }
                    } catch (Exception e) {
                        mainHandler.post(() -> callback.onError(e));
                    }
                }).start();
            }

            @Override
            public void onError(Exception e) {
                mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public static WebSocket createSosWebSocket(String incidentId, String token, WebSocketListener listener) {
        String url = WS_SOS_URL + "?incidentId=" + incidentId;
        Request.Builder builder = new Request.Builder().url(url);
        if (token != null) {
            builder.addHeader("Authorization", "Bearer " + token);
        }
        return client.newWebSocket(builder.build(), listener);
    }

    public static void getAuthToken(TokenCallback callback) {
        ensureAuth(callback);
    }
}
