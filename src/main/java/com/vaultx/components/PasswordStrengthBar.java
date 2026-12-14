package com.vaultx.components;

import com.vaultx.services.PasswordService;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Color-coded password strength indicator bar (Red / Yellow / Mint Green)
 * with smooth animated width transitions.
 */
public class PasswordStrengthBar extends VBox {

    private final Region fillBar;
    private final StackPane trackPane;
    private final Label statusLabel;
    private final Label scoreLabel;
    private int currentScore = 0;
    private Timeline widthTimeline;

    public PasswordStrengthBar() {
        setSpacing(6);

        trackPane = new StackPane();
        trackPane.setAlignment(Pos.CENTER_LEFT);
        trackPane.setPrefHeight(6);
        trackPane.setMinHeight(6);
        trackPane.setMaxHeight(6);
        trackPane.setStyle("-fx-background-color: #303338; -fx-background-radius: 3;");

        fillBar = new Region();
        fillBar.setPrefHeight(6);
        fillBar.setMinHeight(6);
        fillBar.setMaxHeight(6);
        fillBar.setPrefWidth(0);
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
        trackPane.widthProperty().addListener((obs, oldW, newW) -> updateFillWidth(false));
    }

    public void update(PasswordService.PasswordAnalysis analysis) {
        if (analysis == null) {
            currentScore = 0;
            statusLabel.setText("Enter a password");
            statusLabel.setStyle("-fx-text-fill: #71717A; -fx-font-size: 11px;");
            scoreLabel.setText("0 / 100");
            fillBar.setStyle("-fx-background-color: #303338; -fx-background-radius: 3;");
            updateFillWidth(true);
            return;
        }

        currentScore = Math.max(0, Math.min(100, analysis.score()));
        statusLabel.setText(analysis.level().getDisplayName());
        scoreLabel.setText(currentScore + " / 100");

        String color;
        if (currentScore < 45) {
            color = "#E06C75"; // Red
        } else if (currentScore < 70) {
            color = "#E5B45F"; // Yellow / Amber
        } else {
            color = "#52B788"; // Mint Green
        }

        statusLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        fillBar.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 3;");
        updateFillWidth(true);
    }

    private void updateFillWidth(boolean animate) {
        double trackWidth = trackPane.getWidth();
        if (trackWidth <= 0) {
            return;
        }
        double target = (currentScore / 100.0) * trackWidth;
        if (widthTimeline != null) {
            widthTimeline.stop();
        }
        if (!animate) {
            fillBar.setPrefWidth(target);
            fillBar.setMaxWidth(target);
            return;
        }
        widthTimeline = new Timeline(
                new KeyFrame(Duration.millis(200),
                        new KeyValue(fillBar.prefWidthProperty(), target, Interpolator.EASE_OUT),
                        new KeyValue(fillBar.maxWidthProperty(), target, Interpolator.EASE_OUT))
        );
        widthTimeline.play();
    }
}
