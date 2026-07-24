package com.cybersafety.guardian.core;

import android.content.Context;
import android.text.TextUtils;

import com.cybersafety.guardian.BuildConfig;
import com.cybersafety.guardian.R;
import com.google.firebase.FirebaseApp;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;

/** Resolves the shared Kaggle/ngrok API and the three OpenRouter-backed endpoints. */
public final class SafetyAiConfig {
    public static final String KEY_BASE_URL = "deepfake_api_base_url";
    public static final String KEY_LINK_ENDPOINT = "safety_ai_link_endpoint";
    public static final String KEY_PROFILE_ENDPOINT = "safety_ai_profile_endpoint";
    public static final String KEY_HARASSMENT_ENDPOINT = "safety_ai_harassment_endpoint";
    public static final String KEY_ENABLED = "safety_ai_features_enabled";

    public interface Callback {
        void onResolved(Config config);
    }

    public static final class Config {
        public final String baseUrl;
        public final String linkEndpoint;
        public final String profileEndpoint;
        public final String harassmentEndpoint;
        public final boolean enabled;
        public final boolean fromFirebase;

        Config(String baseUrl, String linkEndpoint, String profileEndpoint,
               String harassmentEndpoint, boolean enabled, boolean fromFirebase) {
            this.baseUrl = normalizeBaseUrl(baseUrl);
            this.linkEndpoint = normalizeEndpoint(linkEndpoint, "/scan-link");
            this.profileEndpoint = normalizeEndpoint(profileEndpoint, "/analyze-profile");
            this.harassmentEndpoint = normalizeEndpoint(harassmentEndpoint, "/analyze-harassment");
            this.enabled = enabled;
            this.fromFirebase = fromFirebase;
        }

        public String linkUrl() { return baseUrl + linkEndpoint; }
        public String profileUrl() { return baseUrl + profileEndpoint; }
        public String harassmentUrl() { return baseUrl + harassmentEndpoint; }
    }

    private SafetyAiConfig() {}

    public static void resolve(Context context, Callback callback) {
        if (callback == null) return;
        Config fallback = fallback();
        try {
            FirebaseApp app = FirebaseApp.getApps(context).isEmpty()
                    ? FirebaseApp.initializeApp(context)
                    : FirebaseApp.getInstance();
            if (app == null) {
                callback.onResolved(fallback);
                return;
            }

            FirebaseRemoteConfig remote = FirebaseRemoteConfig.getInstance();
            FirebaseRemoteConfigSettings settings = new FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(BuildConfig.DEBUG ? 0L : 3600L)
                    .setFetchTimeoutInSeconds(12L)
                    .build();
            remote.setConfigSettingsAsync(settings);
            remote.setDefaultsAsync(R.xml.remote_config_defaults);
            remote.fetchAndActivate().addOnCompleteListener(task -> {
                String base = remote.getString(KEY_BASE_URL);
                if (TextUtils.isEmpty(base)) {
                    callback.onResolved(fallback);
                    return;
                }
                callback.onResolved(new Config(
                        base,
                        remote.getString(KEY_LINK_ENDPOINT),
                        remote.getString(KEY_PROFILE_ENDPOINT),
                        remote.getString(KEY_HARASSMENT_ENDPOINT),
                        remote.getBoolean(KEY_ENABLED),
                        true
                ));
            });
        } catch (Throwable ignored) {
            callback.onResolved(fallback);
        }
    }

    private static Config fallback() {
        return new Config(
                BuildConfig.API_BASE_URL,
                "/scan-link",
                "/analyze-profile",
                "/analyze-harassment",
                true,
                false
        );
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
