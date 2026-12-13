# VaultX — Secure Desktop Password Manager

VaultX is a local-first desktop password manager built with **Java 24**, **JavaFX 24**, **SQLite**, **Bouncy Castle (Argon2id)**, and **AES-256-GCM**. It features a minimalist dark interface implemented entirely in pure JavaFX Java code (no FXML, no web technologies) and uses envelope encryption so master passwords and raw encryption keys are never stored on disk.

---

## Features

- **First-Time Vault Setup & Master Password Authentication**
  - Distinguishes between initial vault creation and unlocking an existing vault.
  - Live password strength meter during master password creation.
- **Minimalist Dark Dashboard**
  - Real-time statistics computed from the decrypted vault: total saved accounts, strong passwords, weak passwords, and reused passwords.
  - Recently updated credentials and quick actions.
- **Encrypted Password Vault**
  - Full CRUD for credentials (website/application name, URL, username/email, password, category, notes, timestamps).
  - Real-time search and category filtering.
  - Passwords masked by default with per-card show/hide toggles, one-click clipboard copy with automatic clearing, URL launching, and delete confirmation dialogs.
- **Cryptographically Random Password Generator**
  - Configurable length (12–64 characters) and character groups (uppercase, lowercase, numbers, special characters).
  - Powered by `java.security.SecureRandom` with unbiased rejection sampling and Fisher-Yates shuffling.
- **Local Password Strength Analyzer**
  - Offline heuristic evaluation of length, character diversity, common/dictionary words (with basic leet-speak normalization), repeated characters, keyboard/alphabetical sequences, and year patterns.
  - Optional, opt-in **Have I Been Pwned** k-anonymity check (sends only the first 5 characters of the SHA-1 hash; disabled by default).
- **Security & Session Controls**
  - Configurable inactivity auto-lock timeout, immediate lock button, configurable clipboard auto-clear interval, and encrypted SQLite backup/restore (`VACUUM INTO`).

---

## Technology Stack

- **Language:** Java 24
- **UI Framework:** JavaFX 24 (pure Java + CSS, no FXML)
- **Build Tool:** Apache Maven + Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Database:** SQLite via `sqlite-jdbc` (JDBC)
- **Cryptography:**
  - Java Cryptography Architecture (JCA) — `AES/GCM/NoPadding` (256-bit keys, 96-bit nonces, 128-bit auth tags)
  - Bouncy Castle (`bcprov-jdk18on`) — `Argon2id` (v1.3)
- **Testing:** JUnit 5 (`junit-jupiter`)

---

## Project Architecture

```text
com.vaultx
├── Main.java                       # JavaFX entry point, DI wiring, navigation, auto-lock
├── config/AppConfig.java           # Cryptographic constants & persisted runtime settings
├── models/
│   ├── Credential.java             # Decrypted in-memory credential (char[] password)
│   ├── VaultEntry.java             # Encrypted database row representation
│   └── VaultConfig.java            # KDF metadata & AES-GCM wrapped DEK
├── security/
│   ├── SecureRandomService.java    # CSPRNG bytes, nonces, salts, unbiased int selection
│   ├── KeyDerivationService.java   # Argon2id KEK derivation
│   └── EncryptionService.java      # AES-256-GCM authenticated encryption/decryption
├── database/
│   ├── DatabaseManager.java        # SQLite connections, schema setup, backup/restore
│   ├── VaultRepository.java        # vault_config & app_settings persistence
│   └── CredentialRepository.java   # Encrypted credential CRUD with prepared statements
├── services/
│   ├── AuthService.java            # Vault creation, envelope unlock, key clearing on lock
│   ├── VaultService.java           # Credential encryption/decryption & validation
│   ├── GeneratorService.java       # Unbiased SecureRandom password generator
│   └── PasswordService.java        # Local strength analysis & opt-in HIBP k-anonymity
├── controllers/                    # Login, Dashboard, Vault, Generator, Checker, Settings
├── components/                     # Sidebar, CredentialCard, PasswordStrengthBar, ConfirmDialog
└── utils/                          # ClipboardManager, ValidationUtils
```

---

## Encryption Architecture

VaultX uses **envelope encryption**:

1. **Vault Creation:**
   - Generates a random 128-bit (`16-byte`) salt and a random 256-bit (`32-byte`) Data Encryption Key (DEK).
   - Derives a 256-bit Key-Encryption Key (KEK) from the master password using **Argon2id** (`version=1.3`, `iterations=3`, `memory=65536 KB` [64 MiB], `parallelism=2`).
   - Encrypts the DEK with the KEK using **AES-256-GCM** and a fresh 96-bit (`12-byte`) random nonce.
   - Stores only the KDF parameters, salt, encrypted DEK, and DEK nonce in SQLite. The master password and raw KEK are never stored.
2. **Vault Unlock:**
   - Re-derives the KEK from the entered master password and stored salt/parameters.
   - Attempts to decrypt and authenticate the stored DEK via AES-256-GCM. Incorrect passwords fail GCM tag verification.
3. **Credential Encryption:**
   - Each sensitive field (`site_name`, `site_url`, `username`, `password`, `notes`, `category`) is encrypted individually with the active DEK using AES-256-GCM and its own unique 96-bit random nonce.

---

## Database Schema

SQLite database stored at `~/.vaultx/vaultx.db`:

- `schema_metadata (key TEXT PRIMARY KEY, value TEXT NOT NULL)`
- `vault_config (id INTEGER PRIMARY KEY CHECK (id = 1), kdf_version, kdf_algorithm, salt, iterations, memory_kb, parallelism, encrypted_dek, dek_nonce, created_at, updated_at)`
- `credentials (id INTEGER PRIMARY KEY AUTOINCREMENT, site_name_enc, site_name_nonce, site_url_enc, site_url_nonce, username_enc, username_nonce, password_enc, password_nonce, notes_enc, notes_nonce, category_enc, category_nonce, created_at, updated_at)`
- `app_settings (key TEXT PRIMARY KEY, value TEXT NOT NULL)`

---

## Build, Test, and Run Instructions

### Prerequisites
- **JDK 24** installed and configured (`JAVA_HOME` pointing to JDK 24).
- No separate Maven installation is required if using the included Maven Wrapper (`mvnw` / `mvnw.cmd`).

### Build
```powershell
.\mvnw.cmd clean compile
```

### Run Tests
```powershell
.\mvnw.cmd test
```

### Run the Desktop Application
```powershell
.\mvnw.cmd javafx:run
```

---

## Security Limitations

- **JVM Memory Model:** While VaultX stores passwords in `char[]` where practical and overwrites key/password buffers on lock and shutdown, the Java Virtual Machine's garbage collector may relocate objects in heap memory before collection. Complete memory erasure cannot be guaranteed in standard Java.
- **Local Threat Model:** VaultX protects data at rest against offline file disclosure. It cannot protect against malware, keyloggers, or privileged memory inspection while the vault is unlocked on a compromised host.
- **Audit Status:** VaultX is an educational/desktop engineering project and has **not** undergone an independent third-party security audit.
