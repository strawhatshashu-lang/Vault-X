package com.vaultx.controllers;

import com.vaultx.components.Sidebar;
import com.vaultx.models.Credential;
import com.vaultx.services.PasswordService;
import com.vaultx.services.VaultService;
import com.vaultx.utils.ClipboardManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dashboard displaying real-time vault statistics, password health overview,
 * recently added/updated credentials, and quick actions.
 */
public class DashboardController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy").withZone(ZoneId.systemDefault());

    private final VaultService vaultService;
    private final PasswordService passwordService;
    private final ClipboardManager clipboardManager;
    private final Consumer<Sidebar.NavItem> onNavigate;
    private final Runnable onQuickAddCredential;

    public DashboardController(VaultService vaultService,
                               PasswordService passwordService,
                               ClipboardManager clipboardManager,
                               Consumer<Sidebar.NavItem> onNavigate,
                               Runnable onQuickAddCredential) {
        this.vaultService = vaultService;
        this.passwordService = passwordService;
        this.clipboardManager = clipboardManager;
        this.onNavigate = onNavigate;
        this.onQuickAddCredential = onQuickAddCredential;
    }

    public Parent createView() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(28));
        content.getStyleClass().add("app-background");

        Label title = new Label("Dashboard");
        title.getStyleClass().add("title-large");

        Label welcome = new Label("Welcome back. Your vault is unlocked and encrypted with AES-256-GCM.");
        welcome.getStyleClass().add("text-secondary");

        VBox headerBox = new VBox(4, title, welcome);

        List<Credential> credentials;
        String loadError = null;
        try {
            credentials = vaultService.getAllCredentials();
        } catch (SQLException | RuntimeException e) {
            credentials = List.of();
            loadError = "Unable to load vault statistics: " + e.getMessage();
        }

        PasswordService.VaultHealthSummary health = passwordService.analyzeVaultHealth(credentials);

        // Stat cards row
        HBox statsRow = new HBox(14,
                createStatCard("Total Accounts", String.valueOf(health.totalCount()), "Saved credentials", "text-primary"),
                createStatCard("Strong Passwords", String.valueOf(health.strongCount()), "Score 70+ / 100", "text-success"),
                createStatCard("Weak Passwords", String.valueOf(health.weakCount()), "Needs attention", health.weakCount() > 0 ? "text-error" : "text-secondary"),
                createStatCard("Reused Passwords", String.valueOf(health.reusedCount()), "Shared across sites", health.reusedCount() > 0 ? "text-warning" : "text-secondary")
        );

        // Quick Actions card
        VBox quickActionsCard = new VBox(12);
        quickActionsCard.getStyleClass().add("card");
        quickActionsCard.setPadding(new Insets(18));

        Label qaTitle = new Label("Quick Actions");
        qaTitle.getStyleClass().add("section-header");

        Button addBtn = new Button("+ Add Credential");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> onQuickAddCredential.run());

        Button genBtn = new Button("Generate Password");
        genBtn.getStyleClass().add("btn-secondary");
        genBtn.setOnAction(e -> onNavigate.accept(Sidebar.NavItem.GENERATOR));

        Button checkBtn = new Button("Analyze Password Strength");
        checkBtn.getStyleClass().add("btn-secondary");
        checkBtn.setOnAction(e -> onNavigate.accept(Sidebar.NavItem.CHECKER));

        HBox qaButtons = new HBox(10, addBtn, genBtn, checkBtn);
        quickActionsCard.getChildren().addAll(qaTitle, qaButtons);

        // Password Health Overview card
        VBox healthCard = new VBox(10);
        healthCard.getStyleClass().add("card");
        healthCard.setPadding(new Insets(18));

        Label healthTitle = new Label("Password Health Overview");
        healthTitle.getStyleClass().add("section-header");

        String healthSummaryText;
        String healthBadgeClass;
        if (health.totalCount() == 0) {
            healthSummaryText = "Your vault is empty. Add your first credential to start tracking password health.";
            healthBadgeClass = "badge";
        } else if (health.weakCount() == 0 && health.reusedCount() == 0) {
            healthSummaryText = "All saved passwords are strong and unique.";
            healthBadgeClass = "badge-success";
        } else {
            healthSummaryText = String.format(
                    "%d weak and %d reused password(s) detected. Update them in My Vault using the Password Generator.",
                    health.weakCount(), health.reusedCount());
            healthBadgeClass = "badge-warning";
        }

        Label healthStatus = new Label(health.totalCount() == 0 ? "No Data"
                : (health.weakCount() == 0 && health.reusedCount() == 0 ? "Healthy" : "Action Recommended"));
        healthStatus.getStyleClass().add(healthBadgeClass);

        Label healthDesc = new Label(healthSummaryText);
        healthDesc.getStyleClass().add("text-secondary");
        healthDesc.setWrapText(true);

        HBox healthHeader = new HBox(10, healthTitle, healthStatus);
        healthHeader.setAlignment(Pos.CENTER_LEFT);
        healthCard.getChildren().addAll(healthHeader, healthDesc);

        // Recent Credentials card
        VBox recentCard = new VBox(12);
        recentCard.getStyleClass().add("card");
        recentCard.setPadding(new Insets(18));

        Label recentTitle = new Label("Recently Updated Credentials");
        recentTitle.getStyleClass().add("section-header");

        Button viewAllBtn = new Button("Open My Vault");
        viewAllBtn.getStyleClass().add("btn-ghost");
        viewAllBtn.setOnAction(e -> onNavigate.accept(Sidebar.NavItem.VAULT));

        Region recentSpacer = new Region();
        HBox.setHgrow(recentSpacer, Priority.ALWAYS);
        HBox recentHeader = new HBox(10, recentTitle, recentSpacer, viewAllBtn);
        recentHeader.setAlignment(Pos.CENTER_LEFT);
        recentCard.getChildren().add(recentHeader);

        if (credentials.isEmpty()) {
            Label emptyLbl = new Label("No credentials saved yet.");
            emptyLbl.getStyleClass().add("text-muted");
            recentCard.getChildren().add(emptyLbl);
        } else {
            int limit = Math.min(5, credentials.size());
            for (int i = 0; i < limit; i++) {
                Credential c = credentials.get(i);
                recentCard.getChildren().add(createRecentRow(c));
            }
        }

        content.getChildren().addAll(headerBox, statsRow, quickActionsCard, healthCard, recentCard);

        if (loadError != null) {
            Label errLbl = new Label(loadError);
            errLbl.getStyleClass().add("text-error");
            content.getChildren().add(errLbl);
        }

        vaultService.clearCredentialsInMemory(credentials);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("app-background");
        return scrollPane;
    }

    private VBox createStatCard(String title, String value, String subtitle, String valueStyleClass) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16));
        HBox.setHgrow(card, Priority.ALWAYS);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("text-secondary");

        Label valueLbl = new Label(value);
        valueLbl.getStyleClass().addAll("stat-value", valueStyleClass);

        Label subLbl = new Label(subtitle);
        subLbl.getStyleClass().add("text-muted");

        card.getChildren().addAll(titleLbl, valueLbl, subLbl);
        return card;
    }

    private HBox createRecentRow(Credential cred) {
        HBox row = new HBox(12);
        row.getStyleClass().add("elevated-surface");
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setAlignment(Pos.CENTER_LEFT);

        Label site = new Label(cred.getSiteName());
        site.getStyleClass().add("section-header");

        Label user = new Label(cred.getUsername());
        user.getStyleClass().add("text-secondary");

        VBox info = new VBox(2, site, user);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label cat = new Label(cred.getCategory());
        cat.getStyleClass().add("badge");

        Label date = new Label(DATE_FORMAT.format(cred.getUpdatedAt()));
        date.getStyleClass().add("text-muted");

        String pwdCopy = cred.getPasswordAsString();
        Button copyBtn = new Button("Copy Password");
        copyBtn.getStyleClass().add("btn-secondary");
        copyBtn.setOnAction(e -> clipboardManager.copyWithAutoClear(pwdCopy));

        row.getChildren().addAll(info, cat, date, copyBtn);
        return row;
    }
}
