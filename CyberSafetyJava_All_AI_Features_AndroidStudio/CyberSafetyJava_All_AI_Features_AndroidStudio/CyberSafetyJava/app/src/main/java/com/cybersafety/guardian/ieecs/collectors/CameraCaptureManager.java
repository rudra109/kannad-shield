package com.cybersafety.guardian.ieecs.collectors;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.PendingRecording;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceCollector;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Orchestrates the simultaneous capture of Video and Audio into a single synchronized MP4.
 * Implements intelligent camera fallback (Back -> Front -> Audio Only) ensuring
 * failure tolerance as mandated by the IEECS architecture.
 */
public class CameraCaptureManager implements IEvidenceCollector {

    private static final String TAG = "CameraCaptureManager";
    private final Context context;
    private final LifecycleOwner lifecycleOwner;
    
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private String currentIncidentId;
    private File outputFile;
    private EvidenceCallback evidenceCallback;
    private EvidenceCallback liveCallback;
    private EvidenceType currentEvidenceType = EvidenceType.VIDEO_WITH_AUDIO;

    // Sequential Camera Recording State
    private final java.util.List<File> completedEvidence = new java.util.concurrent.CopyOnWriteArrayList<>();
    private boolean isUsingBackCamera = true;
    private int cycleCount = 0;
    private final android.os.Handler cameraSwitchHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable cameraSwitchRunnable = this::triggerCameraSwap;

    // CameraX components
    private VideoCapture<Recorder> videoCapture;
    private Recording activeRecording;
    private ProcessCameraProvider cameraProvider;

    // Fallback Audio component
    private MediaRecorder fallbackAudioRecorder;
    private boolean isAudioFallbackActive = false;

    public CameraCaptureManager(Context context, LifecycleOwner lifecycleOwner) {
        this.context = context.getApplicationContext();
        this.lifecycleOwner = lifecycleOwner;
    }

    @Override
    public void setLiveCallback(EvidenceCallback callback) {
        this.liveCallback = callback;
    }

    @Override
    public void startCollecting(String incidentId) {
        if (!isRunning.compareAndSet(false, true)) return;
        this.currentIncidentId = incidentId;
        this.isUsingBackCamera = true;
        this.cycleCount = 0;
        this.completedEvidence.clear();
        
        // Start alternating cycle with Back Camera
        initializeCameraX(CameraSelector.DEFAULT_BACK_CAMERA);
    }

    private void triggerCameraSwap() {
        if (activeRecording != null) {
            Log.i(TAG, "5 seconds elapsed. Swapping cameras.");
            // Stopping triggers Finalize, which swaps to the other camera
            activeRecording.stop();
        }
    }

    private void initializeCameraX(CameraSelector targetSelector) {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(context);
        Executor mainExecutor = ContextCompat.getMainExecutor(context);

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                bindCameraUseCases(targetSelector);
            } catch (ExecutionException | InterruptedException e) {
                startAudioOnlyFallback();
            }
        }, mainExecutor);
    }

    @SuppressLint("MissingPermission")
    private void bindCameraUseCases(CameraSelector cameraSelector) {
        if (evidenceCallback != null) return; // Session is already stopping, abort binding

        try {
            cameraProvider.unbindAll();

            Recorder recorder = new Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.LOWEST)) // Reduced to prevent 4MB payload limits during testing
                    .build();
            videoCapture = VideoCapture.withOutput(recorder);

            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, videoCapture);
            
            startRecording();
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to bind camera: " + cameraSelector, e);
            if (cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA) {
                // Priority 2: Front failed, try Back
                Log.w(TAG, "Front camera failed. Falling back to Back Camera.");
                initializeCameraX(CameraSelector.DEFAULT_BACK_CAMERA);
            } else {
                // Priority 3: Both cameras failed, fallback to Audio Only
                Log.e(TAG, "Both cameras failed. Falling back to Audio-Only Mode.");
                startAudioOnlyFallback();
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void startRecording() {
        if (evidenceCallback != null) return; // Abort if session is stopping

        outputFile = new File(context.getCacheDir(), "video_" + cycleCount + "_" + (isUsingBackCamera ? "back_" : "front_") + currentIncidentId + ".mp4");
        FileOutputOptions fileOutputOptions = new FileOutputOptions.Builder(outputFile).build();

        // Always schedule a swap in 5 seconds
        cameraSwitchHandler.postDelayed(cameraSwitchRunnable, 5000);

        PendingRecording pendingRecording = videoCapture.getOutput()
                .prepareRecording(context, fileOutputOptions);

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pendingRecording.withAudioEnabled();
        } else {
            Log.w(TAG, "RECORD_AUDIO permission not granted. Recording video without audio.");
        }

        activeRecording = pendingRecording
                .start(ContextCompat.getMainExecutor(context), videoRecordEvent -> {
                    if (videoRecordEvent instanceof VideoRecordEvent.Finalize) {
                        VideoRecordEvent.Finalize finalizeEvent = (VideoRecordEvent.Finalize) videoRecordEvent;
                        if (!finalizeEvent.hasError()) {
                            // TEMPORARY TESTING: Copy to gallery so user can see it
                            copyToGallery(outputFile, true);
                            
                            if (evidenceCallback == null) {
                                // Session is STILL active. That means this stop was triggered by our 5s swap timer 
                                cycleCount++;
                                isUsingBackCamera = !isUsingBackCamera;
                                if (cameraProvider != null) cameraProvider.unbindAll();
                                initializeCameraX(isUsingBackCamera ? CameraSelector.DEFAULT_BACK_CAMERA : CameraSelector.DEFAULT_FRONT_CAMERA);
                                
                                // Stream it live!
                                if (liveCallback != null) {
                                    liveCallback.onEvidenceReady(outputFile, EvidenceType.VIDEO_WITH_AUDIO);
                                } else {
                                    completedEvidence.add(outputFile);
                                }
                            } else {
                                // Session is OFFICIALLY stopping. Deliver all completed videos.
                                completedEvidence.add(outputFile);
                                for (File evidenceFile : completedEvidence) {
                                    evidenceCallback.onEvidenceReady(evidenceFile, EvidenceType.VIDEO_WITH_AUDIO);
                                }
                            }
                        } else {
                            if (evidenceCallback != null) {
                                evidenceCallback.onError(new Exception("Video finalization error: " + finalizeEvent.getError()));
                            } else {
                                // Error during active session. Fallback to audio.
                                startAudioOnlyFallback();
                            }
                        }
                    }
                });
    }

    private void copyToGallery(java.io.File file, boolean isVideo) {
        try {
            android.content.ContentValues values = new android.content.ContentValues();
            values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, file.getName());
            values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, isVideo ? "video/mp4" : "audio/mp4");
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, isVideo ? android.os.Environment.DIRECTORY_DCIM + "/Camera" : android.os.Environment.DIRECTORY_MUSIC);
                values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1);
            }
            android.net.Uri collection = isVideo ? android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI : android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            android.net.Uri uri = context.getContentResolver().insert(collection, values);
            if (uri != null) {
                try (java.io.InputStream in = new java.io.FileInputStream(file);
                     java.io.OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) { out.write(buffer, 0, bytesRead); }
                }
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    values.clear();
                    values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0);
                    context.getContentResolver().update(uri, values, null, null);
                }
            }
        } catch (Exception e) { Log.e(TAG, "Gallery copy failed", e); }
    }

    @SuppressLint("MissingPermission")
    private void startAudioOnlyFallback() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Cannot start audio fallback: RECORD_AUDIO permission not granted.");
            return;
        }
        isAudioFallbackActive = true;
        currentEvidenceType = EvidenceType.AUDIO_ONLY;
        outputFile = new File(context.getCacheDir(), "audio_" + currentIncidentId + ".m4a");
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            fallbackAudioRecorder = new MediaRecorder(context);
        } else {
            fallbackAudioRecorder = new MediaRecorder();
        }
        
        try {
            fallbackAudioRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            fallbackAudioRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            fallbackAudioRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            fallbackAudioRecorder.setOutputFile(outputFile.getAbsolutePath());
            
            fallbackAudioRecorder.prepare();
            fallbackAudioRecorder.start();
        } catch (Exception e) {
            Log.e(TAG, "Complete hardware failure. Audio fallback failed.", e);
        }
    }

    @Override
    public void stopCollecting(EvidenceCallback callback) {
        if (!isRunning.compareAndSet(true, false)) return;
        this.evidenceCallback = callback;
        cameraSwitchHandler.removeCallbacks(cameraSwitchRunnable);

        if (isAudioFallbackActive && fallbackAudioRecorder != null) {
            try {
                fallbackAudioRecorder.stop();
                fallbackAudioRecorder.release();
                
                // TEMPORARY TESTING: Copy audio to gallery/music so user can see it
                copyToGallery(outputFile, false);
                
                callback.onEvidenceReady(outputFile, EvidenceType.AUDIO_ONLY);
            } catch (Exception e) {
                callback.onError(e);
            }
        } else if (activeRecording != null) {
            // This triggers VideoRecordEvent.Finalize asynchronously, which handles the callback
            activeRecording.stop();
            if (cameraProvider != null) {
                cameraProvider.unbindAll();
            }
        } else if (!completedEvidence.isEmpty()) {
            // Failsafe: if we stopped mid-switch but have completed evidence
            for (File evidenceFile : completedEvidence) {
                callback.onEvidenceReady(evidenceFile, EvidenceType.VIDEO_WITH_AUDIO);
            }
        }
    }

    @Override
    public EvidenceType getEvidenceType() {
        return currentEvidenceType;
    }

    @Override
    public boolean isRunning() {
        return isRunning.get();
    }
}
