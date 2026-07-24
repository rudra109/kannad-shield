package com.cybersafety.guardian.ieecs.network;

import okhttp3.CertificatePinner;
import okhttp3.ConnectionSpec;
import okhttp3.OkHttpClient;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Secures all outbound network communication.
 *
 * In PRODUCTION (https://), Certificate Pinning and TLS 1.2+ are enforced
 * to prevent Man-in-the-Middle (MITM) attacks.
 *
 * In DEVELOPMENT (http://), pinning is skipped because:
 *  - Certificate pinning requires HTTPS — OkHttp throws IllegalArgumentException
 *    if the pattern starts with "http:" instead of a plain hostname.
 *  - The local dev backend (10.0.2.2:8888) is HTTP-only.
 */
public class NetworkClient {

    // API_BASE_URL is set in app/build.gradle:
    //   debug   → "http://10.0.2.2:8888"   (emulator)
    //   release → "https://your-production-host"
    public static final String API_BASE_URL = com.cybersafety.guardian.BuildConfig.API_BASE_URL;

    // Production public-key hashes (SHA-256 of the server's certificate).
    // Replace with real hashes before deploying to production.
    private static final String PIN_1 = "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private static final String PIN_2 = "sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=";

    private static OkHttpClient instance;

    private NetworkClient() {}

    /**
     * Returns the Singleton OkHttpClient.
     * Automatically switches between hardened (production) and permissive (dev) modes
     * based on whether API_BASE_URL starts with "https://".
     */
    public static synchronized OkHttpClient getInstance() {
        if (instance == null) {
            boolean isHttps = API_BASE_URL.startsWith("https://");

            OkHttpClient.Builder builder = new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.MINUTES)  // Large timeout for video uploads
                    .readTimeout(30, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true);

            if (isHttps) {
                // ── PRODUCTION: enforce TLS + certificate pinning ──────────
                String hostname = API_BASE_URL
                        .replace("https://", "")
                        .replaceAll("/.*$", "")   // strip path
                        .replaceAll(":\\d+$", ""); // strip port

                CertificatePinner certificatePinner = new CertificatePinner.Builder()
                        .add(hostname, PIN_1)
                        .add(hostname, PIN_2)
                        .build();

                builder.certificatePinner(certificatePinner)
                        // TLS 1.2 and 1.3 only — rejects obsolete TLS 1.0/1.1
                        .connectionSpecs(Arrays.asList(
                                ConnectionSpec.RESTRICTED_TLS
                        ));
            } else {
                // ── DEVELOPMENT: allow cleartext HTTP (emulator / local LAN) ──
                // CertificatePinner is intentionally skipped — it only works with HTTPS.
                // network_security_config.xml already whitelists 10.0.2.2 for cleartext.
                builder.connectionSpecs(Arrays.asList(
                        ConnectionSpec.CLEARTEXT,       // allows http://
                        ConnectionSpec.COMPATIBLE_TLS   // allows https:// if needed
                ));
            }

            instance = builder.build();
        }
        return instance;
    }
}
