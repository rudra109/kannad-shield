package com.cybersafety.guardian.ieecs.interfaces;

import java.io.File;
import java.io.IOException;

/**
 * Defines the contract for cryptographic hashing of evidence.
 * Essential for maintaining Chain of Custody and Tamper Detection.
 */
public interface IEvidenceHasher {

    /**
     * Calculates the cryptographic hash of a file.
     * 
     * @param file The file to hash.
     * @return The hexadecimal string representation of the hash (e.g., SHA-256).
     * @throws IOException If the file cannot be read.
     */
    String generateHash(File file) throws IOException;
    
    /**
     * Returns the name of the algorithm used (e.g., "SHA-256").
     */
    String getAlgorithmName();
}
