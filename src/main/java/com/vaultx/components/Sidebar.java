package com.vaultx.components;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reusable left navigation sidebar for the unlocked VaultX workspace.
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

    private final Map<NavItem, Button> navButtons = new EnumMap<>(NavItem.class);

    public Sidebar(Consumer<NavItem> onNavigate, Runnable onLockVault) {
        getStyleClass().add("sidebar");
        setPrefWidth(220);
        setMinWidth(220);
        setPadding(new Insets(20, 14, 20, 14));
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
            Button btn = new Button(item.getLabel());
            btn.getStyleClass().add("nav-button");
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setOnAction(e -> {
                setActive(item);
                onNavigate.accept(item);
            });
            navButtons.put(item, btn);
            getChildren().add(btn);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Separator bottomSep = new Separator();
        bottomSep.setPadding(new Insets(8, 0, 8, 0));

        Button lockBtn = new Button("Lock Vault");
        lockBtn.getStyleClass().add("nav-button-danger");
        lockBtn.setMaxWidth(Double.MAX_VALUE);
        lockBtn.setOnAction(e -> onLockVault.run());

        getChildren().addAll(spacer, bottomSep, lockBtn);
        setActive(NavItem.DASHBOARD);
    }

    public void setActive(NavItem activeItem) {
        for (Map.Entry<NavItem, Button> entry : navButtons.entrySet()) {
            Button btn = entry.getValue();
            btn.getStyleClass().remove("nav-button-active");
            if (entry.getKey() == activeItem) {
                btn.getStyleClass().add("nav-button-active");
            }
        }
    }
}
