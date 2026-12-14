package com.vaultx.components;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.util.Duration;

/**
 * Minimal outline SVG icons for navigation and smooth JavaFX micro-animation helpers.
 */
public final class Icons {

    public static final String NEUTRAL_ICON_HEX = "#A1A1AA";
    public static final String MINT_ICON_HEX = "#52B788";

    private Icons() {
    }

    public static SVGPath shield(double scale, String hexColor) {
        return outline("M12 2L4 5v6c0 5.25 3.4 10.15 8 11.4 4.6-1.25 8-6.15 8-11.4V5l-8-3z", scale, hexColor);
    }

    public static SVGPath dashboard(double scale, String hexColor) {
        return outline("M3 3h8v8H3V3zm10 0h8v5h-8V3zM3 13h8v8H3v-8zm10 7v-9h8v9h-8z", scale, hexColor);
    }

    public static SVGPath vault(double scale, String hexColor) {
        return outline("M4 5h16a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zm8 5a2 2 0 1 0 0 4 2 2 0 0 0 0-4z", scale, hexColor);
    }

    public static SVGPath key(double scale, String hexColor) {
        return outline("M15 7a4 4 0 1 1-3.46 6L5 19.5V21h2.5v-2H10v-2.5l1.54-1.54A4 4 0 0 1 15 7z", scale, hexColor);
    }

    public static SVGPath checkShield(double scale, String hexColor) {
        return outline("M12 2L4 5v6c0 5.25 3.4 10.15 8 11.4 4.6-1.25 8-6.15 8-11.4V5l-8-3zm-2 11l3-3m-3 3l-1.5-1.5", scale, hexColor);
    }

    public static SVGPath settings(double scale, String hexColor) {
        return outline("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm0-5v2m0 14v2m9-9h-2M5 12H3m15.36-6.36l-1.41 1.41M7.05 16.95l-1.41 1.41m12.72 0l-1.41-1.41M7.05 7.05L5.64 5.64", scale, hexColor);
    }

    public static SVGPath lock(double scale, String hexColor) {
        return outline("M5 11h14v9H5v-9zm3 0V7a4 4 0 0 1 8 0v4", scale, hexColor);
    }

    private static SVGPath outline(String pathData, double scale, String hexColor) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.setFill(Color.TRANSPARENT);
        svg.setStroke(Color.web(hexColor));
        svg.setStrokeWidth(1.65);
        svg.setStrokeLineCap(StrokeLineCap.ROUND);
        svg.setStrokeLineJoin(StrokeLineJoin.ROUND);
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        return svg;
    }

    public static void applyCardHoverLift(Node node) {
        node.setOnMouseEntered(e -> {
            TranslateTransition lift = new TranslateTransition(Duration.millis(180), node);
            lift.setInterpolator(Interpolator.EASE_OUT);
            lift.setToY(-2);
            lift.play();
        });
        node.setOnMouseExited(e -> {
            TranslateTransition drop = new TranslateTransition(Duration.millis(200), node);
            drop.setInterpolator(Interpolator.EASE_BOTH);
            drop.setToY(0);
            drop.play();
        });
    }

    public static void applyButtonPressEffect(ButtonBase button) {
        button.setOnMousePressed(e -> {
            ScaleTransition press = new ScaleTransition(Duration.millis(90), button);
            press.setInterpolator(Interpolator.EASE_OUT);
            press.setToX(0.97);
            press.setToY(0.97);
            press.play();
        });
        button.setOnMouseReleased(e -> {
            ScaleTransition release = new ScaleTransition(Duration.millis(130), button);
            release.setInterpolator(Interpolator.EASE_OUT);
            release.setToX(1.0);
            release.setToY(1.0);
            release.play();
        });
    }

    public static void fadeIn(Node node) {
        node.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(220), node);
        ft.setInterpolator(Interpolator.EASE_OUT);
        ft.setFromValue(0.0);
        ft.setToValue(1.0);
        ft.play();
    }

    public static void animateDialogIn(Node node) {
        node.setOpacity(0);
        node.setScaleX(0.96);
        node.setScaleY(0.96);

        FadeTransition fade = new FadeTransition(Duration.millis(220), node);
        fade.setInterpolator(Interpolator.EASE_OUT);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);

        ScaleTransition scale = new ScaleTransition(Duration.millis(220), node);
        scale.setInterpolator(Interpolator.EASE_OUT);
        scale.setFromX(0.96);
        scale.setFromY(0.96);
        scale.setToX(1.0);
        scale.setToY(1.0);

        fade.play();
        scale.play();
    }
}
