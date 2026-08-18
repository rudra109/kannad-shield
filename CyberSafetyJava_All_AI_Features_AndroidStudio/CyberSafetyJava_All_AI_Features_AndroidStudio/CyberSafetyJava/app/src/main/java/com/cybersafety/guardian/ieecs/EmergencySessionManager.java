package com.cybersafety.guardian.ieecs;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;
import com.cybersafety.guardian.ieecs.domain.Incident;
import com.cybersafety.guardian.ieecs.domain.IncidentState;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceCollector;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceHasher;
import com.cybersafety.guardian.ieecs.interfaces.IEvidenceStorage;

import com.cybersafety.guardian.ieecs.network.SecureUploadManager;

import java.io.File;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The core orchestration logic for the IEECS.
 * Manages simultaneous evidence collectors and routes their output to the secure pipeline.
 * Thread-safe implementation ensuring robust failure tolerance.
 */
public class EmergencySessionManager {

    private final IncidentLifecycleManager lifecycleManager;
    // Thread-safe list to prevent ConcurrentModificationException
    private final List<IEvidenceCollector> collectors;
    
    // Dependencies to be injected in future modules
    private IEvidenceStorage evidenceStorage;
    private IEvidenceHasher evidenceHasher;
    
    // Module 4 Queue Manager
    private SecureUploadManager secureUploadManager;

    // Single thread executor to serialize disk I/O and crypto operations
    private final ExecutorService cryptoExecutor = Executors.newSingleThreadExecutor();

    // Thread-safe state flag
    private final AtomicBoolean isSessionActive = new AtomicBoolean(false);

    public EmergencySessionManager(IncidentLifecycleManager lifecycleManager) {
        this.lifecycleManager = lifecycleManager;
        this.collectors = new CopyOnWriteArrayList<>();
    }

    /**
     * Registers a collector (e.g., Camera, GPS, Motion) to be managed by this session.
     */
    public void registerCollector(IEvidenceCollector collector) {
        this.collectors.add(collector);
    }

    /**
     * Injects the security and storage dependencies (to be implemented in Module 3).
     */
    public void setSecurityDependencies(IEvidenceStorage storage, IEvidenceHasher hasher) {
        this.evidenceStorage = storage;
        this.evidenceHasher = hasher;
    }
    
    /**
     * Injects the Module 4 Network Queue Manager.
     */
    public void setUploadManager(SecureUploadManager uploadManager) {
        this.secureUploadManager = uploadManager;
    }

    /**
     * Starts the emergency session, triggering all registered collectors simultaneously.
     */
    public void startSession(String userId, String deviceId, String incidentId) {
        if (!isSessionActive.compareAndSet(false, true)) return;

        Incident incident = lifecycleManager.createIncident(userId, deviceId, incidentId);
        lifecycleManager.transitionState(IncidentState.COLLECTING_EVIDENCE);
        
        for (IEvidenceCollector collector : collectors) {
            try {
                collector.setLiveCallback(new IEvidenceCollector.EvidenceCallback() {
                    @Override
                    public void onEvidenceReady(File file, EvidenceType type) {
                        new Thread(() -> processEvidence(file, type, incident.getIncidentId())).start();
                    }

                    @Override
                    public void onError(Exception e) {
                        e.printStackTrace();
                    }
                });
                collector.startCollecting(incident.getIncidentId());
            } catch (Exception e) {
                // Failure Tolerance: A failure in one collector does not crash the session.
                e.printStackTrace();
            }
        }
    }

    /**
     * Stops the session, halts all collectors, and transitions to the packaging phase asynchronously.
     */
    public void stopSession() {
        if (!isSessionActive.compareAndSet(true, false)) return;

        lifecycleManager.transitionState(IncidentState.PACKAGING_EVIDENCE);
        final Incident currentIncident = lifecycleManager.getCurrentIncident();

        for (IEvidenceCollector collector : collectors) {
            if (collector.isRunning()) {
                try {
                    collector.stopCollecting(new IEvidenceCollector.EvidenceCallback() {
                        @Override
                        public void onEvidenceReady(File file, EvidenceType type) {
                            new Thread(() -> processEvidence(file, type, currentIncident.getIncidentId())).start();
                        }

                        @Override
                        public void onError(Exception e) {
                            e.printStackTrace();
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Background pipeline: Hashes the raw file, encrypts it, and deletes the raw plaintext.
     */
    private void processEvidence(File rawFile, EvidenceType type, String incidentId) {
        if (evidenceStorage == null || evidenceHasher == null) return;
        
        lifecycleManager.transitionState(IncidentState.PROTECTING_EVIDENCE);
        
        try {
            // 1. Generate SHA-256 Hash of the raw file
            String hash = evidenceHasher.generateHash(rawFile);
            
            // 2. Encrypt the file via Android Keystore (AES-256)
            String encryptedPath = evidenceStorage.secureFile(rawFile, incidentId);
            
            // Note: SecureVaultStorage securely deletes the rawFile inside secureFile().
            
            // 3. (Module 4 Integration) Pass the secure details to the Upload Queue
            System.out.println("Evidence Protected: " + type.name() + " | Hash: " + hash + " | Path: " + encryptedPath);
            if (secureUploadManager != null) {
                secureUploadManager.enqueueUpload(incidentId, type, encryptedPath, hash);
                lifecycleManager.transitionState(IncidentState.QUEUED_FOR_UPLOAD);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Cleans up resources.
     */
    public void destroy() {
        // No longer needed as we use transient threads for processing.
    }
}
