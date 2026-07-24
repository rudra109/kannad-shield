package com.cybersafety.guardian.ieecs.security;

import com.cybersafety.guardian.ieecs.interfaces.IEvidenceHasher;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Calculates cryptographic hashes of evidence files to ensure digital forensics integrity.
 * Uses SHA-256 to guarantee that evidence has not been tampered with prior to upload.
 */
public class EvidenceHasher implements IEvidenceHasher {

    private static final String ALGORITHM = "SHA-256";
    private static final int BUFFER_SIZE = 8192; // 8KB buffer for memory efficiency

    @Override
    public String generateHash(File file) throws IOException {
        if (file == null || !file.exists()) {
            throw new IOException("File not found for hashing.");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            return bytesToHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Device does not support SHA-256", e);
        }
    }

    @Override
    public String getAlgorithmName() {
        return ALGORITHM;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }
}
