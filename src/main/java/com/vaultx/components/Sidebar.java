package com.vaultx.components;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Charcoal navigation sidebar with minimal outline icons, subtle MSU-green glass
 * active state, and a smooth mint-green selection indicator.
 */
public class Sidebar extends VBox {

    public enum NavItem {
        DASHBOARD("Dashboard"),
        VAULT("My Vault"),
        GENERATOR("Password Generator"),
        CHECKER("Password Checker"),
        SETTINGS("Settings");

        private final String label;

        NavItem(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private record NavRow(HBox container, Region indicator, SVGPath icon, Label textLabel) {
    }

    private final Map<NavItem, NavRow> navRows = new EnumMap<>(NavItem.class);

    public Sidebar(Consumer<NavItem> onNavigate, Runnable onLockVault) {
        getStyleClass().add("sidebar");
        setPrefWidth(232);
        setMinWidth(232);
        setPadding(new Insets(22, 14, 20, 14));
        setSpacing(6);

        Label brandLabel = new Label("VaultX");
        brandLabel.getStyleClass().add("sidebar-brand");

        Label subtitleLabel = new Label("Local Encrypted Vault");
        subtitleLabel.getStyleClass().add("text-muted");

        VBox brandBox = new VBox(2, brandLabel, subtitleLabel);
        brandBox.setPadding(new Insets(0, 8, 14, 8));

        Separator topSep = new Separator();
        topSep.setPadding(new Insets(0, 0, 10, 0));

        getChildren().addAll(brandBox, topSep);

        for (NavItem item : NavItem.values()) {
            NavRow row = createNavRow(item, onNavigate);
            navRows.put(item, row);
            getChildren().add(row.container());
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Separator bottomSep = new Separator();
        bottomSep.setPadding(new Insets(8, 0, 8, 0));

        SVGPath lockIcon = Icons.lock(0.75, Icons.NEUTRAL_ICON_HEX);
        StackPane lockIconWrap = new StackPane(lockIcon);
        lockIconWrap.setMinWidth(22);

        Button lockBtn = new Button("Lock Vault", lockIconWrap);
        lockBtn.getStyleClass().add("nav-button-lock");
        lockBtn.setGraphicTextGap(10);
        lockBtn.setMaxWidth(Double.MAX_VALUE);
        Icons.applyButtonPressEffect(lockBtn);
        lockBtn.setOnAction(e -> onLockVault.run());

        getChildren().addAll(spacer, bottomSep, lockBtn);
        setActive(NavItem.DASHBOARD);
    }

    private NavRow createNavRow(NavItem item, Consumer<NavItem> onNavigate) {
        Region indicator = new Region();
        indicator.setPrefWidth(3);
        indicator.setMinWidth(3);
        indicator.setMaxWidth(3);
        indicator.setPrefHeight(18);
        indicator.setMaxHeight(18);
        indicator.setStyle("-fx-background-color: #52B788; -fx-background-radius: 2;");
        indicator.setOpacity(0.0);

        SVGPath icon = switch (item) {
            case DASHBOARD -> Icons.dashboard(0.75, Icons.NEUTRAL_ICON_HEX);
            case VAULT -> Icons.vault(0.75, Icons.NEUTRAL_ICON_HEX);
            case GENERATOR -> Icons.key(0.75, Icons.NEUTRAL_ICON_HEX);
            case CHECKER -> Icons.checkShield(0.75, Icons.NEUTRAL_ICON_HEX);
            case SETTINGS -> Icons.settings(0.75, Icons.NEUTRAL_ICON_HEX);
        };
        StackPane iconWrap = new StackPane(icon);
        iconWrap.setMinWidth(22);

        Label label = new Label(item.getLabel());
        label.getStyleClass().add("nav-button");
        label.setPadding(new Insets(9, 8, 9, 2));

        HBox row = new HBox(8, indicator, iconWrap, label);
        row.getStyleClass().add("nav-item-box");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 10, 0, 4));
        row.setOnMouseClicked(e -> {
            setActive(item);
            onNavigate.accept(item);
        });

        return new NavRow(row, indicator, icon, label);
    }

    public void setActive(NavItem activeItem) {
        for (Map.Entry<NavItem, NavRow> entry : navRows.entrySet()) {
            boolean selected = entry.getKey() == activeItem;
            NavRow row = entry.getValue();

            row.container().getStyleClass().remove("nav-item-active");
            row.textLabel().getStyleClass().remove("nav-button-active-text");

            if (selected) {
                row.container().getStyleClass().add("nav-item-active");
                row.textLabel().getStyleClass().add("nav-button-active-text");
                row.icon().setStroke(Color.web(Icons.MINT_ICON_HEX));

                FadeTransition fade = new FadeTransition(Duration.millis(200), row.indicator());
                fade.setInterpolator(Interpolator.EASE_OUT);
                fade.setToValue(1.0);
                ScaleTransition scale = new ScaleTransition(Duration.millis(200), row.indicator());
                scale.setInterpolator(Interpolator.EASE_OUT);
                scale.setFromY(0.35);
                scale.setToY(1.0);
                fade.play();
                scale.play();
            } else {
                row.icon().setStroke(Color.web(Icons.NEUTRAL_ICON_HEX));
                row.indicator().setOpacity(0.0);
            }
        }
    }
}
