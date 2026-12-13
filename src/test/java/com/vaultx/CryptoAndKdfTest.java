package com.vaultx;

import com.vaultx.security.EncryptionService;
import com.vaultx.security.KeyDerivationService;
import com.vaultx.security.SecureRandomService;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CryptoAndKdfTest {

    private final SecureRandomService randomService = new SecureRandomService();
    private final EncryptionService encryptionService = new EncryptionService(randomService);
    private final KeyDerivationService kdfService = new KeyDerivationService();

    @Test
    void encryptsAndDecryptsRoundTrip() {
        byte[] key = randomService.generateDek();
        String secret = "dummy-test-secret-value-42";

        EncryptionService.EncryptedPayload payload = encryptionService.encryptString(secret, key);
        String decrypted = encryptionService.decryptString(payload.ciphertext(), payload.nonce(), key);

        assertEquals(secret, decrypted);
    }

    @Test
    void rejectsIncorrectEncryptionKey() {
        byte[] correctKey = randomService.generateDek();
        byte[] wrongKey = randomService.generateDek();

        EncryptionService.EncryptedPayload payload =
                encryptionService.encryptString("dummy-secret", correctKey);

        assertThrows(EncryptionService.VaultCryptoException.class, () ->
                encryptionService.decryptString(payload.ciphertext(), payload.nonce(), wrongKey));
    }

    @Test
    void rejectsTamperedCiphertext() {
        byte[] key = randomService.generateDek();
        EncryptionService.EncryptedPayload payload =
                encryptionService.encryptString("dummy-secret-integrity-check", key);

        byte[] tampered = payload.ciphertext().clone();
        tampered[0] ^= (byte) 0xFF;

        assertThrows(EncryptionService.VaultCryptoException.class, () ->
                encryptionService.decryptString(tampered, payload.nonce(), key));
    }

    @Test
    void generatesUniqueNoncesAcrossEncryptions() {
        byte[] key = randomService.generateDek();
        Set<ByteBuffer> nonces = new HashSet<>();

        for (int i = 0; i < 500; i++) {
            EncryptionService.EncryptedPayload payload = encryptionService.encryptString("dummy", key);
            assertEquals(12, payload.nonce().length);
            assertTrue(nonces.add(ByteBuffer.wrap(payload.nonce())), "Nonce collision detected");
        }
    }

    @Test
    void argon2idDerivesDeterministicKeysAndRespondsToSalt() {
        char[] password = "dummy-master-password-test".toCharArray();
        byte[] salt1 = randomService.generateSalt();
        byte[] salt2 = randomService.generateSalt();

        byte[] k1a = kdfService.deriveKey(password, salt1, 2, 16384, 1, 32);
        byte[] k1b = kdfService.deriveKey(password, salt1, 2, 16384, 1, 32);
        byte[] k2 = kdfService.deriveKey(password, salt2, 2, 16384, 1, 32);

        assertArrayEquals(k1a, k1b);
        assertFalse(java.util.Arrays.equals(k1a, k2));
    }
}
