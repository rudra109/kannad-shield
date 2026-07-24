package com.cybersafety.guardian.ieecs.network;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.cybersafety.guardian.ieecs.security.SecureVaultStorage;

import java.io.File;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSink;
import okio.Okio;
import okio.Source;

/**
 * Background worker responsible for transmitting encrypted evidence packages to the server.
 * Survived process death and reboots. Re-attempts execution on network failure.
 * Implements strict plaintext stream cleanup upon a successful 200 OK.
 */
public class EvidenceUploadWorker extends Worker {

    private static final String TAG = "EvidenceUploadWorker";
    
    public static final String KEY_INCIDENT_ID = "incident_id";
    public static final String KEY_EVIDENCE_TYPE = "evidence_type";
    public static final String KEY_FILE_PATH = "file_path";
    public static final String KEY_SHA256_HASH = "sha256_hash";

    public EvidenceUploadWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Data input = getInputData();
        String incidentId = input.getString(KEY_INCIDENT_ID);
        String evidenceType = input.getString(KEY_EVIDENCE_TYPE);
        String encryptedFilePath = input.getString(KEY_FILE_PATH);
        String expectedHash = input.getString(KEY_SHA256_HASH);

        if (encryptedFilePath == null || incidentId == null) {
            Log.e(TAG, "Invalid upload parameters. Failing fast.");
            return Result.failure();
        }

        File encryptedFile = new File(encryptedFilePath);
        if (!encryptedFile.exists()) {
            Log.e(TAG, "Encrypted evidence missing: " + encryptedFilePath);
            return Result.failure();
        }

        SecureVaultStorage secureStorage = new SecureVaultStorage(getApplicationContext());
        OkHttpClient client = NetworkClient.getInstance();

        try {
            // Create streaming request body to avoid loading large MP4s into RAM.
            // BUGFIX: We MUST instantiate the InputStream inside writeTo().
            // If OkHttp encounters a network drop and retries the request internally,
            // it calls writeTo() again. If the stream was opened outside, it would be exhausted/closed,
            // resulting in a corrupted 0-byte upload or IOException.
            RequestBody streamingBody = new RequestBody() {
                @Override
                public MediaType contentType() {
                    return MediaType.parse("application/octet-stream");
                }

                @Override
                public void writeTo(@NonNull BufferedSink sink) throws java.io.IOException {
                    try {
                        InputStream decryptedStream = secureStorage.getDecryptedStreamForUpload(encryptedFilePath);
                        try (Source source = Okio.source(decryptedStream)) {
                            sink.writeAll(source);
                        }
                    } catch (java.security.GeneralSecurityException e) {
                        // Integrity failure (e.g. AES-GCM Authentication Tag mismatch). 
                        // This means the local encrypted file was corrupted or tampered with.
                        throw new java.io.IOException("Cryptographic integrity verification failed before/during upload.", e);
                    }
                }
            };

            MultipartBody requestBody = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("incidentId", incidentId)
                    .addFormDataPart("evidenceType", evidenceType != null ? evidenceType : "UNKNOWN")
                    .addFormDataPart("sha256Hash", expectedHash != null ? expectedHash : "")
                    .addFormDataPart("evidenceFile", encryptedFile.getName(), streamingBody)
                    .build();

            Request request = new Request.Builder()
                    .url(NetworkClient.API_BASE_URL + "/api/v1/evidence/upload")
                    .post(requestBody)
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful()) {
                    Log.i(TAG, "Upload successful for: " + encryptedFilePath);
                    
                    // CRITICAL INTEGRATION: Only delete the local encrypted vault copy 
                    // AFTER the server explicitly confirms receipt and integrity.
                    secureStorage.deleteSecurely(encryptedFilePath);
                    
                    return Result.success();
                } else {
                    int code = response.code();
                    if (code >= 500 || code == 429) {
                        Log.w(TAG, "Server error (" + code + "), retrying...");
                        return Result.retry();
                    } else {
                        Log.e(TAG, "Client error (" + code + "), failing permanently.");
                        return Result.failure();
                    }
                }
            }

        } catch (java.io.IOException e) {
            if (e.getMessage() != null && e.getMessage().contains("Cryptographic integrity")) {
                Log.e(TAG, "Evidence corrupted. Canceling upload permanently.", e);
                return Result.failure();
            }
            Log.e(TAG, "Network exception during upload. Retrying.", e);
            return Result.retry(); // Triggers exponential backoff
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error. Retrying.", e);
            return Result.retry();
        }
    }
}
