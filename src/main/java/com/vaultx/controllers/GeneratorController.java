package com.vaultx.controllers;

import com.vaultx.components.Icons;
import com.vaultx.components.PasswordStrengthBar;
import com.vaultx.services.GeneratorService;
import com.vaultx.services.PasswordService;
import com.vaultx.utils.ClipboardManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Arrays;

/**
 * Password Generator screen with dark charcoal surfaces and mint-green accents.
 */
public class GeneratorController {

    private final GeneratorService generatorService;
    private final PasswordService passwordService;
    private final ClipboardManager clipboardManager;

    public GeneratorController(GeneratorService generatorService,
                               PasswordService passwordService,
                               ClipboardManager clipboardManager) {
        this.generatorService = generatorService;
        this.passwordService = passwordService;
        this.clipboardManager = clipboardManager;
    }

    public Parent createView() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28));
        content.getStyleClass().add("app-background");

        Label title = new Label("Password Generator");
        title.getStyleClass().add("title-large");

        Label subtitle = new Label("Generate cryptographically random passwords using java.security.SecureRandom.");
        subtitle.getStyleClass().add("text-secondary");

        VBox header = new VBox(4, title, subtitle);

        // Output card
        VBox outputCard = new VBox(12);
        outputCard.getStyleClass().add("glass-card");
        outputCard.setPadding(new Insets(20));

        TextField outputField = new TextField();
        outputField.setEditable(false);
        outputField.getStyleClass().add("monospace-text");
        HBox.setHgrow(outputField, Priority.ALWAYS);

        Button copyBtn = new Button("Copy");
        copyBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(copyBtn);

        Button regenBtn = new Button("Regenerate");
        regenBtn.getStyleClass().add("btn-primary");
        Icons.applyButtonPressEffect(regenBtn);

        HBox outputRow = new HBox(10, outputField, copyBtn, regenBtn);
        outputRow.setAlignment(Pos.CENTER_LEFT);

        PasswordStrengthBar strengthBar = new PasswordStrengthBar();

        Label statusLabel = new Label();
        statusLabel.getStyleClass().add("text-status-ok");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        outputCard.getChildren().addAll(outputRow, strengthBar, statusLabel);

        // Options card
        VBox optionsCard = new VBox(16);
        optionsCard.getStyleClass().add("card");
        optionsCard.setPadding(new Insets(20));

        Label lenTitle = new Label("Password Length");
        lenTitle.getStyleClass().add("title-medium");

        Label lenValueLabel = new Label("20 characters");
        lenValueLabel.getStyleClass().add("text-mint");

        Region lenSpacer = new Region();
        HBox.setHgrow(lenSpacer, Priority.ALWAYS);
        HBox lenHeader = new HBox(8, lenTitle, lenSpacer, lenValueLabel);

        Slider lengthSlider = new Slider(GeneratorService.MIN_LENGTH, GeneratorService.MAX_LENGTH, 20);
        lengthSlider.setBlockIncrement(1);
        lengthSlider.setMajorTickUnit(8);
        lengthSlider.setShowTickMarks(false);

        CheckBox upperBox = new CheckBox("Uppercase letters (A–Z)");
        upperBox.setSelected(true);

        CheckBox lowerBox = new CheckBox("Lowercase letters (a–z)");
        lowerBox.setSelected(true);

        CheckBox numbersBox = new CheckBox("Numbers (0–9)");
        numbersBox.setSelected(true);

        CheckBox specialBox = new CheckBox("Special characters (!@#$%...)");
        specialBox.setSelected(true);

        Label validationLabel = new Label();
        validationLabel.getStyleClass().add("text-alert");
        validationLabel.setMaxWidth(Double.MAX_VALUE);
        validationLabel.setVisible(false);
        validationLabel.setManaged(false);

        optionsCard.getChildren().addAll(
                lenHeader, lengthSlider,
                upperBox, lowerBox, numbersBox, specialBox,
                validationLabel
        );

        Runnable generateAction = () -> {
            int length = (int) Math.round(lengthSlider.getValue());
            GeneratorService.Options options = new GeneratorService.Options(
                    length,
                    upperBox.isSelected(),
                    lowerBox.isSelected(),
                    numbersBox.isSelected(),
                    specialBox.isSelected()
            );
            try {
                char[] pwd = generatorService.generate(options);
                try {
                    outputField.setText(new String(pwd));
                    strengthBar.update(passwordService.analyze(pwd));
                    validationLabel.setVisible(false);
                    validationLabel.setManaged(false);
                    regenBtn.setDisable(false);
                    copyBtn.setDisable(false);
                } finally {
                    Arrays.fill(pwd, '\0');
                }
            } catch (IllegalArgumentException ex) {
                outputField.clear();
                strengthBar.update(null);
                validationLabel.setText(ex.getMessage());
                validationLabel.setVisible(true);
                validationLabel.setManaged(true);
                copyBtn.setDisable(true);
            }
        };

        lengthSlider.valueProperty().addListener((obs, o, n) -> {
            int val = (int) Math.round(n.doubleValue());
            lenValueLabel.setText(val + " characters");
            generateAction.run();
        });

        upperBox.setOnAction(e -> generateAction.run());
        lowerBox.setOnAction(e -> generateAction.run());
        numbersBox.setOnAction(e -> generateAction.run());
        specialBox.setOnAction(e -> generateAction.run());
        regenBtn.setOnAction(e -> {
            generateAction.run();
            statusLabel.setVisible(false);
            statusLabel.setManaged(false);
        });

        copyBtn.setOnAction(e -> {
            String text = outputField.getText();
            if (!text.isEmpty()) {
                clipboardManager.copyWithAutoClear(text);
                statusLabel.setText("Password copied to clipboard (auto-clears).");
                statusLabel.setVisible(true);
                statusLabel.setManaged(true);
                Icons.fadeIn(statusLabel);
            }
        });

        generateAction.run();

        content.getChildren().addAll(header, outputCard, optionsCard);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("app-background");
        return scrollPane;
    }
}
