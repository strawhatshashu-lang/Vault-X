package com.vaultx.security;

import com.vaultx.config.AppConfig;

import java.security.SecureRandom;

/**
 * Provides cryptographically strong random bytes and unbiased integer selection
 * backed by {@link SecureRandom}.
 */
public class SecureRandomService {

    private final SecureRandom secureRandom;

    public SecureRandomService() {
        this.secureRandom = new SecureRandom();
    }

    public byte[] generateBytes(int length) {
        if (length <= 0) {
            throw new IllegalArgumentException("Length must be positive");
        }
        byte[] bytes = new byte[length];
        secureRandom.nextBytes(bytes);
        return bytes;
    }

    public byte[] generateSalt() {
        return generateBytes(AppConfig.KDF_SALT_BYTES);
    }

    public byte[] generateNonce() {
        return generateBytes(AppConfig.GCM_NONCE_BYTES);
    }

    public byte[] generateDek() {
        return generateBytes(AppConfig.KEY_LENGTH_BYTES);
    }

    /**
     * Returns a uniformly distributed integer in [0, bound) without modulo bias
     * using explicit rejection sampling.
     */
    public int nextIntUnbiased(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("Bound must be positive");
        }
        // Standard rejection sampling over 31-bit non-negative integers
        int threshold = Integer.MAX_VALUE - (Integer.MAX_VALUE % bound);
        int candidate;
        do {
            candidate = secureRandom.nextInt() & Integer.MAX_VALUE;
        } while (candidate >= threshold);
        return candidate % bound;
    }
}
