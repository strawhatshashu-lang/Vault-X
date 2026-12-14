package com.vaultx.controllers;

import com.vaultx.components.ConfirmDialog;
import com.vaultx.components.Icons;
import com.vaultx.config.AppConfig;
import com.vaultx.database.DatabaseManager;
import com.vaultx.database.VaultRepository;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Settings screen with charcoal panels, subtle glass accents, and live security controls.
 */
public class SettingsController {

    private final AppConfig appConfig;
    private final VaultRepository vaultRepository;
    private final DatabaseManager databaseManager;
    private final Runnable onLockVault;
    private final Runnable onAutoLockPolicyChanged;

    public SettingsController(AppConfig appConfig,
                              VaultRepository vaultRepository,
                              DatabaseManager databaseManager,
                              Runnable onLockVault,
                              Runnable onAutoLockPolicyChanged) {
        this.appConfig = appConfig;
        this.vaultRepository = vaultRepository;
        this.databaseManager = databaseManager;
        this.onLockVault = onLockVault;
        this.onAutoLockPolicyChanged = onAutoLockPolicyChanged;
    }

    public Parent createView() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28));
        content.getStyleClass().add("app-background");

        Label title = new Label("Settings");
        title.getStyleClass().add("title-large");

        Label subtitle = new Label("Configure vault security behavior, backups, and preferences.");
        subtitle.getStyleClass().add("text-secondary");

        VBox header = new VBox(4, title, subtitle);

        Label statusLabel = new Label();
        statusLabel.getStyleClass().add("text-status-ok");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        // Security Behavior Card
        VBox securityCard = new VBox(14);
        securityCard.getStyleClass().add("glass-card");
        securityCard.setPadding(new Insets(20));

        Label secTitle = new Label("Security & Session");
        secTitle.getStyleClass().add("title-medium");

        Map<String, Integer> autoLockOptions = new LinkedHashMap<>();
        autoLockOptions.put("1 minute", 1);
        autoLockOptions.put("5 minutes", 5);
        autoLockOptions.put("10 minutes", 10);
        autoLockOptions.put("15 minutes", 15);
        autoLockOptions.put("30 minutes", 30);
        autoLockOptions.put("Never", 0);

        ComboBox<String> autoLockBox = new ComboBox<>();
        autoLockBox.getItems().addAll(autoLockOptions.keySet());
        autoLockBox.setValue(findKeyByValue(autoLockOptions, appConfig.getAutoLockMinutes(), "5 minutes"));
        autoLockBox.setPrefWidth(165);

        autoLockBox.setOnAction(e -> {
            int mins = autoLockOptions.getOrDefault(autoLockBox.getValue(), AppConfig.DEFAULT_AUTO_LOCK_MINUTES);
            appConfig.setAutoLockMinutes(mins);
            persistSettings(statusLabel, "Auto-lock timeout updated.");
            onAutoLockPolicyChanged.run();
        });

        Map<String, Integer> clipboardOptions = new LinkedHashMap<>();
        clipboardOptions.put("10 seconds", 10);
        clipboardOptions.put("20 seconds", 20);
        clipboardOptions.put("30 seconds", 30);
        clipboardOptions.put("60 seconds", 60);
        clipboardOptions.put("Never", 0);

        ComboBox<String> clipboardBox = new ComboBox<>();
        clipboardBox.getItems().addAll(clipboardOptions.keySet());
        clipboardBox.setValue(findKeyByValue(clipboardOptions, appConfig.getClipboardClearSeconds(), "20 seconds"));
        clipboardBox.setPrefWidth(165);

        clipboardBox.setOnAction(e -> {
            int secs = clipboardOptions.getOrDefault(clipboardBox.getValue(), AppConfig.DEFAULT_CLIPBOARD_CLEAR_SECONDS);
            appConfig.setClipboardClearSeconds(secs);
            persistSettings(statusLabel, "Clipboard clear interval updated.");
        });

        CheckBox hibpCheckBox = new CheckBox("Enable opt-in Have I Been Pwned k-anonymity check");
        hibpCheckBox.setSelected(appConfig.isHibpCheckEnabled());
        hibpCheckBox.setOnAction(e -> {
            appConfig.setHibpCheckEnabled(hibpCheckBox.isSelected());
            persistSettings(statusLabel, "Breach check preference saved.");
        });

        Button lockNowBtn = new Button("Lock Vault Immediately");
        lockNowBtn.getStyleClass().add("btn-danger");
        Icons.applyButtonPressEffect(lockNowBtn);
        lockNowBtn.setOnAction(e -> onLockVault.run());

        securityCard.getChildren().addAll(
                secTitle,
                settingRow("Auto-lock after inactivity", "Locks the vault and clears active keys", autoLockBox),
                settingRow("Clear clipboard automatically", "Clears copied secrets after interval", clipboardBox),
                hibpCheckBox,
                lockNowBtn
        );

        // Appearance Card
        VBox themeCard = new VBox(10);
        themeCard.getStyleClass().add("card");
        themeCard.setPadding(new Insets(20));

        Label themeTitle = new Label("Appearance");
        themeTitle.getStyleClass().add("title-medium");

        ComboBox<String> themeBox = new ComboBox<>();
        themeBox.getItems().add("Minimal Dark Glass (Default)");
        themeBox.setValue("Minimal Dark Glass (Default)");
        themeBox.setPrefWidth(220);

        themeCard.getChildren().addAll(
                themeTitle,
                settingRow("Application Theme", "Black and charcoal surfaces with subtle mint highlights", themeBox)
        );

        // Backup & Restore Card
        VBox backupCard = new VBox(12);
        backupCard.getStyleClass().add("card");
        backupCard.setPadding(new Insets(20));

        Label backupTitle = new Label("Encrypted Database Backup & Restore");
        backupTitle.getStyleClass().add("title-medium");

        Label backupDesc = new Label(
                "Backups copy the encrypted SQLite vault file. Your master password is still required to unlock any backup.");
        backupDesc.getStyleClass().add("text-secondary");
        backupDesc.setWrapText(true);

        Button backupBtn = new Button("Export Encrypted Backup");
        backupBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(backupBtn);
        backupBtn.setOnAction(e -> handleBackup(content.getScene().getWindow(), statusLabel));

        Button restoreBtn = new Button("Restore from Backup");
        restoreBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(restoreBtn);
        restoreBtn.setOnAction(e -> handleRestore(content.getScene().getWindow(), statusLabel));

        HBox backupActions = new HBox(10, backupBtn, restoreBtn);
        backupCard.getChildren().addAll(backupTitle, backupDesc, backupActions);

        // About Card
        VBox aboutCard = new VBox(8);
        aboutCard.getStyleClass().add("card");
        aboutCard.setPadding(new Insets(20));

        Label aboutTitle = new Label("About " + AppConfig.APP_NAME);
        aboutTitle.getStyleClass().add("title-medium");

        Label aboutText = new Label(
                AppConfig.APP_NAME + " v" + AppConfig.APP_VERSION + "\n"
                        + "Cryptography: Argon2id key derivation (KEK) + AES-256-GCM envelope encryption (DEK).\n"
                        + "Storage: Local SQLite database at " + databaseManager.getDbPath().toAbsolutePath() + "\n"
                        + "Security Note: VaultX is a local desktop password manager and has not been independently audited.");
        aboutText.getStyleClass().add("text-secondary");
        aboutText.setWrapText(true);

        aboutCard.getChildren().addAll(aboutTitle, aboutText);

        content.getChildren().addAll(header, statusLabel, securityCard, themeCard, backupCard, aboutCard);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("app-background");
        return scrollPane;
    }

    private HBox settingRow(String title, String description, javafx.scene.Node control) {
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("text-primary");
        Label descLbl = new Label(description);
        descLbl.getStyleClass().add("text-muted");

        VBox textCol = new VBox(2, titleLbl, descLbl);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12, textCol, spacer, control);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void persistSettings(Label statusLabel, String successMsg) {
        try {
            vaultRepository.saveAppSettings(appConfig);
            showStatus(statusLabel, successMsg, false);
        } catch (SQLException e) {
            showStatus(statusLabel, "Failed to save settings: " + e.getMessage(), true);
        }
    }

    private void handleBackup(Window owner, Label statusLabel) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Encrypted VaultX Backup");
        chooser.setInitialFileName("vaultx-backup.db");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQLite Database (*.db)", "*.db"));
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }
        try {
            databaseManager.backupTo(file.toPath());
            showStatus(statusLabel, "Encrypted backup saved to " + file.getName(), false);
        } catch (SQLException | IOException e) {
            showStatus(statusLabel, "Backup failed: " + e.getMessage(), true);
        }
    }

    private void handleRestore(Window owner, Label statusLabel) {
        boolean confirmed = ConfirmDialog.show(
                owner,
                "Restore Vault Backup",
                "Restoring a backup will replace your current local vault database and lock the vault. Continue?",
                "Restore Backup",
                true
        );
        if (!confirmed) {
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select VaultX Backup File");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQLite Database (*.db)", "*.db"));
        File file = chooser.showOpenDialog(owner);
        if (file == null) {
            return;
        }
        try {
            databaseManager.restoreFrom(file.toPath());
            onLockVault.run();
        } catch (SQLException | IOException e) {
            showStatus(statusLabel, "Restore failed: " + e.getMessage(), true);
        }
    }

    private void showStatus(Label statusLabel, String msg, boolean isError) {
        statusLabel.setText(msg);
        statusLabel.getStyleClass().removeAll("text-status-ok", "text-alert");
        statusLabel.getStyleClass().add(isError ? "text-alert" : "text-status-ok");
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
        Icons.fadeIn(statusLabel);
    }

    private String findKeyByValue(Map<String, Integer> map, int target, String fallback) {
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            if (entry.getValue() == target) {
                return entry.getKey();
            }
        }
        return fallback;
    }
}
