package com.vaultx.models;

import java.time.Instant;
import java.util.Arrays;

/**
 * Decrypted credential model held in memory only while the vault is unlocked.
 * Uses char[] for the password so sensitive buffers can be cleared on lock.
 * Note: Java Strings created for UI display remain subject to JVM garbage collection.
 */
public class Credential {

    public static final String[] CATEGORIES = {
        "General", "Work", "Finance", "Social", "Shopping", "Development", "Other"
    };

    private long id;
    private String siteName;
    private String siteUrl;
    private String username;
    private char[] password;
    private String notes;
    private String category;
    private Instant createdAt;
    private Instant updatedAt;

    public Credential() {
        this.category = "General";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public Credential(long id, String siteName, String siteUrl, String username,
                      char[] password, String notes, String category,
                      Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.siteName = siteName;
        this.siteUrl = siteUrl;
        this.username = username;
        this.password = password != null ? Arrays.copyOf(password, password.length) : new char[0];
        this.notes = notes;
        this.category = (category == null || category.isBlank()) ? "General" : category;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getSiteName() {
        return siteName;
    }

    public void setSiteName(String siteName) {
        this.siteName = siteName;
    }

    public String getSiteUrl() {
        return siteUrl;
    }

    public void setSiteUrl(String siteUrl) {
        this.siteUrl = siteUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public char[] getPassword() {
        return password != null ? Arrays.copyOf(password, password.length) : new char[0];
    }

    public void setPassword(char[] password) {
        clearPassword();
        this.password = password != null ? Arrays.copyOf(password, password.length) : new char[0];
    }

    public String getPasswordAsString() {
        return password != null ? new String(password) : "";
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = (category == null || category.isBlank()) ? "General" : category;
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

    /**
     * Overwrites the mutable password char[] in memory.
     */
    public void clearPassword() {
        if (this.password != null) {
            Arrays.fill(this.password, '\0');
            this.password = null;
        }
    }
}
