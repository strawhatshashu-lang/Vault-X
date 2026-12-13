package com.vaultx.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Central application configuration and runtime preferences for VaultX.
 * Runtime preferences (auto-lock timeout, clipboard clearing, HIBP opt-in)
 * are loaded from and persisted to the SQLite database.
 */
public class AppConfig {

    public static final String APP_NAME = "VaultX";
    public static final String APP_VERSION = "1.0.0";
    public static final String DB_FILE_NAME = "vaultx.db";

    // Default Argon2id parameters (OWASP-aligned baseline, calibrated for desktop)
    public static final int KDF_VERSION = 1;
    public static final String KDF_ALGORITHM = "Argon2id";
    public static final int KDF_SALT_BYTES = 16;
    public static final int KDF_ITERATIONS = 3;
    public static final int KDF_MEMORY_KB = 65536; // 64 MiB
    public static final int KDF_PARALLELISM = 2;
    public static final int KEY_LENGTH_BYTES = 32; // 256-bit keys

    // AES-256-GCM parameters
    public static final int GCM_NONCE_BYTES = 12; // 96-bit standard GCM nonce
    public static final int GCM_TAG_BITS = 128;

    // Default behavioral preferences
    public static final int DEFAULT_AUTO_LOCK_MINUTES = 5;
    public static final int DEFAULT_CLIPBOARD_CLEAR_SECONDS = 20;
    public static final String DEFAULT_THEME = "dark";

    private Path databasePath;
    private int autoLockMinutes = DEFAULT_AUTO_LOCK_MINUTES;
    private int clipboardClearSeconds = DEFAULT_CLIPBOARD_CLEAR_SECONDS;
    private String theme = DEFAULT_THEME;
    private boolean hibpCheckEnabled = false;

    public AppConfig() {
        this.databasePath = Paths.get(System.getProperty("user.home"), ".vaultx", DB_FILE_NAME);
    }

    public AppConfig(Path databasePath) {
        this.databasePath = databasePath;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public void setDatabasePath(Path databasePath) {
        this.databasePath = databasePath;
    }

    public int getAutoLockMinutes() {
        return autoLockMinutes;
    }

    public void setAutoLockMinutes(int autoLockMinutes) {
        this.autoLockMinutes = Math.max(0, autoLockMinutes);
    }

    public int getClipboardClearSeconds() {
        return clipboardClearSeconds;
    }

    public void setClipboardClearSeconds(int clipboardClearSeconds) {
        this.clipboardClearSeconds = Math.max(0, clipboardClearSeconds);
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = (theme == null || theme.isBlank()) ? DEFAULT_THEME : theme;
    }

    public boolean isHibpCheckEnabled() {
        return hibpCheckEnabled;
    }

    public void setHibpCheckEnabled(boolean hibpCheckEnabled) {
        this.hibpCheckEnabled = hibpCheckEnabled;
    }
}
