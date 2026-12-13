package com.vaultx.database;

import com.vaultx.models.VaultEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for CRUD operations on encrypted {@link VaultEntry} records.
 */
public class CredentialRepository {

    private final DatabaseManager dbManager;

    public CredentialRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<VaultEntry> findAll() throws SQLException {
        String sql = """
            SELECT id, site_name_enc, site_name_nonce, site_url_enc, site_url_nonce,
                   username_enc, username_nonce, password_enc, password_nonce,
                   notes_enc, notes_nonce, category_enc, category_nonce,
                   created_at, updated_at
            FROM credentials
            ORDER BY updated_at DESC
            """;
        List<VaultEntry> entries = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                entries.add(mapRow(rs));
            }
        }
        return entries;
    }

    public Optional<VaultEntry> findById(long id) throws SQLException {
        String sql = """
            SELECT id, site_name_enc, site_name_nonce, site_url_enc, site_url_nonce,
                   username_enc, username_nonce, password_enc, password_nonce,
                   notes_enc, notes_nonce, category_enc, category_nonce,
                   created_at, updated_at
            FROM credentials
            WHERE id = ?
            """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public VaultEntry insert(VaultEntry entry) throws SQLException {
        String sql = """
            INSERT INTO credentials (
                site_name_enc, site_name_nonce, site_url_enc, site_url_nonce,
                username_enc, username_nonce, password_enc, password_nonce,
                notes_enc, notes_nonce, category_enc, category_nonce,
                created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bindEntry(ps, entry);
                ps.setString(13, entry.getCreatedAt().toString());
                ps.setString(14, entry.getUpdatedAt().toString());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        entry.setId(keys.getLong(1));
                    }
                }
                conn.commit();
                return entry;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void update(VaultEntry entry) throws SQLException {
        String sql = """
            UPDATE credentials SET
                site_name_enc = ?, site_name_nonce = ?,
                site_url_enc = ?, site_url_nonce = ?,
                username_enc = ?, username_nonce = ?,
                password_enc = ?, password_nonce = ?,
                notes_enc = ?, notes_nonce = ?,
                category_enc = ?, category_nonce = ?,
                updated_at = ?
            WHERE id = ?
            """;
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindEntry(ps, entry);
                ps.setString(13, entry.getUpdatedAt().toString());
                ps.setLong(14, entry.getId());
                int affected = ps.executeUpdate();
                if (affected == 0) {
                    throw new SQLException("Credential not found for update, id=" + entry.getId());
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void deleteById(long id) throws SQLException {
        String sql = "DELETE FROM credentials WHERE id = ?";
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                ps.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private void bindEntry(PreparedStatement ps, VaultEntry entry) throws SQLException {
        ps.setBytes(1, entry.getSiteNameEnc());
        ps.setBytes(2, entry.getSiteNameNonce());
        ps.setBytes(3, entry.getSiteUrlEnc());
        ps.setBytes(4, entry.getSiteUrlNonce());
        ps.setBytes(5, entry.getUsernameEnc());
        ps.setBytes(6, entry.getUsernameNonce());
        ps.setBytes(7, entry.getPasswordEnc());
        ps.setBytes(8, entry.getPasswordNonce());
        ps.setBytes(9, entry.getNotesEnc());
        ps.setBytes(10, entry.getNotesNonce());
        ps.setBytes(11, entry.getCategoryEnc());
        ps.setBytes(12, entry.getCategoryNonce());
    }

    private VaultEntry mapRow(ResultSet rs) throws SQLException {
        VaultEntry entry = new VaultEntry();
        entry.setId(rs.getLong("id"));
        entry.setSiteNameEnc(rs.getBytes("site_name_enc"));
        entry.setSiteNameNonce(rs.getBytes("site_name_nonce"));
        entry.setSiteUrlEnc(rs.getBytes("site_url_enc"));
        entry.setSiteUrlNonce(rs.getBytes("site_url_nonce"));
        entry.setUsernameEnc(rs.getBytes("username_enc"));
        entry.setUsernameNonce(rs.getBytes("username_nonce"));
        entry.setPasswordEnc(rs.getBytes("password_enc"));
        entry.setPasswordNonce(rs.getBytes("password_nonce"));
        entry.setNotesEnc(rs.getBytes("notes_enc"));
        entry.setNotesNonce(rs.getBytes("notes_nonce"));
        entry.setCategoryEnc(rs.getBytes("category_enc"));
        entry.setCategoryNonce(rs.getBytes("category_nonce"));
        entry.setCreatedAt(Instant.parse(rs.getString("created_at")));
        entry.setUpdatedAt(Instant.parse(rs.getString("updated_at")));
        return entry;
    }
}
