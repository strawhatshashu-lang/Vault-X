package com.vaultx.controllers;

import com.vaultx.components.Icons;
import com.vaultx.components.PasswordStrengthBar;
import com.vaultx.services.AuthService;
import com.vaultx.services.PasswordService;
import com.vaultx.utils.ValidationUtils;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;

/**
 * Centered dark glassmorphism login and first-time setup screen.
 */
public class LoginController {

    private final AuthService authService;
    private final PasswordService passwordService;
    private final Runnable onUnlockSuccess;

    public LoginController(AuthService authService,
                           PasswordService passwordService,
                           Runnable onUnlockSuccess) {
        this.authService = authService;
        this.passwordService = passwordService;
        this.onUnlockSuccess = onUnlockSuccess;
    }

    public Parent createView() {
        StackPane root = new StackPane();
        root.getStyleClass().add("app-background");
        root.setPadding(new Insets(36));

        VBox card = new VBox(16);
        card.getStyleClass().add("glass-login");
        card.setPadding(new Insets(32));
        card.setMaxWidth(430);
        card.setMaxHeight(VBox.USE_PREF_SIZE);

        Label brand = new Label("VaultX");
        brand.getStyleClass().add("title-large");

        boolean vaultExists;
        try {
            vaultExists = authService.isVaultInitialized();
        } catch (SQLException e) {
            vaultExists = false;
        }

        Label subtitle = new Label(vaultExists
                ? "Welcome back. Enter your master password to unlock your vault."
                : "First-time setup: create a strong master password to encrypt your vault.");
        subtitle.getStyleClass().add("text-secondary");
        subtitle.setWrapText(true);

        Label pwdLabel = new Label("Master Password");
        pwdLabel.getStyleClass().add("section-header");

        PasswordField pwdHidden = new PasswordField();
        pwdHidden.setPromptText("Enter master password");
        TextField pwdVisible = new TextField();
        pwdVisible.setPromptText("Enter master password");
        pwdVisible.setVisible(false);
        pwdVisible.setManaged(false);
        pwdVisible.textProperty().bindBidirectional(pwdHidden.textProperty());

        Button togglePwdBtn = new Button("Show");
        togglePwdBtn.getStyleClass().add("btn-secondary");
        togglePwdBtn.setMinWidth(64);
        Icons.applyButtonPressEffect(togglePwdBtn);
        togglePwdBtn.setOnAction(e -> {
            boolean show = !pwdVisible.isVisible();
            pwdVisible.setVisible(show);
            pwdVisible.setManaged(show);
            pwdHidden.setVisible(!show);
            pwdHidden.setManaged(!show);
            togglePwdBtn.setText(show ? "Hide" : "Show");
        });

        HBox pwdInputBox = new HBox(8, pwdHidden, pwdVisible, togglePwdBtn);
        HBox.setHgrow(pwdHidden, Priority.ALWAYS);
        HBox.setHgrow(pwdVisible, Priority.ALWAYS);

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("text-alert");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Button submitBtn = new Button(vaultExists ? "Unlock Vault" : "Create Vault");
        submitBtn.getStyleClass().add("btn-primary");
        submitBtn.setMaxWidth(Double.MAX_VALUE);
        Icons.applyButtonPressEffect(submitBtn);

        card.getChildren().addAll(brand, subtitle, pwdLabel, pwdInputBox);

        if (!vaultExists) {
            PasswordStrengthBar strengthBar = new PasswordStrengthBar();
            pwdHidden.textProperty().addListener((obs, oldVal, newVal) -> {
                char[] chars = newVal != null ? newVal.toCharArray() : new char[0];
                try {
                    strengthBar.update(passwordService.analyze(chars));
                } finally {
                    Arrays.fill(chars, '\0');
                }
            });

            Label confirmLabel = new Label("Confirm Master Password");
            confirmLabel.getStyleClass().add("section-header");

            PasswordField confirmHidden = new PasswordField();
            confirmHidden.setPromptText("Re-enter master password");
            TextField confirmVisible = new TextField();
            confirmVisible.setPromptText("Re-enter master password");
            confirmVisible.setVisible(false);
            confirmVisible.setManaged(false);
            confirmVisible.textProperty().bindBidirectional(confirmHidden.textProperty());

            Button toggleConfirmBtn = new Button("Show");
            toggleConfirmBtn.getStyleClass().add("btn-secondary");
            toggleConfirmBtn.setMinWidth(64);
            Icons.applyButtonPressEffect(toggleConfirmBtn);
            toggleConfirmBtn.setOnAction(e -> {
                boolean show = !confirmVisible.isVisible();
                confirmVisible.setVisible(show);
                confirmVisible.setManaged(show);
                confirmHidden.setVisible(!show);
                confirmHidden.setManaged(!show);
                toggleConfirmBtn.setText(show ? "Hide" : "Show");
            });

            HBox confirmInputBox = new HBox(8, confirmHidden, confirmVisible, toggleConfirmBtn);
            HBox.setHgrow(confirmHidden, Priority.ALWAYS);
            HBox.setHgrow(confirmVisible, Priority.ALWAYS);

            Label noteLabel = new Label(
                    "Note: VaultX cannot recover your master password if forgotten.");
            noteLabel.getStyleClass().add("text-muted");
            noteLabel.setWrapText(true);

            card.getChildren().addAll(strengthBar, confirmLabel, confirmInputBox, noteLabel);

            Runnable handleCreate = () -> {
                char[] pwd = pwdHidden.getText().toCharArray();
                char[] confirm = confirmHidden.getText().toCharArray();
                Optional<String> validation = ValidationUtils.validateMasterPasswordSetup(pwd, confirm);
                if (validation.isPresent()) {
                    Arrays.fill(pwd, '\0');
                    Arrays.fill(confirm, '\0');
                    showError(errorLabel, validation.get());
                    return;
                }
                Arrays.fill(confirm, '\0');
                hideError(errorLabel);
                setBusy(submitBtn, true, "Creating Vault...");

                Task<Void> task = new Task<>() {
                    @Override
                    protected Void call() throws Exception {
                        try {
                            authService.createVault(pwd);
                        } finally {
                            Arrays.fill(pwd, '\0');
                        }
                        return null;
                    }
                };
                task.setOnSucceeded(ev -> {
                    pwdHidden.clear();
                    confirmHidden.clear();
                    onUnlockSuccess.run();
                });
                task.setOnFailed(ev -> {
                    setBusy(submitBtn, false, "Create Vault");
                    showError(errorLabel, "Failed to create vault: " + task.getException().getMessage());
                });
                runDaemonTask(task);
            };

            submitBtn.setOnAction(e -> handleCreate.run());
            confirmHidden.setOnAction(e -> handleCreate.run());
            confirmVisible.setOnAction(e -> handleCreate.run());
        } else {
            Runnable handleUnlock = () -> {
                char[] pwd = pwdHidden.getText().toCharArray();
                if (pwd.length == 0) {
                    showError(errorLabel, "Please enter your master password.");
                    return;
                }
                hideError(errorLabel);
                setBusy(submitBtn, true, "Unlocking...");

                Task<Boolean> task = new Task<>() {
                    @Override
                    protected Boolean call() throws Exception {
                        try {
                            return authService.unlock(pwd);
                        } finally {
                            Arrays.fill(pwd, '\0');
                        }
                    }
                };
                task.setOnSucceeded(ev -> {
                    if (Boolean.TRUE.equals(task.getValue())) {
                        pwdHidden.clear();
                        onUnlockSuccess.run();
                    } else {
                        setBusy(submitBtn, false, "Unlock Vault");
                        showError(errorLabel, "Incorrect master password or corrupted vault data.");
                    }
                });
                task.setOnFailed(ev -> {
                    setBusy(submitBtn, false, "Unlock Vault");
                    showError(errorLabel, "Unable to unlock vault: " + task.getException().getMessage());
                });
                runDaemonTask(task);
            };

            submitBtn.setOnAction(e -> handleUnlock.run());
            pwdHidden.setOnAction(e -> handleUnlock.run());
            pwdVisible.setOnAction(e -> handleUnlock.run());
        }

        card.getChildren().addAll(errorLabel, submitBtn);
        StackPane.setAlignment(card, Pos.CENTER);
        root.getChildren().add(card);
        Icons.animateDialogIn(card);
        return root;
    }

    private void showError(Label errorLabel, String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        Icons.fadeIn(errorLabel);
    }

    private void hideError(Label errorLabel) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void setBusy(Button btn, boolean busy, String label) {
        btn.setDisable(busy);
        btn.setText(label);
    }

    private void runDaemonTask(Task<?> task) {
        Thread t = new Thread(task, "vaultx-auth-kdf");
        t.setDaemon(true);
        t.start();
    }
}
