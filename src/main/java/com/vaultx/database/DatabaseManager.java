package com.vaultx.database;

import com.vaultx.config.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite JDBC connections, schema initialization, and encrypted database backup/restore.
 */
public class DatabaseManager {

    private static final int CURRENT_SCHEMA_VERSION = 1;
    private final Path dbPath;
    private final String jdbcUrl;

    public DatabaseManager(Path dbPath) {
        this.dbPath = dbPath;
        this.jdbcUrl = "jdbc:sqlite:" + dbPath.toAbsolutePath();
    }

    public Connection getConnection() throws SQLException {
        ensureDirectoryExists();
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public void initializeSchema() throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS schema_metadata (
                        key TEXT PRIMARY KEY,
                        value TEXT NOT NULL
                    );
                    """);

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS vault_config (
                        id INTEGER PRIMARY KEY CHECK (id = 1),
                        kdf_version INTEGER NOT NULL,
                        kdf_algorithm TEXT NOT NULL,
                        salt BLOB NOT NULL,
                        iterations INTEGER NOT NULL,
                        memory_kb INTEGER NOT NULL,
                        parallelism INTEGER NOT NULL,
                        encrypted_dek BLOB NOT NULL,
                        dek_nonce BLOB NOT NULL,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    );
                    """);

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS credentials (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        site_name_enc BLOB NOT NULL,
                        site_name_nonce BLOB NOT NULL,
                        site_url_enc BLOB NOT NULL,
                        site_url_nonce BLOB NOT NULL,
                        username_enc BLOB NOT NULL,
                        username_nonce BLOB NOT NULL,
                        password_enc BLOB NOT NULL,
                        password_nonce BLOB NOT NULL,
                        notes_enc BLOB NOT NULL,
                        notes_nonce BLOB NOT NULL,
                        category_enc BLOB NOT NULL,
                        category_nonce BLOB NOT NULL,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    );
                    """);

                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS app_settings (
                        key TEXT PRIMARY KEY,
                        value TEXT NOT NULL
                    );
                    """);

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT OR IGNORE INTO schema_metadata (key, value) VALUES ('schema_version', ?)")) {
                    ps.setString(1, String.valueOf(CURRENT_SCHEMA_VERSION));
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Creates a consistent, encrypted-at-rest SQLite backup using VACUUM INTO.
     * The backup contains only the encrypted vault data, never plaintext secrets.
     */
    public void backupTo(Path destination) throws SQLException, IOException {
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        Files.deleteIfExists(destination);
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("VACUUM INTO ?")) {
            ps.setString(1, destination.toAbsolutePath().toString());
            ps.execute();
        }
    }

    /**
     * Validates that the source file is a valid VaultX SQLite database before replacing the active database.
     */
    public void restoreFrom(Path source) throws SQLException, IOException {
        if (!Files.exists(source) || !Files.isRegularFile(source)) {
            throw new IOException("Backup file does not exist: " + source);
        }
        String checkUrl = "jdbc:sqlite:" + source.toAbsolutePath();
        try (Connection checkConn = DriverManager.getConnection(checkUrl);
             Statement stmt = checkConn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('vault_config', 'credentials')")) {
            int found = 0;
            while (rs.next()) {
                found++;
            }
            if (found < 2) {
                throw new SQLException("Selected file is not a valid VaultX database backup.");
            }
        }

        ensureDirectoryExists();
        Files.copy(source, dbPath, StandardCopyOption.REPLACE_EXISTING);
    }

    public Path getDbPath() {
        return dbPath;
    }

    private void ensureDirectoryExists() throws SQLException {
        try {
            Path parent = dbPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new SQLException("Failed to create database directory for " + AppConfig.APP_NAME, e);
        }
    }
}
