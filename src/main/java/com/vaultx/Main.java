package com.vaultx;

import com.vaultx.components.Sidebar;
import com.vaultx.config.AppConfig;
import com.vaultx.controllers.DashboardController;
import com.vaultx.controllers.GeneratorController;
import com.vaultx.controllers.LoginController;
import com.vaultx.controllers.PasswordCheckerController;
import com.vaultx.controllers.SettingsController;
import com.vaultx.controllers.VaultController;
import com.vaultx.database.CredentialRepository;
import com.vaultx.database.DatabaseManager;
import com.vaultx.database.VaultRepository;
import com.vaultx.security.EncryptionService;
import com.vaultx.security.KeyDerivationService;
import com.vaultx.security.SecureRandomService;
import com.vaultx.services.AuthService;
import com.vaultx.services.GeneratorService;
import com.vaultx.services.PasswordService;
import com.vaultx.services.VaultService;
import com.vaultx.utils.ClipboardManager;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.Objects;

/**
 * Entry point for the VaultX desktop password manager.
 * Wires dependencies, initializes the local SQLite database, manages screen navigation,
 * and enforces auto-lock inactivity and clean shutdown locking.
 */
public class Main extends Application {

    private AppConfig appConfig;
    private DatabaseManager databaseManager;
    private VaultRepository vaultRepository;
    private AuthService authService;
    private VaultService vaultService;
    private PasswordService passwordService;
    private GeneratorService generatorService;
    private ClipboardManager clipboardManager;

    private Stage primaryStage;
    private Scene mainScene;
    private BorderPane unlockedShell;
    private Sidebar sidebar;
    private VaultController activeVaultController;
    private PauseTransition autoLockTimer;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        initializeDependencies();

        try {
            databaseManager.initializeSchema();
            vaultRepository.loadAppSettings(appConfig);
        } catch (SQLException e) {
            showFatalError("Database Initialization Error",
                    "VaultX could not initialize its local database: " + e.getMessage());
            return;
        }

        stage.setTitle(AppConfig.APP_NAME);
        stage.setMinWidth(960);
        stage.setMinHeight(640);

        mainScene = new Scene(createLoginView(), 1080, 720);
        mainScene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/styles/vaultx.css")).toExternalForm());

        configureAutoLock();
        stage.setScene(mainScene);
        stage.setOnCloseRequest(e -> shutdownCleanly());
        stage.show();
    }

    @Override
    public void stop() {
        shutdownCleanly();
    }

    private void initializeDependencies() {
        appConfig = new AppConfig();
        databaseManager = new DatabaseManager(appConfig.getDatabasePath());
        vaultRepository = new VaultRepository(databaseManager);
        CredentialRepository credentialRepository = new CredentialRepository(databaseManager);

        SecureRandomService randomService = new SecureRandomService();
        KeyDerivationService keyDerivationService = new KeyDerivationService();
        EncryptionService encryptionService = new EncryptionService(randomService);

        authService = new AuthService(vaultRepository, keyDerivationService, encryptionService, randomService);
        vaultService = new VaultService(authService, credentialRepository, encryptionService);
        passwordService = new PasswordService();
        generatorService = new GeneratorService(randomService);
        clipboardManager = new ClipboardManager(appConfig);
    }

    private Parent createLoginView() {
        LoginController loginController = new LoginController(
                authService,
                passwordService,
                this::showUnlockedWorkspace
        );
        return loginController.createView();
    }

    private void showUnlockedWorkspace() {
        sidebar = new Sidebar(this::navigateTo, this::lockVault);
        unlockedShell = new BorderPane();
        unlockedShell.getStyleClass().add("app-background");
        unlockedShell.setLeft(sidebar);

        navigateTo(Sidebar.NavItem.DASHBOARD);
        mainScene.setRoot(unlockedShell);
        resetAutoLockTimer();
    }

    private void navigateTo(Sidebar.NavItem item) {
        if (!authService.isUnlocked()) {
            lockVault();
            return;
        }
        if (activeVaultController != null && item != Sidebar.NavItem.VAULT) {
            activeVaultController.clearLoadedCredentials();
            activeVaultController = null;
        }

        sidebar.setActive(item);
        switch (item) {
            case DASHBOARD -> {
                DashboardController dashboard = new DashboardController(
                        vaultService,
                        passwordService,
                        clipboardManager,
                        this::navigateTo,
                        () -> openVaultAndAddModal()
                );
                unlockedShell.setCenter(dashboard.createView());
            }
            case VAULT -> {
                activeVaultController = new VaultController(
                        vaultService, generatorService, passwordService, clipboardManager);
                unlockedShell.setCenter(activeVaultController.createView(false));
            }
            case GENERATOR -> {
                GeneratorController generator = new GeneratorController(
                        generatorService, passwordService, clipboardManager);
                unlockedShell.setCenter(generator.createView());
            }
            case CHECKER -> {
                PasswordCheckerController checker = new PasswordCheckerController(
                        passwordService, appConfig);
                unlockedShell.setCenter(checker.createView());
            }
            case SETTINGS -> {
                SettingsController settings = new SettingsController(
                        appConfig, vaultRepository, databaseManager,
                        this::lockVault, this::resetAutoLockTimer);
                unlockedShell.setCenter(settings.createView());
            }
        }
    }

    private void openVaultAndAddModal() {
        sidebar.setActive(Sidebar.NavItem.VAULT);
        activeVaultController = new VaultController(
                vaultService, generatorService, passwordService, clipboardManager);
        unlockedShell.setCenter(activeVaultController.createView(true));
    }

    private void lockVault() {
        if (autoLockTimer != null) {
            autoLockTimer.stop();
        }
        if (activeVaultController != null) {
            activeVaultController.clearLoadedCredentials();
            activeVaultController = null;
        }
        authService.lock();
        if (clipboardManager != null) {
            clipboardManager.clearIfOwned();
        }
        if (mainScene != null) {
            mainScene.setRoot(createLoginView());
        }
    }

    private void configureAutoLock() {
        autoLockTimer = new PauseTransition();
        autoLockTimer.setOnFinished(e -> {
            if (authService.isUnlocked()) {
                lockVault();
            }
        });
        mainScene.addEventFilter(MouseEvent.ANY, e -> resetAutoLockTimer());
        mainScene.addEventFilter(KeyEvent.ANY, e -> resetAutoLockTimer());
    }

    private void resetAutoLockTimer() {
        if (autoLockTimer == null || authService == null || !authService.isUnlocked()) {
            return;
        }
        int minutes = appConfig.getAutoLockMinutes();
        autoLockTimer.stop();
        if (minutes > 0) {
            autoLockTimer.setDuration(Duration.minutes(minutes));
            autoLockTimer.playFromStart();
        }
    }

    private void shutdownCleanly() {
        if (activeVaultController != null) {
            activeVaultController.clearLoadedCredentials();
        }
        if (authService != null) {
            authService.lock();
        }
        if (clipboardManager != null) {
            clipboardManager.clearIfOwned();
            clipboardManager.shutdown();
        }
    }

    private void showFatalError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
