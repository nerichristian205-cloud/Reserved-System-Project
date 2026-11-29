package com.dssc.view.dialog;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ReservationSuccessDialog {

    private final Dialog<Void> dialog = new Dialog<>();

    public ReservationSuccessDialog(
            String reservationCode,
            Runnable onMakeAnother
    ) {
        createDialog(reservationCode, onMakeAnother);
    }

    private void createDialog(
            String reservationCode,
            Runnable onMakeAnother
    ) {
        dialog.setTitle("Reservation Submitted");
        dialog.setHeaderText(null);

        DialogPane pane = dialog.getDialogPane();

        Label icon = new Label("✓");
        icon.setStyle(
                "-fx-background-color: #22c55e;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-size: 32px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-min-width: 75px;"
                        + "-fx-min-height: 75px;"
                        + "-fx-alignment: center;"
                        + "-fx-background-radius: 50%;"
        );

        Label title = new Label("Reservation Submitted!");
        title.setStyle(
                "-fx-font-size: 24px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #163451;"
        );

        Label code = new Label(
                "Your reservation code: " + reservationCode
        );

        Label pending = new Label("Pending");
        pending.setStyle(
                "-fx-background-color: #fef3c7;"
                        + "-fx-text-fill: #b45309;"
                        + "-fx-font-weight: bold;"
                        + "-fx-padding: 8 20 8 20;"
                        + "-fx-background-radius: 20;"
        );

        Label message = new Label(
                "Please wait for the admin to review your request."
        );
        message.setWrapText(true);

        Button makeAnother = new Button("Make Another");
        Button close = new Button("Close");

        makeAnother.setOnAction(event -> {
            dialog.close();
            onMakeAnother.run();
        });

        close.setOnAction(event -> dialog.close());

        HBox buttons = new HBox(15, makeAnother, close);
        buttons.setAlignment(Pos.CENTER);

        VBox content = new VBox(
                20,
                icon,
                title,
                code,
                pending,
                message,
                buttons
        );

        content.setAlignment(Pos.CENTER);
        content.setPadding(
                new javafx.geometry.Insets(30)
        );

        pane.setContent(content);
        pane.setStyle("-fx-background-color: white;");
    }

    public void show() {
        dialog.showAndWait();
    }
}