package com.cybersafety.guardian.ieecs.domain;

/**
 * Represents the lifecycle state of an emergency incident.
 */
public enum IncidentState {
    CREATED,
    COLLECTING_EVIDENCE,
    PACKAGING_EVIDENCE,
    PROTECTING_EVIDENCE, // Hashing & Encryption phase
    QUEUED_FOR_UPLOAD,
    UPLOADING,
    UPLOAD_CONFIRMED,
    LOCAL_CLEANUP_COMPLETE,
    CLOSED,
    ERROR
}
