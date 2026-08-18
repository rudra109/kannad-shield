package com.cybersafety.guardian.ieecs.interfaces;

import com.cybersafety.guardian.ieecs.domain.EvidenceType;
import java.io.File;

/**
 * Interface defining the contract for any component that collects evidence.
 * Must operate asynchronously to prevent main thread blocking during IO operations.
 */
public interface IEvidenceCollector {
    
    /**
     * Callback interface for asynchronous evidence finalization.
     */
    interface EvidenceCallback {
        void onEvidenceReady(File file, EvidenceType type);
        void onError(Exception e);
    }

    /**
     * Sets a callback for continuous live streaming of evidence chunks.
     * Default implementation does nothing to maintain backward compatibility.
     */
    default void setLiveCallback(EvidenceCallback callback) {}

    /**
     * Initializes the collector and begins collecting evidence.
     * @param incidentId The ID of the current incident.
     */
    void startCollecting(String incidentId);

    /**
     * Stops collecting evidence and asynchronously returns the output via callback.
     * 
     * @param callback The callback to receive the raw, unencrypted file.
     */
    void stopCollecting(EvidenceCallback callback);

    /**
     * Returns the type of evidence this collector generates.
     */
    EvidenceType getEvidenceType();
    
    /**
     * Checks if the collector is currently actively running.
     */
    boolean isRunning();
}
