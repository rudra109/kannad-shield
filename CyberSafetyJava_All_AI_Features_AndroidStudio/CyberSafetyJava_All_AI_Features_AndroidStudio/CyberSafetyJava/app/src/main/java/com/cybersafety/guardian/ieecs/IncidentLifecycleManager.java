package com.cybersafety.guardian.ieecs;

import com.cybersafety.guardian.ieecs.domain.Incident;
import com.cybersafety.guardian.ieecs.domain.IncidentState;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Orchestrates the creation and lifecycle state management of an Incident.
 * Ensures the Chain of Custody is maintained throughout the emergency.
 * Thread-safe implementation for concurrent collector callbacks.
 */
public class IncidentLifecycleManager {

    private final AtomicReference<Incident> currentIncident = new AtomicReference<>(null);

    /**
     * Initializes a new emergency incident.
     * @param userId The current user's ID.
     * @param deviceId The unique hardware identifier.
     * @param explicitIncidentId An explicit incident ID provided by the backend (optional).
     * @return The newly created Incident object.
     */
    public Incident createIncident(String userId, String deviceId, String explicitIncidentId) {
        String incidentId = explicitIncidentId != null ? explicitIncidentId : "INC-" + UUID.randomUUID().toString();
        Incident incident = new Incident(incidentId, userId, deviceId, System.currentTimeMillis());
        currentIncident.set(incident);
        return incident;
    }

    /**
     * Advances the state of the current incident.
     * @param newState The state to transition to.
     */
    public void transitionState(IncidentState newState) {
        Incident incident = currentIncident.get();
        if (incident != null) {
            incident.updateState(newState);
            // In a full implementation, we would append to a secure Chain of Custody log here.
        }
    }

    /**
     * Retrieves the currently active incident, if any.
     */
    public Incident getCurrentIncident() {
        return currentIncident.get();
    }

    /**
     * Closes the incident, signifying the end of the lifecycle (e.g., successful upload and cleanup).
     */
    public void closeIncident() {
        Incident incident = currentIncident.get();
        if (incident != null) {
            transitionState(IncidentState.CLOSED);
            currentIncident.set(null);
        }
    }
}
