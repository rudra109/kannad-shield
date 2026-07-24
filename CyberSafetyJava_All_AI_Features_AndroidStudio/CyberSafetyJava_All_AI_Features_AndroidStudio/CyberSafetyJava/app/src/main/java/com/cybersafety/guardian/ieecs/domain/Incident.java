package com.cybersafety.guardian.ieecs.domain;

/**
 * Represents a single emergency event triggered by the user.
 * It tracks the overall state and timeline of the emergency response.
 */
public class Incident {
    private final String incidentId;
    private final String userId;
    private final String deviceId;
    private final long createdAtTimestamp;
    private IncidentState currentState;

    public Incident(String incidentId, String userId, String deviceId, long createdAtTimestamp) {
        this.incidentId = incidentId;
        this.userId = userId;
        this.deviceId = deviceId;
        this.createdAtTimestamp = createdAtTimestamp;
        this.currentState = IncidentState.CREATED;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public String getUserId() {
        return userId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public long getCreatedAtTimestamp() {
        return createdAtTimestamp;
    }

    public IncidentState getCurrentState() {
        return currentState;
    }

    public void updateState(IncidentState newState) {
        // In a real implementation, we would validate state transitions here
        // to ensure the Chain of Custody logic isn't violated.
        this.currentState = newState;
    }
}
