package com.dssc.view.dialog;

import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Window;

import java.io.IOException;
import java.util.Objects;

public class ReservationSuccessDialog {

    private final Dialog<Void> dialog = new Dialog<>();

    public ReservationSuccessDialog(
            Window owner,
            String reservationCode,
            Runnable onViewReservations,
            Runnable onMakeAnother
    ) {
        createDialog(
                owner,
                reservationCode,
                onViewReservations,
                onMakeAnother
        );
    }

    private void createDialog(
            Window owner,
            String reservationCode,
            Runnable onViewReservations,
            Runnable onMakeAnother
    ) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(
                            getClass().getResource(
                                    "/com.dssc/view/auth/dialog/reservation-submitted.fxml"
                            )
                    )
            );

            StackPane root = loader.load();

            DialogPane dialogPane = dialog.getDialogPane();

            dialog.setTitle("Reservation Submitted");
            dialog.setHeaderText(null);
            dialog.setResizable(false);

            if (owner != null) {
                dialog.initOwner(owner);
                dialog.initModality(Modality.WINDOW_MODAL);
            } else {
                dialog.initModality(Modality.APPLICATION_MODAL);
            }

            dialogPane.setContent(root);
            dialogPane.setStyle(
                    "-fx-background-color: transparent;"
                            + "-fx-padding: 0;"
            );

            Label reservationMessage = (Label) loader.getNamespace().get(
                    "reservationMessage"
            );

            Button viewReservationsButton = (Button) loader.getNamespace().get(
                    "viewReservationsButton"
            );

            Button makeAnotherButton = (Button) loader.getNamespace().get(
                    "makeAnotherButton"
            );

            if (reservationMessage != null) {
                reservationMessage.setText(
                        "Your reservation " + reservationCode
                                + " was saved successfully."
                );
            }

            if (viewReservationsButton != null) {
                viewReservationsButton.setOnAction(event -> {
                    dialog.close();

                    if (onViewReservations != null) {
                        onViewReservations.run();
                    }
                });
            }

            if (makeAnotherButton != null) {
                makeAnotherButton.setOnAction(event -> {
                    dialog.close();

                    if (onMakeAnother != null) {
                        onMakeAnother.run();
                    }
                });
            }

        } catch (IOException exception) {
            throw new RuntimeException(
                    "Failed to load reservation success dialog.",
                    exception
            );
        }
    }

    public void show() {
        dialog.showAndWait();
    }
}