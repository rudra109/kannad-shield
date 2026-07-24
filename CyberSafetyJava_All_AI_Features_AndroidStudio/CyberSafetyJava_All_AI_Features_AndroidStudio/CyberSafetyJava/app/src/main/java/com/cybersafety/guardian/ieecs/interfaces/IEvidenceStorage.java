package com.cybersafety.guardian.ieecs.interfaces;

import java.io.File;
import java.io.IOException;

/**
 * Defines the contract for securely storing evidence packages locally.
 * Module 3 will implement this using Android Keystore and AES-256.
 */
public interface IEvidenceStorage {

    /**
     * Secures a raw file by encrypting it and moving it to the secure vault.
     * 
     * @param rawFile The plain, unencrypted file.
     * @param incidentId The associated incident ID.
     * @return The absolute path to the newly encrypted file in the secure vault.
     * @throws IOException If storage or encryption fails.
     */
    String secureFile(File rawFile, String incidentId) throws IOException;

    /**
     * Retrieves the encrypted file for uploading.
     */
    File getEncryptedFile(String filePath);

    /**
     * Forensically deletes the encrypted file after a successful upload confirmation.
     */
    boolean deleteSecurely(String filePath);
}
