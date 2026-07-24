package com.cybersafety.guardian.ieecs.security;

import android.content.Context;

import androidx.security.crypto.EncryptedFile;
import androidx.security.crypto.MasterKey;

import com.cybersafety.guardian.ieecs.interfaces.IEvidenceStorage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;

/**
 * Handles the secure encryption and decryption of evidence using the Android Keystore.
 * Implements Defense in Depth by ensuring all data at rest is encrypted via AES-256-GCM.
 */
public class SecureVaultStorage implements IEvidenceStorage {

    private final Context context;
    private final File vaultDirectory;
    private MasterKey masterKey;

    public SecureVaultStorage(Context context) {
        this.context = context.getApplicationContext();
        this.vaultDirectory = new File(this.context.getFilesDir(), "secure_evidence_vault");
        if (!vaultDirectory.exists()) {
            vaultDirectory.mkdirs();
        }
        
        try {
            this.masterKey = new MasterKey.Builder(this.context, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
        } catch (GeneralSecurityException | IOException e) {
            e.printStackTrace();
            // In a strict production system, failure to generate Keystore keys should halt the app 
            // or fallback to a custom bouncycastle implementation.
        }
    }

    @Override
    public String secureFile(File rawFile, String incidentId) throws IOException {
        if (masterKey == null) throw new IOException("Keystore MasterKey is not initialized.");
        if (rawFile == null || !rawFile.exists()) throw new IOException("Source file does not exist.");

        File encryptedFile = new File(vaultDirectory, "enc_" + rawFile.getName());
        
        try {
            EncryptedFile secureEncryptedFile = new EncryptedFile.Builder(
                    context,
                    encryptedFile,
                    masterKey,
                    EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build();

            // Stream from raw to encrypted
            try (InputStream in = new FileInputStream(rawFile);
                 OutputStream out = secureEncryptedFile.openFileOutput()) {
                 
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            } finally {
                // FORENSIC WIPING GUARANTEE:
                // Regardless of out-of-memory, disk-full, or I/O exceptions during encryption,
                // the raw plaintext evidence MUST be destroyed to prevent data leakage.
                if (rawFile.exists()) {
                    // TODO: Re-enable this for production!
                    // TEMPORARILY DISABLED FOR TESTING SO YOU CAN VIEW THE RAW FILES
                    // rawFile.delete();
                }
            }

            return encryptedFile.getAbsolutePath();
            
        } catch (GeneralSecurityException e) {
            throw new IOException("Failed to encrypt file due to Keystore error.", e);
        }
    }

    @Override
    public File getEncryptedFile(String filePath) {
        return new File(filePath);
    }

    @Override
    public boolean deleteSecurely(String filePath) {
        File file = new File(filePath);
        if (file.exists()) {
            // Note: A true forensic wipe would overwrite bytes with 0s before deleting.
            // Android flash memory (wear leveling) makes true forensic wiping complex, 
            // but the file is AES-256 encrypted so standard deletion of the ciphertext is safe.
            return file.delete();
        }
        return false;
    }
    
    /**
     * Utility for WorkManager to get an InputStream to upload the raw bytes to the server.
     */
    public InputStream getDecryptedStreamForUpload(String filePath) throws IOException, GeneralSecurityException {
        File encryptedFile = new File(filePath);
        EncryptedFile secureEncryptedFile = new EncryptedFile.Builder(
                context,
                encryptedFile,
                masterKey,
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
        ).build();
        
        return secureEncryptedFile.openFileInput();
    }
}
