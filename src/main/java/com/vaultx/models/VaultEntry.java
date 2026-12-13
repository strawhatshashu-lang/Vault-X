package com.vaultx.models;

import java.time.Instant;

/**
 * Encrypted database representation of a credential record.
 * Every sensitive field has its own ciphertext and unique 12-byte GCM nonce.
 */
public class VaultEntry {

    private long id;
    private byte[] siteNameEnc;
    private byte[] siteNameNonce;
    private byte[] siteUrlEnc;
    private byte[] siteUrlNonce;
    private byte[] usernameEnc;
    private byte[] usernameNonce;
    private byte[] passwordEnc;
    private byte[] passwordNonce;
    private byte[] notesEnc;
    private byte[] notesNonce;
    private byte[] categoryEnc;
    private byte[] categoryNonce;
    private Instant createdAt;
    private Instant updatedAt;

    public VaultEntry() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public byte[] getSiteNameEnc() {
        return siteNameEnc;
    }

    public void setSiteNameEnc(byte[] siteNameEnc) {
        this.siteNameEnc = siteNameEnc;
    }

    public byte[] getSiteNameNonce() {
        return siteNameNonce;
    }

    public void setSiteNameNonce(byte[] siteNameNonce) {
        this.siteNameNonce = siteNameNonce;
    }

    public byte[] getSiteUrlEnc() {
        return siteUrlEnc;
    }

    public void setSiteUrlEnc(byte[] siteUrlEnc) {
        this.siteUrlEnc = siteUrlEnc;
    }

    public byte[] getSiteUrlNonce() {
        return siteUrlNonce;
    }

    public void setSiteUrlNonce(byte[] siteUrlNonce) {
        this.siteUrlNonce = siteUrlNonce;
    }

    public byte[] getUsernameEnc() {
        return usernameEnc;
    }

    public void setUsernameEnc(byte[] usernameEnc) {
        this.usernameEnc = usernameEnc;
    }

    public byte[] getUsernameNonce() {
        return usernameNonce;
    }

    public void setUsernameNonce(byte[] usernameNonce) {
        this.usernameNonce = usernameNonce;
    }

    public byte[] getPasswordEnc() {
        return passwordEnc;
    }

    public void setPasswordEnc(byte[] passwordEnc) {
        this.passwordEnc = passwordEnc;
    }

    public byte[] getPasswordNonce() {
        return passwordNonce;
    }

    public void setPasswordNonce(byte[] passwordNonce) {
        this.passwordNonce = passwordNonce;
    }

    public byte[] getNotesEnc() {
        return notesEnc;
    }

    public void setNotesEnc(byte[] notesEnc) {
        this.notesEnc = notesEnc;
    }

    public byte[] getNotesNonce() {
        return notesNonce;
    }

    public void setNotesNonce(byte[] notesNonce) {
        this.notesNonce = notesNonce;
    }

    public byte[] getCategoryEnc() {
        return categoryEnc;
    }

    public void setCategoryEnc(byte[] categoryEnc) {
        this.categoryEnc = categoryEnc;
    }

    public byte[] getCategoryNonce() {
        return categoryNonce;
    }

    public void setCategoryNonce(byte[] categoryNonce) {
        this.categoryNonce = categoryNonce;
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
