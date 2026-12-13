package com.vaultx.components;

import com.vaultx.services.PasswordService;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Flat, minimalist password strength indicator bar with score and label.
 */
public class PasswordStrengthBar extends VBox {

    private final Region fillBar;
    private final StackPane trackPane;
    private final Label statusLabel;
    private final Label scoreLabel;

    public PasswordStrengthBar() {
        setSpacing(6);

        trackPane = new StackPane();
        trackPane.setAlignment(Pos.CENTER_LEFT);
        trackPane.setPrefHeight(6);
        trackPane.setMinHeight(6);
        trackPane.setMaxHeight(6);
        trackPane.setStyle("-fx-background-color: #303239; -fx-background-radius: 3;");

        fillBar = new Region();
        fillBar.setPrefHeight(6);
        fillBar.setMinHeight(6);
        fillBar.setMaxHeight(6);
        fillBar.setMaxWidth(0);
        fillBar.setStyle("-fx-background-color: #E06C75; -fx-background-radius: 3;");

        trackPane.getChildren().add(fillBar);

        statusLabel = new Label("Enter a password");
        statusLabel.getStyleClass().add("text-muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        scoreLabel = new Label("0 / 100");
        scoreLabel.getStyleClass().add("text-muted");

        HBox infoRow = new HBox(8, statusLabel, spacer, scoreLabel);
        infoRow.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(trackPane, infoRow);

        trackPane.widthProperty().addListener((obs, oldW, newW) -> updateFillWidth());
    }

    private int currentScore = 0;

    public void update(PasswordService.PasswordAnalysis analysis) {
        if (analysis == null) {
            currentScore = 0;
            statusLabel.setText("Enter a password");
            scoreLabel.setText("0 / 100");
            fillBar.setStyle("-fx-background-color: #303239; -fx-background-radius: 3;");
            updateFillWidth();
            return;
        }

        currentScore = Math.max(0, Math.min(100, analysis.score()));
        statusLabel.setText(analysis.level().getDisplayName());
        scoreLabel.setText(currentScore + " / 100");

        String color;
        if (currentScore < 40) {
            color = "#E06C75";
            statusLabel.setStyle("-fx-text-fill: #E06C75; -fx-font-size: 12px;");
        } else if (currentScore < 70) {
            color = "#E5B45F";
            statusLabel.setStyle("-fx-text-fill: #E5B45F; -fx-font-size: 12px;");
        } else {
            color = "#55B887";
            statusLabel.setStyle("-fx-text-fill: #55B887; -fx-font-size: 12px;");
        }

        fillBar.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 3;");
        updateFillWidth();
    }

    private void updateFillWidth() {
        double trackWidth = trackPane.getWidth();
        if (trackWidth > 0) {
            double target = (currentScore / 100.0) * trackWidth;
            fillBar.setPrefWidth(target);
            fillBar.setMaxWidth(target);
        }
    }
}
