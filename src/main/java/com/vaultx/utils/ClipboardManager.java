package com.vaultx.utils;

import com.vaultx.config.AppConfig;
import javafx.application.Platform;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Manages system clipboard copies with automatic timed clearing to reduce exposure
 * of copied usernames and passwords.
 */
public class ClipboardManager {

    private final AppConfig appConfig;
    private final ScheduledExecutorService scheduler;
    private ScheduledFuture<?> pendingClearTask;
    private String lastCopiedValue;

    public ClipboardManager(AppConfig appConfig) {
        this.appConfig = appConfig;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "vaultx-clipboard-clear");
            t.setDaemon(true);
            return t;
        });
    }

    public void copyWithAutoClear(String text) {
        if (text == null) {
            return;
        }
        Runnable copyAction = () -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(text);
            Clipboard.getSystemClipboard().setContent(content);
            lastCopiedValue = text;
            scheduleClear();
        };

        if (Platform.isFxApplicationThread()) {
            copyAction.run();
        } else {
            Platform.runLater(copyAction);
        }
    }

    public void clearIfOwned() {
        String expected = lastCopiedValue;
        lastCopiedValue = null;
        if (expected == null) {
            return;
        }
        Runnable clearAction = () -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            if (clipboard.hasString() && expected.equals(clipboard.getString())) {
                clipboard.clear();
            }
        };
        if (Platform.isFxApplicationThread()) {
            clearAction.run();
        } else {
            Platform.runLater(clearAction);
        }
    }

    public void shutdown() {
        if (pendingClearTask != null) {
            pendingClearTask.cancel(false);
        }
        scheduler.shutdownNow();
    }

    private void scheduleClear() {
        if (pendingClearTask != null) {
            pendingClearTask.cancel(false);
        }
        int delaySeconds = appConfig.getClipboardClearSeconds();
        if (delaySeconds <= 0) {
            return;
        }
        pendingClearTask = scheduler.schedule(this::clearIfOwned, delaySeconds, TimeUnit.SECONDS);
    }
}
