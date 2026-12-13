package com.vaultx.models;

import java.time.Instant;
import java.util.Arrays;

/**
 * Cryptographic metadata and wrapped Data Encryption Key (DEK) for the vault.
 * Never stores the master password or raw Key-Encryption Key (KEK).
 */
public class VaultConfig {

    private int kdfVersion;
    private String kdfAlgorithm;
    private byte[] salt;
    private int iterations;
    private int memoryKb;
    private int parallelism;
    private byte[] encryptedDek;
    private byte[] dekNonce;
    private Instant createdAt;
    private Instant updatedAt;

    public VaultConfig() {
    }

    public VaultConfig(int kdfVersion, String kdfAlgorithm, byte[] salt,
                       int iterations, int memoryKb, int parallelism,
                       byte[] encryptedDek, byte[] dekNonce,
                       Instant createdAt, Instant updatedAt) {
        this.kdfVersion = kdfVersion;
        this.kdfAlgorithm = kdfAlgorithm;
        this.salt = salt != null ? Arrays.copyOf(salt, salt.length) : null;
        this.iterations = iterations;
        this.memoryKb = memoryKb;
        this.parallelism = parallelism;
        this.encryptedDek = encryptedDek != null ? Arrays.copyOf(encryptedDek, encryptedDek.length) : null;
        this.dekNonce = dekNonce != null ? Arrays.copyOf(dekNonce, dekNonce.length) : null;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getKdfVersion() {
        return kdfVersion;
    }

    public void setKdfVersion(int kdfVersion) {
        this.kdfVersion = kdfVersion;
    }

    public String getKdfAlgorithm() {
        return kdfAlgorithm;
    }

    public void setKdfAlgorithm(String kdfAlgorithm) {
        this.kdfAlgorithm = kdfAlgorithm;
    }

    public byte[] getSalt() {
        return salt != null ? Arrays.copyOf(salt, salt.length) : null;
    }

    public void setSalt(byte[] salt) {
        this.salt = salt != null ? Arrays.copyOf(salt, salt.length) : null;
    }

    public int getIterations() {
        return iterations;
    }

    public void setIterations(int iterations) {
        this.iterations = iterations;
    }

    public int getMemoryKb() {
        return memoryKb;
    }

    public void setMemoryKb(int memoryKb) {
        this.memoryKb = memoryKb;
    }

    public int getParallelism() {
        return parallelism;
    }

    public void setParallelism(int parallelism) {
        this.parallelism = parallelism;
    }

    public byte[] getEncryptedDek() {
        return encryptedDek != null ? Arrays.copyOf(encryptedDek, encryptedDek.length) : null;
    }

    public void setEncryptedDek(byte[] encryptedDek) {
        this.encryptedDek = encryptedDek != null ? Arrays.copyOf(encryptedDek, encryptedDek.length) : null;
    }

    public byte[] getDekNonce() {
        return dekNonce != null ? Arrays.copyOf(dekNonce, dekNonce.length) : null;
    }

    public void setDekNonce(byte[] dekNonce) {
        this.dekNonce = dekNonce != null ? Arrays.copyOf(dekNonce, dekNonce.length) : null;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
