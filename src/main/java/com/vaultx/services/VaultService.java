package com.vaultx.services;

import com.vaultx.database.CredentialRepository;
import com.vaultx.models.Credential;
import com.vaultx.models.VaultEntry;
import com.vaultx.security.EncryptionService;
import com.vaultx.utils.ValidationUtils;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Business logic for encrypting, decrypting, validating, and managing vault credentials.
 */
public class VaultService {

    private final AuthService authService;
    private final CredentialRepository credentialRepository;
    private final EncryptionService encryptionService;

    public VaultService(AuthService authService,
                        CredentialRepository credentialRepository,
                        EncryptionService encryptionService) {
        this.authService = authService;
        this.credentialRepository = credentialRepository;
        this.encryptionService = encryptionService;
    }

    public List<Credential> getAllCredentials() throws SQLException {
        byte[] dek = authService.getActiveDek();
        try {
            List<VaultEntry> entries = credentialRepository.findAll();
            List<Credential> result = new ArrayList<>(entries.size());
            for (VaultEntry entry : entries) {
                result.add(decryptEntry(entry, dek));
            }
            return result;
        } finally {
            Arrays.fill(dek, (byte) 0);
        }
    }

    public Credential addCredential(Credential credential) throws SQLException {
        char[] pwd = credential.getPassword();
        try {
            Optional<String> validationError = ValidationUtils.validateCredential(
                    credential.getSiteName(), credential.getSiteUrl(), credential.getUsername(), pwd);
            if (validationError.isPresent()) {
                throw new IllegalArgumentException(validationError.get());
            }

            List<Credential> existing = getAllCredentials();
            try {
                for (Credential item : existing) {
                    if (item.getSiteName().equalsIgnoreCase(credential.getSiteName().trim())
                            && item.getUsername().equalsIgnoreCase(credential.getUsername().trim())) {
                        throw new IllegalArgumentException(
                                "A credential for \"" + credential.getSiteName().trim()
                                        + "\" with username \"" + credential.getUsername().trim() + "\" already exists.");
                    }
                }
            } finally {
                clearCredentialsInMemory(existing);
            }

            Instant now = Instant.now();
            credential.setCreatedAt(now);
            credential.setUpdatedAt(now);

            byte[] dek = authService.getActiveDek();
            try {
                VaultEntry entry = encryptCredential(credential, dek);
                VaultEntry saved = credentialRepository.insert(entry);
                credential.setId(saved.getId());
                return credential;
            } finally {
                Arrays.fill(dek, (byte) 0);
            }
        } finally {
            Arrays.fill(pwd, '\0');
        }
    }

    public Credential updateCredential(Credential credential) throws SQLException {
        if (credential.getId() <= 0) {
            throw new IllegalArgumentException("Credential ID must be valid for update");
        }
        char[] pwd = credential.getPassword();
        try {
            Optional<String> validationError = ValidationUtils.validateCredential(
                    credential.getSiteName(), credential.getSiteUrl(), credential.getUsername(), pwd);
            if (validationError.isPresent()) {
                throw new IllegalArgumentException(validationError.get());
            }

            credential.setUpdatedAt(Instant.now());
            byte[] dek = authService.getActiveDek();
            try {
                VaultEntry entry = encryptCredential(credential, dek);
                entry.setId(credential.getId());
                credentialRepository.update(entry);
                return credential;
            } finally {
                Arrays.fill(dek, (byte) 0);
            }
        } finally {
            Arrays.fill(pwd, '\0');
        }
    }

    public void deleteCredential(long id) throws SQLException {
        if (!authService.isUnlocked()) {
            throw new IllegalStateException("Vault is locked");
        }
        credentialRepository.deleteById(id);
    }

    public void clearCredentialsInMemory(List<Credential> credentials) {
        if (credentials == null) {
            return;
        }
        for (Credential c : credentials) {
            c.clearPassword();
        }
    }

    private VaultEntry encryptCredential(Credential cred, byte[] dek) {
        VaultEntry entry = new VaultEntry();
        EncryptionService.EncryptedPayload siteName = encryptionService.encryptString(safeTrim(cred.getSiteName()), dek);
        EncryptionService.EncryptedPayload siteUrl = encryptionService.encryptString(safeTrim(cred.getSiteUrl()), dek);
        EncryptionService.EncryptedPayload username = encryptionService.encryptString(safeTrim(cred.getUsername()), dek);
        char[] pwd = cred.getPassword();
        EncryptionService.EncryptedPayload password;
        try {
            password = encryptionService.encryptChars(pwd, dek);
        } finally {
            Arrays.fill(pwd, '\0');
        }
        EncryptionService.EncryptedPayload notes = encryptionService.encryptString(cred.getNotes() != null ? cred.getNotes() : "", dek);
        EncryptionService.EncryptedPayload category = encryptionService.encryptString(cred.getCategory(), dek);

        entry.setSiteNameEnc(siteName.ciphertext());
        entry.setSiteNameNonce(siteName.nonce());
        entry.setSiteUrlEnc(siteUrl.ciphertext());
        entry.setSiteUrlNonce(siteUrl.nonce());
        entry.setUsernameEnc(username.ciphertext());
        entry.setUsernameNonce(username.nonce());
        entry.setPasswordEnc(password.ciphertext());
        entry.setPasswordNonce(password.nonce());
        entry.setNotesEnc(notes.ciphertext());
        entry.setNotesNonce(notes.nonce());
        entry.setCategoryEnc(category.ciphertext());
        entry.setCategoryNonce(category.nonce());
        entry.setCreatedAt(cred.getCreatedAt() != null ? cred.getCreatedAt() : Instant.now());
        entry.setUpdatedAt(cred.getUpdatedAt() != null ? cred.getUpdatedAt() : Instant.now());
        return entry;
    }

    private Credential decryptEntry(VaultEntry entry, byte[] dek) {
        String siteName = encryptionService.decryptString(entry.getSiteNameEnc(), entry.getSiteNameNonce(), dek);
        String siteUrl = encryptionService.decryptString(entry.getSiteUrlEnc(), entry.getSiteUrlNonce(), dek);
        String username = encryptionService.decryptString(entry.getUsernameEnc(), entry.getUsernameNonce(), dek);
        char[] password = encryptionService.decryptChars(entry.getPasswordEnc(), entry.getPasswordNonce(), dek);
        String notes = encryptionService.decryptString(entry.getNotesEnc(), entry.getNotesNonce(), dek);
        String category = encryptionService.decryptString(entry.getCategoryEnc(), entry.getCategoryNonce(), dek);
        try {
            return new Credential(
                    entry.getId(),
                    siteName,
                    siteUrl,
                    username,
                    password,
                    notes,
                    category,
                    entry.getCreatedAt(),
                    entry.getUpdatedAt()
            );
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
