package com.vaultx.database;

import com.vaultx.config.AppConfig;
import com.vaultx.models.VaultConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

/**
 * Persists and loads {@link VaultConfig} and {@link AppConfig} settings from SQLite.
 */
public class VaultRepository {

    private final DatabaseManager dbManager;

    public VaultRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public boolean vaultExists() throws SQLException {
        String sql = "SELECT COUNT(*) FROM vault_config WHERE id = 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public Optional<VaultConfig> loadVaultConfig() throws SQLException {
        String sql = """
            SELECT kdf_version, kdf_algorithm, salt, iterations, memory_kb, parallelism,
                   encrypted_dek, dek_nonce, created_at, updated_at
            FROM vault_config WHERE id = 1
            """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            VaultConfig config = new VaultConfig(
                    rs.getInt("kdf_version"),
                    rs.getString("kdf_algorithm"),
                    rs.getBytes("salt"),
                    rs.getInt("iterations"),
                    rs.getInt("memory_kb"),
                    rs.getInt("parallelism"),
                    rs.getBytes("encrypted_dek"),
                    rs.getBytes("dek_nonce"),
                    Instant.parse(rs.getString("created_at")),
                    Instant.parse(rs.getString("updated_at"))
            );
            return Optional.of(config);
        }
    }

    public void saveVaultConfig(VaultConfig config) throws SQLException {
        String sql = """
            INSERT INTO vault_config (
                id, kdf_version, kdf_algorithm, salt, iterations, memory_kb, parallelism,
                encrypted_dek, dek_nonce, created_at, updated_at
            ) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                kdf_version = excluded.kdf_version,
                kdf_algorithm = excluded.kdf_algorithm,
                salt = excluded.salt,
                iterations = excluded.iterations,
                memory_kb = excluded.memory_kb,
                parallelism = excluded.parallelism,
                encrypted_dek = excluded.encrypted_dek,
                dek_nonce = excluded.dek_nonce,
                updated_at = excluded.updated_at
            """;
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, config.getKdfVersion());
                ps.setString(2, config.getKdfAlgorithm());
                ps.setBytes(3, config.getSalt());
                ps.setInt(4, config.getIterations());
                ps.setInt(5, config.getMemoryKb());
                ps.setInt(6, config.getParallelism());
                ps.setBytes(7, config.getEncryptedDek());
                ps.setBytes(8, config.getDekNonce());
                ps.setString(9, config.getCreatedAt().toString());
                ps.setString(10, config.getUpdatedAt().toString());
                ps.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void loadAppSettings(AppConfig appConfig) throws SQLException {
        String sql = "SELECT key, value FROM app_settings";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String key = rs.getString("key");
                String value = rs.getString("value");
                switch (key) {
                    case "auto_lock_minutes" -> appConfig.setAutoLockMinutes(parseIntSafe(value, AppConfig.DEFAULT_AUTO_LOCK_MINUTES));
                    case "clipboard_clear_seconds" -> appConfig.setClipboardClearSeconds(parseIntSafe(value, AppConfig.DEFAULT_CLIPBOARD_CLEAR_SECONDS));
                    case "theme" -> appConfig.setTheme(value);
                    case "hibp_check_enabled" -> appConfig.setHibpCheckEnabled(Boolean.parseBoolean(value));
                    default -> {
                    }
                }
            }
        }
    }

    public void saveAppSettings(AppConfig appConfig) throws SQLException {
        String sql = """
            INSERT INTO app_settings (key, value) VALUES (?, ?)
            ON CONFLICT(key) DO UPDATE SET value = excluded.value
            """;
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                upsertSetting(ps, "auto_lock_minutes", String.valueOf(appConfig.getAutoLockMinutes()));
                upsertSetting(ps, "clipboard_clear_seconds", String.valueOf(appConfig.getClipboardClearSeconds()));
                upsertSetting(ps, "theme", appConfig.getTheme());
                upsertSetting(ps, "hibp_check_enabled", String.valueOf(appConfig.isHibpCheckEnabled()));
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private void upsertSetting(PreparedStatement ps, String key, String value) throws SQLException {
        ps.setString(1, key);
        ps.setString(2, value);
        ps.executeUpdate();
    }

    private int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
