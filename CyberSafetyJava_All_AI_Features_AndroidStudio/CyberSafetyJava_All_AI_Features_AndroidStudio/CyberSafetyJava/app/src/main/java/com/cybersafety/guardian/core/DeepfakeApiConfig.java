package com.cybersafety.guardian.core;

import android.content.Context;
import android.text.TextUtils;
import com.cybersafety.guardian.BuildConfig;
import com.cybersafety.guardian.R;
import com.google.firebase.FirebaseApp;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;

/** Resolves the temporary Kaggle/ngrok API address from Firebase Remote Config. */
public final class DeepfakeApiConfig {
    public static final String KEY_BASE_URL = "deepfake_api_base_url";
    public static final String KEY_IMAGE_ENDPOINT = "deepfake_image_endpoint";
    public static final String KEY_VIDEO_ENDPOINT = "deepfake_video_endpoint";
    public static final String KEY_ENABLED = "deepfake_feature_enabled";

    public interface Callback {
        void onResolved(Config config);
    }

    public static final class Config {
        public final String baseUrl;
        public final String imageEndpoint;
        public final String videoEndpoint;
        public final boolean enabled;
        public final boolean fromFirebase;

        Config(String baseUrl, String imageEndpoint, String videoEndpoint,
               boolean enabled, boolean fromFirebase) {
            this.baseUrl = normalizeBaseUrl(baseUrl);
            this.imageEndpoint = normalizeEndpoint(imageEndpoint, "/scan-image");
            this.videoEndpoint = normalizeEndpoint(videoEndpoint, "/scan-video");
            this.enabled = enabled;
            this.fromFirebase = fromFirebase;
        }

        public String endpointFor(boolean video) {
            return baseUrl + (video ? videoEndpoint : imageEndpoint);
        }
    }

    private DeepfakeApiConfig() {}

    public static void resolve(Context context, Callback callback) {
        Config fallback = fallback();
        if (callback == null) return;

        try {
            FirebaseApp app = FirebaseApp.getApps(context).isEmpty()
                    ? FirebaseApp.initializeApp(context)
                    : FirebaseApp.getInstance();
            if (app == null) {
                callback.onResolved(fallback);
                return;
            }

            FirebaseRemoteConfig remote = FirebaseRemoteConfig.getInstance();
            long interval = BuildConfig.DEBUG ? 0L : 3600L;
            FirebaseRemoteConfigSettings settings = new FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(interval)
                    .setFetchTimeoutInSeconds(12L)
                    .build();
            remote.setConfigSettingsAsync(settings);
            remote.setDefaultsAsync(R.xml.remote_config_defaults);
            remote.fetchAndActivate().addOnCompleteListener(task -> {
                String base = remote.getString(KEY_BASE_URL);
                String image = remote.getString(KEY_IMAGE_ENDPOINT);
                String video = remote.getString(KEY_VIDEO_ENDPOINT);
                boolean enabled = remote.getBoolean(KEY_ENABLED);
                if (TextUtils.isEmpty(base)) {
                    callback.onResolved(fallback);
                    return;
                }
                callback.onResolved(new Config(base, image, video, enabled, true));
            });
        } catch (Throwable ignored) {
            callback.onResolved(fallback);
        }
    }

    private static Config fallback() {
        return new Config(BuildConfig.API_BASE_URL, "/scan-image", "/scan-video", true, false);
    }

    private static String normalizeBaseUrl(String value) {
        String result = value == null ? "" : value.trim();
        while (result.endsWith("/")) result = result.substring(0, result.length() - 1);
        return result;
    }

    private static String normalizeEndpoint(String value, String fallback) {
        String result = TextUtils.isEmpty(value) ? fallback : value.trim();
        return result.startsWith("/") ? result : "/" + result;
    }
}
