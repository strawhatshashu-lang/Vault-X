package com.vaultx.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Dark glassmorphism confirmation dialog with fade and scale entrance animation.
 */
public final class ConfirmDialog {

    private ConfirmDialog() {
    }

    public static boolean show(Window owner, String title, String message, String confirmLabel, boolean destructive) {
        AtomicBoolean confirmed = new AtomicBoolean(false);

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle(title);
        dialog.setResizable(false);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("title-medium");

        Label msgLbl = new Label(message);
        msgLbl.getStyleClass().add("text-secondary");
        msgLbl.setWrapText(true);
        msgLbl.setMaxWidth(360);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        Icons.applyButtonPressEffect(cancelBtn);
        cancelBtn.setOnAction(e -> dialog.close());

        Button confirmBtn = new Button(confirmLabel);
        confirmBtn.getStyleClass().add(destructive ? "btn-danger" : "btn-primary");
        Icons.applyButtonPressEffect(confirmBtn);
        confirmBtn.setOnAction(e -> {
            confirmed.set(true);
            dialog.close();
        });

        HBox actions = new HBox(10, cancelBtn, confirmBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(14, titleLbl, msgLbl, actions);
        root.getStyleClass().add("glass-dialog");
        root.setPadding(new Insets(22));
        root.setPrefWidth(410);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                Objects.requireNonNull(ConfirmDialog.class.getResource("/styles/vaultx.css")).toExternalForm()
        );
        dialog.setScene(scene);
        Icons.animateDialogIn(root);
        dialog.showAndWait();

        return confirmed.get();
    }
}
