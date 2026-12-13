package com.vaultx.services;

import com.vaultx.config.AppConfig;
import com.vaultx.database.VaultRepository;
import com.vaultx.models.VaultConfig;
import com.vaultx.security.EncryptionService;
import com.vaultx.security.KeyDerivationService;
import com.vaultx.security.SecureRandomService;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

/**
 * Handles master password setup, vault unlocking via envelope encryption
 * (Argon2id KEK -> AES-256-GCM wrapped DEK), and secure key clearing on lock.
 */
public class AuthService {

    private final VaultRepository vaultRepository;
    private final KeyDerivationService keyDerivationService;
    private final EncryptionService encryptionService;
    private final SecureRandomService randomService;

    private byte[] activeDek;

    public AuthService(VaultRepository vaultRepository,
                       KeyDerivationService keyDerivationService,
                       EncryptionService encryptionService,
                       SecureRandomService randomService) {
        this.vaultRepository = vaultRepository;
        this.keyDerivationService = keyDerivationService;
        this.encryptionService = encryptionService;
        this.randomService = randomService;
    }

    public boolean isVaultInitialized() throws SQLException {
        return vaultRepository.vaultExists();
    }

    public boolean isUnlocked() {
        return activeDek != null;
    }

    /**
     * Initializes a brand-new vault with envelope encryption:
     * 1. Generate random 256-bit DEK and 128-bit salt.
     * 2. Derive KEK from masterPassword using Argon2id.
     * 3. Wrap (encrypt) DEK with KEK using AES-256-GCM.
     * 4. Persist VaultConfig (never the master password or raw KEK).
     */
    public void createVault(char[] masterPassword) throws SQLException {
        if (masterPassword == null || masterPassword.length == 0) {
            throw new IllegalArgumentException("Master password cannot be empty");
        }
        if (vaultRepository.vaultExists()) {
            throw new IllegalStateException("Vault already exists");
        }

        byte[] salt = randomService.generateSalt();
        byte[] dek = randomService.generateDek();
        byte[] kek = keyDerivationService.deriveKey(
                masterPassword,
                salt,
                AppConfig.KDF_ITERATIONS,
                AppConfig.KDF_MEMORY_KB,
                AppConfig.KDF_PARALLELISM,
                AppConfig.KEY_LENGTH_BYTES
        );

        try {
            EncryptionService.EncryptedPayload wrappedDek = encryptionService.encrypt(dek, kek);
            Instant now = Instant.now();
            VaultConfig config = new VaultConfig(
                    AppConfig.KDF_VERSION,
                    AppConfig.KDF_ALGORITHM,
                    salt,
                    AppConfig.KDF_ITERATIONS,
                    AppConfig.KDF_MEMORY_KB,
                    AppConfig.KDF_PARALLELISM,
                    wrappedDek.ciphertext(),
                    wrappedDek.nonce(),
                    now,
                    now
            );
            vaultRepository.saveVaultConfig(config);
            setActiveDek(dek);
        } finally {
            Arrays.fill(kek, (byte) 0);
            Arrays.fill(dek, (byte) 0);
        }
    }

    /**
     * Derives the KEK from the supplied master password and attempts to
     * authenticate and decrypt the stored DEK.
     *
     * @return true if authentication succeeded and the vault is now unlocked; false otherwise.
     */
    public boolean unlock(char[] masterPassword) throws SQLException {
        if (masterPassword == null || masterPassword.length == 0) {
            return false;
        }
        Optional<VaultConfig> optConfig = vaultRepository.loadVaultConfig();
        if (optConfig.isEmpty()) {
            throw new IllegalStateException("No vault configuration found");
        }

        VaultConfig config = optConfig.get();
        byte[] kek = keyDerivationService.deriveKey(masterPassword, config);
        try {
            byte[] dek = encryptionService.decrypt(config.getEncryptedDek(), config.getDekNonce(), kek);
            try {
                setActiveDek(dek);
                return true;
            } finally {
                Arrays.fill(dek, (byte) 0);
            }
        } catch (EncryptionService.VaultCryptoException e) {
            // Authentication tag mismatch -> wrong master password or tampered config
            return false;
        } finally {
            Arrays.fill(kek, (byte) 0);
        }
    }

    /**
     * Overwrites the in-memory DEK and marks the vault as locked.
     * Note: JVM garbage collection does not guarantee immediate erasure of all
     * historical heap copies, so minimizing lifetime is best-effort.
     */
    public void lock() {
        if (activeDek != null) {
            Arrays.fill(activeDek, (byte) 0);
            activeDek = null;
        }
    }

    public byte[] getActiveDek() {
        if (activeDek == null) {
            throw new IllegalStateException("Vault is locked");
        }
        return Arrays.copyOf(activeDek, activeDek.length);
    }

    private void setActiveDek(byte[] dek) {
        lock();
        this.activeDek = Arrays.copyOf(dek, dek.length);
    }
}
