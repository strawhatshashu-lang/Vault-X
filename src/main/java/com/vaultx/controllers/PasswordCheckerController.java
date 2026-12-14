package com.vaultx.controllers;

import com.vaultx.components.Icons;
import com.vaultx.components.PasswordStrengthBar;
import com.vaultx.config.AppConfig;
import com.vaultx.services.PasswordService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Arrays;

/**
 * Local password strength analyzer with color-coded strength feedback
 * (red / yellow / green) and optional HIBP k-anonymity breach check.
 */
public class PasswordCheckerController {

    private final PasswordService passwordService;
    private final AppConfig appConfig;

    public PasswordCheckerController(PasswordService passwordService, AppConfig appConfig) {
        this.passwordService = passwordService;
        this.appConfig = appConfig;
    }

    public Parent createView() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28));
        content.getStyleClass().add("app-background");

        Label title = new Label("Password Strength Checker");
        title.getStyleClass().add("title-large");

        Label subtitle = new Label("Analyze password strength locally. Passwords are never transmitted to any external API.");
        subtitle.getStyleClass().add("text-secondary");

        VBox header = new VBox(4, title, subtitle);

        // Input card
        VBox inputCard = new VBox(12);
        inputCard.getStyleClass().add("glass-card");
        inputCard.setPadding(new Insets(20));

        Label inputLabel = new Label("Password to Analyze");
        inputLabel.getStyleClass().add("title-medium");

        PasswordField pwdHidden = new PasswordField();
        pwdHidden.setPromptText("Type or paste a password to evaluate...");
        TextField pwdVisible = new TextField();
        pwdVisible.setPromptText("Type or paste a password to evaluate...");
        pwdVisible.setVisible(false);
        pwdVisible.setManaged(false);
        pwdVisible.textProperty().bindBidirectional(pwdHidden.textProperty());

        Button toggleBtn = new Button("Show");
        toggleBtn.getStyleClass().add("btn-secondary");
        toggleBtn.setMinWidth(64);
        Icons.applyButtonPressEffect(toggleBtn);
        toggleBtn.setOnAction(e -> {
            boolean show = !pwdVisible.isVisible();
            pwdVisible.setVisible(show);
            pwdVisible.setManaged(show);
            pwdHidden.setVisible(!show);
            pwdHidden.setManaged(!show);
            toggleBtn.setText(show ? "Hide" : "Show");
        });

        HBox inputRow = new HBox(8, pwdHidden, pwdVisible, toggleBtn);
        HBox.setHgrow(pwdHidden, Priority.ALWAYS);
        HBox.setHgrow(pwdVisible, Priority.ALWAYS);

        PasswordStrengthBar strengthBar = new PasswordStrengthBar();

        Label metricsLabel = new Label("Estimated Entropy: 0.0 bits   |   Estimated Crack Time: —");
        metricsLabel.getStyleClass().add("text-muted");

        inputCard.getChildren().addAll(inputLabel, inputRow, strengthBar, metricsLabel);

        // Feedback card
        VBox feedbackCard = new VBox(12);
        feedbackCard.getStyleClass().add("card");
        feedbackCard.setPadding(new Insets(20));

        Label warningsTitle = new Label("Detected Patterns & Risks");
        warningsTitle.getStyleClass().add("title-medium");
        VBox warningsList = new VBox(4);

        Label suggestionsTitle = new Label("Improvement Suggestions");
        suggestionsTitle.getStyleClass().add("title-medium");
        VBox suggestionsList = new VBox(4);

        feedbackCard.getChildren().addAll(warningsTitle, warningsList, suggestionsTitle, suggestionsList);

        // Optional HIBP k-Anonymity Card
        VBox breachCard = new VBox(10);
        breachCard.getStyleClass().add("card");
        breachCard.setPadding(new Insets(20));

        Label breachTitle = new Label("Optional Breach Check (Have I Been Pwned k-Anonymity)");
        breachTitle.getStyleClass().add("title-medium");

        Label breachDesc = new Label(
                "Opt-in feature: sends only the first 5 characters of the SHA-1 hash to Pwned Passwords. "
                        + "Your password and full hash never leave your device.");
        breachDesc.getStyleClass().add("text-secondary");
        breachDesc.setWrapText(true);

        Button breachBtn = new Button("Check Known Breaches");
        breachBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(breachBtn);
        breachBtn.setDisable(!appConfig.isHibpCheckEnabled());

        Label breachResult = new Label(appConfig.isHibpCheckEnabled()
                ? "Click to check if this password appears in public data breaches."
                : "Disabled. Enable 'Opt-in Breach Check' in Settings to use this feature.");
        breachResult.getStyleClass().add("text-muted");
        breachResult.setWrapText(true);

        HBox breachActions = new HBox(12, breachBtn, breachResult);
        breachActions.setAlignment(Pos.CENTER_LEFT);
        breachCard.getChildren().addAll(breachTitle, breachDesc, breachActions);

        breachBtn.setOnAction(e -> {
            char[] chars = pwdHidden.getText().toCharArray();
            if (chars.length == 0) {
                breachResult.setText("Enter a password first.");
                return;
            }
            breachBtn.setDisable(true);
            breachResult.setText("Checking k-anonymity range...");
            Task<Integer> task = new Task<>() {
                @Override
                protected Integer call() throws Exception {
                    try {
                        return passwordService.checkBreachKAnonymity(chars);
                    } finally {
                        Arrays.fill(chars, '\0');
                    }
                }
            };
            task.setOnSucceeded(ev -> {
                breachBtn.setDisable(false);
                int hits = task.getValue();
                if (hits > 0) {
                    breachResult.setText("Warning: Found " + hits + " time(s) in known breaches. Do not use.");
                    breachResult.setStyle("-fx-text-fill: #E06C75;");
                } else {
                    breachResult.setText("Not found in the Pwned Passwords dataset.");
                    breachResult.setStyle("-fx-text-fill: #52B788;");
                }
            });
            task.setOnFailed(ev -> {
                breachBtn.setDisable(false);
                breachResult.setText("Breach check failed: " + task.getException().getMessage());
                breachResult.setStyle("-fx-text-fill: #E5B45F;");
            });
            Thread t = new Thread(task, "vaultx-hibp-check");
            t.setDaemon(true);
            t.start();
        });

        Runnable updateAnalysis = () -> {
            char[] chars = pwdHidden.getText() != null ? pwdHidden.getText().toCharArray() : new char[0];
            try {
                PasswordService.PasswordAnalysis analysis = passwordService.analyze(chars);
                strengthBar.update(analysis);
                metricsLabel.setText(String.format(
                        "Estimated Entropy: %.1f bits   |   Estimated Crack Time: %s",
                        analysis.estimatedEntropyBits(),
                        analysis.estimatedCrackTime()
                ));

                warningsList.getChildren().clear();
                if (analysis.warnings().isEmpty()) {
                    Label ok = new Label("No obvious weak patterns detected.");
                    ok.getStyleClass().add("text-status-ok");
                    warningsList.getChildren().add(ok);
                } else {
                    for (String w : analysis.warnings()) {
                        Label lbl = new Label("• " + w);
                        lbl.setStyle("-fx-text-fill: #E5B45F; -fx-font-size: 12px;");
                        lbl.setWrapText(true);
                        warningsList.getChildren().add(lbl);
                    }
                }

                suggestionsList.getChildren().clear();
                for (String s : analysis.suggestions()) {
                    Label lbl = new Label("• " + s);
                    lbl.getStyleClass().add("text-secondary");
                    lbl.setWrapText(true);
                    suggestionsList.getChildren().add(lbl);
                }
            } finally {
                Arrays.fill(chars, '\0');
            }
        };

        pwdHidden.textProperty().addListener((obs, o, n) -> updateAnalysis.run());
        updateAnalysis.run();

        content.getChildren().addAll(header, inputCard, feedbackCard, breachCard);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("app-background");
        return scrollPane;
    }
}
