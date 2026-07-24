package com.cybersafety.guardian.ieecs.network;

import android.content.Context;

import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;

import java.util.concurrent.TimeUnit;

/**
 * Orchestrates the secure queuing of encrypted evidence packages.
 * Ensures uploads survive app restarts, reboots, and intermittent connectivity.
 */
public class SecureUploadManager {

    private final Context context;

    public SecureUploadManager(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Enqueues an encrypted evidence file for secure transmission to the server.
     * Uses exponential backoff and strict network constraints.
     */
    public void enqueueUpload(String incidentId, EvidenceType type, String encryptedFilePath, String sha256Hash) {
        
        Data inputData = new Data.Builder()
                .putString(EvidenceUploadWorker.KEY_INCIDENT_ID, incidentId)
                .putString(EvidenceUploadWorker.KEY_EVIDENCE_TYPE, type.name())
                .putString(EvidenceUploadWorker.KEY_FILE_PATH, encryptedFilePath)
                .putString(EvidenceUploadWorker.KEY_SHA256_HASH, sha256Hash)
                .build();

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                // Require storage not to be low to ensure we can process streams safely
                .setRequiresStorageNotLow(true)
                .build();

        WorkRequest uploadWorkRequest = new OneTimeWorkRequest.Builder(EvidenceUploadWorker.class)
                .setInputData(inputData)
                .setConstraints(constraints)
                .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        WorkRequest.MIN_BACKOFF_MILLIS,
                        TimeUnit.MILLISECONDS
                )
                .addTag("EVIDENCE_UPLOAD_" + incidentId)
                .build();

        WorkManager.getInstance(context).enqueue(uploadWorkRequest);
    }
    
    /**
     * Cancels all pending uploads for a specific incident.
     */
    public void cancelUploads(String incidentId) {
        WorkManager.getInstance(context).cancelAllWorkByTag("EVIDENCE_UPLOAD_" + incidentId);
    }
}
