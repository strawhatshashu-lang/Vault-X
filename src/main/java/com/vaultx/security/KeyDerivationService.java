package com.vaultx.security;

import com.vaultx.config.AppConfig;
import com.vaultx.models.VaultConfig;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Derives 256-bit Key-Encryption Keys (KEK) from the master password using Argon2id.
 * Uses Bouncy Castle's Argon2BytesGenerator with versioned parameters stored in VaultConfig.
 */
public class KeyDerivationService {

    /**
     * Derives a key using the parameters stored in the given {@link VaultConfig}.
     */
    public byte[] deriveKey(char[] masterPassword, VaultConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("VaultConfig must not be null");
        }
        return deriveKey(
                masterPassword,
                config.getSalt(),
                config.getIterations(),
                config.getMemoryKb(),
                config.getParallelism(),
                AppConfig.KEY_LENGTH_BYTES
        );
    }

    /**
     * Derives a cryptographic key using Argon2id (version 1.3).
     * Clears the temporary UTF-8 encoded password byte array before returning.
     */
    public byte[] deriveKey(char[] masterPassword, byte[] salt,
                            int iterations, int memoryKb, int parallelism,
                            int keyLengthBytes) {
        if (masterPassword == null || masterPassword.length == 0) {
            throw new IllegalArgumentException("Master password must not be empty");
        }
        if (salt == null || salt.length < 8) {
            throw new IllegalArgumentException("Salt must be at least 8 bytes");
        }

        byte[] passwordBytes = toUtf8Bytes(masterPassword);
        try {
            Argon2Parameters params = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                    .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                    .withSalt(salt)
                    .withIterations(iterations)
                    .withMemoryAsKB(memoryKb)
                    .withParallelism(parallelism)
                    .build();

            Argon2BytesGenerator generator = new Argon2BytesGenerator();
            generator.init(params);

            byte[] derivedKey = new byte[keyLengthBytes];
            generator.generateBytes(passwordBytes, derivedKey);
            return derivedKey;
        } finally {
            Arrays.fill(passwordBytes, (byte) 0);
        }
    }

    private byte[] toUtf8Bytes(char[] chars) {
        CharBuffer charBuffer = CharBuffer.wrap(chars);
        ByteBuffer byteBuffer = StandardCharsets.UTF_8.encode(charBuffer);
        byte[] bytes = new byte[byteBuffer.remaining()];
        byteBuffer.get(bytes);
        if (byteBuffer.hasArray()) {
            Arrays.fill(byteBuffer.array(), (byte) 0);
        }
        return bytes;
    }
}
