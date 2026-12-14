package com.vaultx.components;

import com.vaultx.models.Credential;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Clean dark-glass credential row with masked password, hover lift, and quick actions.
 */
public class CredentialCard extends HBox {

    private boolean passwordVisible = false;

    public CredentialCard(Credential credential,
                          Consumer<Credential> onCopyUsername,
                          Consumer<Credential> onCopyPassword,
                          Consumer<Credential> onViewEdit,
                          Consumer<Credential> onDelete) {
        getStyleClass().add("credential-row");
        setPadding(new Insets(12, 16, 12, 16));
        setSpacing(14);
        setAlignment(Pos.CENTER_LEFT);
        Icons.applyCardHoverLift(this);

        Label siteLabel = new Label(credential.getSiteName());
        siteLabel.getStyleClass().add("section-header");

        Label categoryBadge = new Label(credential.getCategory());
        categoryBadge.getStyleClass().add("badge");

        HBox titleRow = new HBox(8, siteLabel, categoryBadge);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label usernameLabel = new Label(credential.getUsername());
        usernameLabel.getStyleClass().add("text-secondary");

        Label passwordLabel = new Label("••••••••••••");
        passwordLabel.getStyleClass().addAll("text-muted", "monospace-text");

        VBox infoBox = new VBox(3, titleRow, usernameLabel, passwordLabel);
        HBox.setHgrow(infoBox, Priority.ALWAYS);

        Button toggleBtn = new Button("Show");
        toggleBtn.getStyleClass().add("btn-ghost");
        Icons.applyButtonPressEffect(toggleBtn);
        toggleBtn.setOnAction(e -> {
            passwordVisible = !passwordVisible;
            if (passwordVisible) {
                passwordLabel.setText(credential.getPasswordAsString());
                toggleBtn.setText("Hide");
                toggleBtn.getStyleClass().add("text-mint");
            } else {
                passwordLabel.setText("••••••••••••");
                toggleBtn.setText("Show");
                toggleBtn.getStyleClass().remove("text-mint");
            }
        });

        Button copyUserBtn = new Button("Copy User");
        copyUserBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(copyUserBtn);
        copyUserBtn.setOnAction(e -> onCopyUsername.accept(credential));

        Button copyPassBtn = new Button("Copy Pass");
        copyPassBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(copyPassBtn);
        copyPassBtn.setOnAction(e -> onCopyPassword.accept(credential));

        Button editBtn = new Button("Edit");
        editBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(editBtn);
        editBtn.setOnAction(e -> onViewEdit.accept(credential));

        Button deleteBtn = new Button("Delete");
        deleteBtn.getStyleClass().add("btn-ghost");
        Icons.applyButtonPressEffect(deleteBtn);
        deleteBtn.setOnAction(e -> onDelete.accept(credential));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.SOMETIMES);

        HBox actions = new HBox(8, toggleBtn, copyUserBtn, copyPassBtn, editBtn, deleteBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(infoBox, spacer, actions);
    }
}
