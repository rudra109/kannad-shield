package com.cybersafety.guardian.ieecs.domain;

/**
 * Represents a logical grouping of digital evidence collected during an incident.
 * Ensures the forensic binding between raw data, metadata, hashes, and the incident.
 */
public class EvidencePackage {
    private final String evidenceId;
    private final String incidentId;
    private final EvidenceType evidenceType;
    private final long collectedAtTimestamp;
    
    private String encryptedFilePath;
    private String sha256Hash;
    private boolean isProtected;

    public EvidencePackage(String evidenceId, String incidentId, EvidenceType evidenceType, long collectedAtTimestamp) {
        this.evidenceId = evidenceId;
        this.incidentId = incidentId;
        this.evidenceType = evidenceType;
        this.collectedAtTimestamp = collectedAtTimestamp;
        this.isProtected = false;
    }

    public void setProtectionDetails(String encryptedFilePath, String sha256Hash) {
        this.encryptedFilePath = encryptedFilePath;
        this.sha256Hash = sha256Hash;
        this.isProtected = true;
    }

    public String getEvidenceId() {
        return evidenceId;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public EvidenceType getEvidenceType() {
        return evidenceType;
    }

    public long getCollectedAtTimestamp() {
        return collectedAtTimestamp;
    }

    public String getEncryptedFilePath() {
        return encryptedFilePath;
    }

    public String getSha256Hash() {
        return sha256Hash;
    }

    public boolean isProtected() {
        return isProtected;
    }
}
