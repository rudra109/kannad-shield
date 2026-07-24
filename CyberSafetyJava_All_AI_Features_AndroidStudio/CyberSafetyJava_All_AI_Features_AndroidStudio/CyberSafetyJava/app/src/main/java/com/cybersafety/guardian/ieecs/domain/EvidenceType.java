package com.cybersafety.guardian.ieecs.domain;

/**
 * Defines the types of evidence that can be collected during an emergency incident.
 */
public enum EvidenceType {
    VIDEO_WITH_AUDIO,
    AUDIO_ONLY,
    LOCATION_HISTORY,
    MOTION_TELEMETRY,
    DEVICE_METADATA,
    NETWORK_STATE,
    BATTERY_STATE,
    INCIDENT_LOG
}
