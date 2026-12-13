package com.vaultx.security;

import com.vaultx.config.AppConfig;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

/**
 * Authenticated encryption and decryption using AES-256-GCM.
 * Generates a fresh 96-bit random nonce for every encryption operation
 * and rejects any tampered ciphertext or mismatched key via GCM authentication tags.
 */
public class EncryptionService {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private final SecureRandomService randomService;

    public EncryptionService(SecureRandomService randomService) {
        this.randomService = randomService;
    }

    public record EncryptedPayload(byte[] ciphertext, byte[] nonce) {
    }

    public static class VaultCryptoException extends RuntimeException {
        public VaultCryptoException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public EncryptedPayload encrypt(byte[] plaintext, byte[] keyBytes) {
        validateKey(keyBytes);
        byte[] input = plaintext != null ? plaintext : new byte[0];
        byte[] nonce = randomService.generateNonce();
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(AppConfig.GCM_TAG_BITS, nonce);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);
            byte[] ciphertext = cipher.doFinal(input);
            return new EncryptedPayload(ciphertext, nonce);
        } catch (GeneralSecurityException e) {
            throw new VaultCryptoException("AES-256-GCM encryption failed", e);
        }
    }

    public byte[] decrypt(byte[] ciphertext, byte[] nonce, byte[] keyBytes) {
        validateKey(keyBytes);
        if (ciphertext == null || nonce == null || nonce.length != AppConfig.GCM_NONCE_BYTES) {
            throw new VaultCryptoException("Invalid ciphertext or nonce length", null);
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(AppConfig.GCM_TAG_BITS, nonce);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);
            return cipher.doFinal(ciphertext);
        } catch (AEADBadTagException e) {
            throw new VaultCryptoException("Authentication failed: wrong key or tampered data", e);
        } catch (GeneralSecurityException e) {
            throw new VaultCryptoException("AES-256-GCM decryption failed", e);
        }
    }

    public EncryptedPayload encryptString(String plaintext, byte[] keyBytes) {
        byte[] bytes = plaintext != null ? plaintext.getBytes(StandardCharsets.UTF_8) : new byte[0];
        try {
            return encrypt(bytes, keyBytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    public String decryptString(byte[] ciphertext, byte[] nonce, byte[] keyBytes) {
        byte[] plain = decrypt(ciphertext, nonce, keyBytes);
        try {
            return new String(plain, StandardCharsets.UTF_8);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    public EncryptedPayload encryptChars(char[] plaintext, byte[] keyBytes) {
        char[] safe = plaintext != null ? plaintext : new char[0];
        CharBuffer charBuffer = CharBuffer.wrap(safe);
        ByteBuffer byteBuffer = StandardCharsets.UTF_8.encode(charBuffer);
        byte[] bytes = new byte[byteBuffer.remaining()];
        byteBuffer.get(bytes);
        if (byteBuffer.hasArray()) {
            Arrays.fill(byteBuffer.array(), (byte) 0);
        }
        try {
            return encrypt(bytes, keyBytes);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    public char[] decryptChars(byte[] ciphertext, byte[] nonce, byte[] keyBytes) {
        byte[] plain = decrypt(ciphertext, nonce, keyBytes);
        ByteBuffer byteBuffer = ByteBuffer.wrap(plain);
        CharBuffer charBuffer = StandardCharsets.UTF_8.decode(byteBuffer);
        char[] chars = new char[charBuffer.remaining()];
        charBuffer.get(chars);
        Arrays.fill(plain, (byte) 0);
        if (charBuffer.hasArray()) {
            Arrays.fill(charBuffer.array(), '\0');
        }
        return chars;
    }

    private void validateKey(byte[] keyBytes) {
        if (keyBytes == null || keyBytes.length != AppConfig.KEY_LENGTH_BYTES) {
            throw new IllegalArgumentException("AES-256 key must be 32 bytes");
        }
    }
}
