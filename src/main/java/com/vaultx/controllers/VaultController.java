package com.vaultx.controllers;

import com.vaultx.components.ConfirmDialog;
import com.vaultx.components.CredentialCard;
import com.vaultx.components.Icons;
import com.vaultx.components.PasswordStrengthBar;
import com.vaultx.models.Credential;
import com.vaultx.services.GeneratorService;
import com.vaultx.services.PasswordService;
import com.vaultx.services.VaultService;
import com.vaultx.utils.ClipboardManager;
import com.vaultx.utils.ValidationUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.awt.Desktop;
import java.net.URI;
import java.sql.SQLException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * My Vault screen with search, category filter, compact charcoal rows,
 * and glassmorphism add/edit credential modal.
 */
public class VaultController {

    private static final String ALL_CATEGORIES = "All Categories";
    private static final DateTimeFormatter TIMESTAMP_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final VaultService vaultService;
    private final GeneratorService generatorService;
    private final PasswordService passwordService;
    private final ClipboardManager clipboardManager;

    private final List<Credential> loadedCredentials = new ArrayList<>();
    private VBox listContainer;
    private Label statusBanner;
    private TextField searchField;
    private ComboBox<String> categoryFilter;

    public VaultController(VaultService vaultService,
                           GeneratorService generatorService,
                           PasswordService passwordService,
                           ClipboardManager clipboardManager) {
        this.vaultService = vaultService;
        this.generatorService = generatorService;
        this.passwordService = passwordService;
        this.clipboardManager = clipboardManager;
    }

    public Parent createView(boolean openAddModalOnShow) {
        VBox root = new VBox(16);
        root.getStyleClass().add("app-background");
        root.setPadding(new Insets(28));

        Label title = new Label("My Vault");
        title.getStyleClass().add("title-large");

        Button addBtn = new Button("+ Add Credential");
        addBtn.getStyleClass().add("btn-primary");
        Icons.applyButtonPressEffect(addBtn);
        addBtn.setOnAction(e -> openCredentialModal(root.getScene().getWindow(), null));

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox header = new HBox(12, title, headerSpacer, addBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        searchField = new TextField();
        searchField.setPromptText("Search by site, username, URL, or notes...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((obs, o, n) -> renderList());

        categoryFilter = new ComboBox<>();
        categoryFilter.getItems().add(ALL_CATEGORIES);
        categoryFilter.getItems().addAll(Credential.CATEGORIES);
        categoryFilter.setValue(ALL_CATEGORIES);
        categoryFilter.setPrefWidth(175);
        categoryFilter.setOnAction(e -> renderList());

        HBox filterBar = new HBox(10, searchField, categoryFilter);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        statusBanner = new Label();
        statusBanner.getStyleClass().add("text-status-ok");
        statusBanner.setVisible(false);
        statusBanner.setManaged(false);

        listContainer = new VBox(8);
        ScrollPane scrollPane = new ScrollPane(listContainer);
        scrollPane.setFitToWidth(true);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        root.getChildren().addAll(header, filterBar, statusBanner, scrollPane);

        reloadCredentials();

        if (openAddModalOnShow) {
            root.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene != null) {
                    javafx.application.Platform.runLater(() ->
                            openCredentialModal(newScene.getWindow(), null));
                }
            });
        }

        return root;
    }

    public void clearLoadedCredentials() {
        vaultService.clearCredentialsInMemory(loadedCredentials);
        loadedCredentials.clear();
    }

    private void reloadCredentials() {
        clearLoadedCredentials();
        try {
            loadedCredentials.addAll(vaultService.getAllCredentials());
        } catch (SQLException | RuntimeException e) {
            showStatus("Error loading credentials: " + e.getMessage(), true);
        }
        renderList();
    }

    private void renderList() {
        listContainer.getChildren().clear();

        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedCat = categoryFilter.getValue();

        List<Credential> filtered = loadedCredentials.stream()
                .filter(c -> ALL_CATEGORIES.equals(selectedCat) || selectedCat.equals(c.getCategory()))
                .filter(c -> query.isEmpty()
                        || containsIgnoreCase(c.getSiteName(), query)
                        || containsIgnoreCase(c.getUsername(), query)
                        || containsIgnoreCase(c.getSiteUrl(), query)
                        || containsIgnoreCase(c.getNotes(), query))
                .toList();

        if (filtered.isEmpty()) {
            VBox emptyBox = new VBox(8);
            emptyBox.getStyleClass().add("card");
            emptyBox.setPadding(new Insets(26));
            emptyBox.setAlignment(Pos.CENTER);

            Label emptyLbl = new Label(loadedCredentials.isEmpty()
                    ? "No credentials saved yet. Click '+ Add Credential' to get started."
                    : "No credentials match your search or category filter.");
            emptyLbl.getStyleClass().add("text-secondary");
            emptyBox.getChildren().add(emptyLbl);
            listContainer.getChildren().add(emptyBox);
            return;
        }

        for (Credential cred : filtered) {
            CredentialCard card = new CredentialCard(
                    cred,
                    c -> {
                        clipboardManager.copyWithAutoClear(c.getUsername());
                        showStatus("Username copied for " + c.getSiteName() + ".", false);
                    },
                    c -> {
                        clipboardManager.copyWithAutoClear(c.getPasswordAsString());
                        showStatus("Password copied for " + c.getSiteName() + " (auto-clears).", false);
                    },
                    c -> openCredentialModal(listContainer.getScene().getWindow(), c),
                    this::confirmAndDelete
            );
            listContainer.getChildren().add(card);
        }
    }

    private void confirmAndDelete(Credential cred) {
        Window owner = listContainer.getScene() != null ? listContainer.getScene().getWindow() : null;
        boolean confirmed = ConfirmDialog.show(
                owner,
                "Delete Credential",
                "Are you sure you want to permanently delete \"" + cred.getSiteName()
                        + "\" (" + cred.getUsername() + ")?",
                "Delete",
                true
        );
        if (confirmed) {
            try {
                vaultService.deleteCredential(cred.getId());
                showStatus("Deleted credential for " + cred.getSiteName() + ".", false);
                reloadCredentials();
            } catch (SQLException e) {
                showStatus("Failed to delete credential: " + e.getMessage(), true);
            }
        }
    }

    private void openCredentialModal(Window owner, Credential existing) {
        boolean isEdit = existing != null;

        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            modal.initOwner(owner);
        }
        modal.setTitle(isEdit ? "Credential Details — " + existing.getSiteName() : "Add Credential");
        modal.setResizable(false);

        Label modalTitle = new Label(isEdit ? "Edit Credential" : "Add New Credential");
        modalTitle.getStyleClass().add("title-medium");

        TextField siteNameField = new TextField(isEdit ? existing.getSiteName() : "");
        siteNameField.setPromptText("e.g., GitHub");

        TextField siteUrlField = new TextField(isEdit ? existing.getSiteUrl() : "");
        siteUrlField.setPromptText("e.g., https://github.com");

        Button openUrlBtn = new Button("Open");
        openUrlBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(openUrlBtn);
        openUrlBtn.setOnAction(e -> openUrlInBrowser(siteUrlField.getText()));
        HBox urlRow = new HBox(8, siteUrlField, openUrlBtn);
        HBox.setHgrow(siteUrlField, Priority.ALWAYS);

        TextField usernameField = new TextField(isEdit ? existing.getUsername() : "");
        usernameField.setPromptText("Username or email");

        PasswordField pwdHidden = new PasswordField();
        pwdHidden.setPromptText("Password");
        TextField pwdVisible = new TextField();
        pwdVisible.setPromptText("Password");
        pwdVisible.setVisible(false);
        pwdVisible.setManaged(false);
        pwdVisible.textProperty().bindBidirectional(pwdHidden.textProperty());

        if (isEdit) {
            pwdHidden.setText(existing.getPasswordAsString());
        }

        Button toggleBtn = new Button("Show");
        toggleBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(toggleBtn);
        toggleBtn.setOnAction(e -> {
            boolean show = !pwdVisible.isVisible();
            pwdVisible.setVisible(show);
            pwdVisible.setManaged(show);
            pwdHidden.setVisible(!show);
            pwdHidden.setManaged(!show);
            toggleBtn.setText(show ? "Hide" : "Show");
        });

        Button genBtn = new Button("Generate");
        genBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(genBtn);
        genBtn.setOnAction(e -> {
            char[] generated = generatorService.generate(
                    new GeneratorService.Options(20, true, true, true, true));
            try {
                pwdHidden.setText(new String(generated));
            } finally {
                Arrays.fill(generated, '\0');
            }
        });

        HBox pwdRow = new HBox(8, pwdHidden, pwdVisible, toggleBtn, genBtn);
        HBox.setHgrow(pwdHidden, Priority.ALWAYS);
        HBox.setHgrow(pwdVisible, Priority.ALWAYS);

        PasswordStrengthBar strengthBar = new PasswordStrengthBar();
        pwdHidden.textProperty().addListener((obs, o, n) -> {
            char[] chars = n != null ? n.toCharArray() : new char[0];
            try {
                strengthBar.update(passwordService.analyze(chars));
            } finally {
                Arrays.fill(chars, '\0');
            }
        });
        if (isEdit) {
            char[] initPwd = existing.getPassword();
            strengthBar.update(passwordService.analyze(initPwd));
            Arrays.fill(initPwd, '\0');
        }

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll(Credential.CATEGORIES);
        categoryBox.setValue(isEdit ? existing.getCategory() : "General");
        categoryBox.setMaxWidth(Double.MAX_VALUE);

        TextArea notesArea = new TextArea(isEdit ? existing.getNotes() : "");
        notesArea.setPromptText("Optional notes");
        notesArea.setPrefRowCount(3);
        notesArea.setWrapText(true);

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("text-alert");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        VBox form = new VBox(10,
                modalTitle,
                fieldLabel("Website / Application Name"), siteNameField,
                fieldLabel("Website URL"), urlRow,
                fieldLabel("Username / Email"), usernameField,
                fieldLabel("Password"), pwdRow, strengthBar,
                fieldLabel("Category"), categoryBox,
                fieldLabel("Notes"), notesArea
        );

        if (isEdit) {
            Label metaLbl = new Label("Created: " + TIMESTAMP_FMT.format(existing.getCreatedAt())
                    + "   |   Modified: " + TIMESTAMP_FMT.format(existing.getUpdatedAt()));
            metaLbl.getStyleClass().add("text-muted");
            form.getChildren().add(metaLbl);
        }

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(cancelBtn);
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button(isEdit ? "Save Changes" : "Save Credential");
        saveBtn.getStyleClass().add("btn-primary");
        Icons.applyButtonPressEffect(saveBtn);
        saveBtn.setOnAction(e -> {
            char[] pwdChars = pwdHidden.getText().toCharArray();
            try {
                Credential target = isEdit ? existing : new Credential();
                target.setSiteName(siteNameField.getText());
                target.setSiteUrl(siteUrlField.getText());
                target.setUsername(usernameField.getText());
                target.setPassword(pwdChars);
                target.setCategory(categoryBox.getValue());
                target.setNotes(notesArea.getText());

                if (isEdit) {
                    vaultService.updateCredential(target);
                    showStatus("Updated credential for " + target.getSiteName() + ".", false);
                } else {
                    vaultService.addCredential(target);
                    showStatus("Added credential for " + target.getSiteName() + ".", false);
                }
                modal.close();
                reloadCredentials();
            } catch (IllegalArgumentException | SQLException ex) {
                errorLabel.setText(ex.getMessage());
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
            } finally {
                Arrays.fill(pwdChars, '\0');
            }
        });

        HBox actions = new HBox(10, cancelBtn, saveBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        form.getChildren().addAll(errorLabel, actions);
        form.getStyleClass().add("glass-dialog");
        form.setPadding(new Insets(24));
        form.setPrefWidth(490);

        Scene scene = new Scene(form);
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/styles/vaultx.css")).toExternalForm());
        modal.setScene(scene);
        Icons.animateDialogIn(form);
        modal.showAndWait();
    }

    private void openUrlInBrowser(String rawUrl) {
        if (!ValidationUtils.isValidUrl(rawUrl) || ValidationUtils.isNullOrBlank(rawUrl)) {
            showStatus("Enter a valid website URL before opening.", true);
            return;
        }
        String normalized = ValidationUtils.normalizeUrl(rawUrl);
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(normalized));
            } else {
                showStatus("Desktop browser launch is not supported on this system.", true);
            }
        } catch (Exception e) {
            showStatus("Unable to open URL: " + e.getMessage(), true);
        }
    }

    private Label fieldLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("section-header");
        return lbl;
    }

    private void showStatus(String msg, boolean isError) {
        statusBanner.setText(msg);
        statusBanner.getStyleClass().removeAll("text-status-ok", "text-alert");
        statusBanner.getStyleClass().add(isError ? "text-alert" : "text-status-ok");
        statusBanner.setVisible(true);
        statusBanner.setManaged(true);
        Icons.fadeIn(statusBanner);
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }
}
