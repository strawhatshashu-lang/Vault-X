package com.vaultx;

import com.vaultx.database.CredentialRepository;
import com.vaultx.database.DatabaseManager;
import com.vaultx.database.VaultRepository;
import com.vaultx.models.Credential;
import com.vaultx.security.EncryptionService;
import com.vaultx.security.KeyDerivationService;
import com.vaultx.security.SecureRandomService;
import com.vaultx.services.AuthService;
import com.vaultx.services.VaultService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VaultIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void fullVaultLifecycleAuthCrudPersistenceAndLocking() throws SQLException {
        Path dbPath = tempDir.resolve("test-vault.db");
        char[] masterPassword = "DummyMasterPassword!2026".toCharArray();

        // Session 1: Create vault and add credential
        DatabaseManager db1 = new DatabaseManager(dbPath);
        db1.initializeSchema();
        VaultRepository vaultRepo1 = new VaultRepository(db1);
        CredentialRepository credRepo1 = new CredentialRepository(db1);
        SecureRandomService random = new SecureRandomService();
        EncryptionService enc = new EncryptionService(random);
        AuthService auth1 = new AuthService(vaultRepo1, new KeyDerivationService(), enc, random);
        VaultService vault1 = new VaultService(auth1, credRepo1, enc);

        assertFalse(auth1.isVaultInitialized());
        auth1.createVault(masterPassword);
        assertTrue(auth1.isVaultInitialized());
        assertTrue(auth1.isUnlocked());

        Credential created = new Credential();
        created.setSiteName("ExampleService");
        created.setSiteUrl("https://example.org");
        created.setUsername("dummy.user@example.org");
        created.setPassword("DummyServicePass!99".toCharArray());
        created.setCategory("Development");
        created.setNotes("Dummy test note");

        Credential saved = vault1.addCredential(created);
        assertTrue(saved.getId() > 0);

        // Lock clears key material and blocks access
        auth1.lock();
        assertFalse(auth1.isUnlocked());
        assertThrows(IllegalStateException.class, vault1::getAllCredentials);

        // Session 2: Re-open DB from disk, test wrong password, then correct password, edit, delete
        DatabaseManager db2 = new DatabaseManager(dbPath);
        VaultRepository vaultRepo2 = new VaultRepository(db2);
        CredentialRepository credRepo2 = new CredentialRepository(db2);
        AuthService auth2 = new AuthService(vaultRepo2, new KeyDerivationService(), enc, random);
        VaultService vault2 = new VaultService(auth2, credRepo2, enc);

        assertTrue(auth2.isVaultInitialized());
        assertFalse(auth2.unlock("WrongDummyPassword!".toCharArray()));
        assertFalse(auth2.isUnlocked());

        assertTrue(auth2.unlock(masterPassword));
        assertTrue(auth2.isUnlocked());

        List<Credential> loaded = vault2.getAllCredentials();
        assertEquals(1, loaded.size());
        Credential fetched = loaded.get(0);
        assertEquals("ExampleService", fetched.getSiteName());
        assertEquals("dummy.user@example.org", fetched.getUsername());
        assertEquals("DummyServicePass!99", fetched.getPasswordAsString());
        assertEquals("Development", fetched.getCategory());

        // Update credential
        fetched.setSiteName("ExampleServiceUpdated");
        fetched.setPassword("UpdatedDummyPass!88".toCharArray());
        vault2.updateCredential(fetched);

        List<Credential> afterUpdate = vault2.getAllCredentials();
        assertEquals("ExampleServiceUpdated", afterUpdate.get(0).getSiteName());
        assertEquals("UpdatedDummyPass!88", afterUpdate.get(0).getPasswordAsString());

        // Delete credential
        vault2.deleteCredential(fetched.getId());
        assertTrue(vault2.getAllCredentials().isEmpty());
    }
}
