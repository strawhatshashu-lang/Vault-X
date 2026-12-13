package com.vaultx.utils;

import java.net.URI;
import java.util.Arrays;
import java.util.Optional;

/**
 * Input validation helpers for master password setup, URLs, and credential fields.
 */
public final class ValidationUtils {

    public static final int MIN_MASTER_PASSWORD_LENGTH = 8;

    private ValidationUtils() {
    }

    public static boolean isNullOrBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Validates an optional URL. Empty/blank URLs are allowed; non-empty URLs
     * must parse cleanly as an http/https URI with a host.
     */
    public static boolean isValidUrl(String rawUrl) {
        if (isNullOrBlank(rawUrl)) {
            return true;
        }
        String candidate = normalizeUrl(rawUrl);
        try {
            URI uri = URI.create(candidate);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && host != null && !host.isBlank() && host.contains(".");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static String normalizeUrl(String rawUrl) {
        if (isNullOrBlank(rawUrl)) {
            return "";
        }
        String trimmed = rawUrl.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return "https://" + trimmed;
        }
        return trimmed;
    }

    public static Optional<String> validateMasterPasswordSetup(char[] password, char[] confirm) {
        if (password == null || password.length == 0) {
            return Optional.of("Master password cannot be empty.");
        }
        if (password.length < MIN_MASTER_PASSWORD_LENGTH) {
            return Optional.of("Master password must be at least " + MIN_MASTER_PASSWORD_LENGTH + " characters.");
        }
        if (confirm == null || !Arrays.equals(password, confirm)) {
            return Optional.of("Master passwords do not match.");
        }
        return Optional.empty();
    }

    public static Optional<String> validateCredential(String siteName, String siteUrl,
                                                      String username, char[] password) {
        if (isNullOrBlank(siteName)) {
            return Optional.of("Website or application name is required.");
        }
        if (!isValidUrl(siteUrl)) {
            return Optional.of("Website URL must be a valid domain or http(s) URL.");
        }
        if (isNullOrBlank(username)) {
            return Optional.of("Username or email is required.");
        }
        if (password == null || password.length == 0) {
            return Optional.of("Password cannot be empty.");
        }
        return Optional.empty();
    }
}
