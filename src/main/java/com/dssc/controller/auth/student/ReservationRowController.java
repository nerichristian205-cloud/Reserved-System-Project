package com.dssc.controller.auth.student;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

import java.util.Locale;
import java.util.function.Consumer;

public class ReservationRowController {

    @FXML private Label reservationIdLabel;
    @FXML private Label classroomLabel;
    @FXML private Label equipmentLabel;
    @FXML private Label dateLabel;
    @FXML private Label scheduleLabel;
    @FXML private Label statusLabel;

    @FXML private Button viewDetailsButton;
    @FXML private Button cancelButton;

    private String reservationId;

    private Consumer<String> detailsHandler;

    // SET RESERVATION DATA
    public void setReservationData(
            String reservationId,
            String classroom,
            String equipment,
            String date,
            String schedule,
            String status) {

        this.reservationId = reservationId;

        reservationIdLabel.setText(
                valueOrFallback(reservationId)
        );

        classroomLabel.setText(
                valueOrFallback(classroom)
        );

        equipmentLabel.setText(
                valueOrFallback(equipment)
        );

        dateLabel.setText(
                valueOrFallback(date)
        );

        scheduleLabel.setText(
                valueOrFallback(schedule)
        );

        setStatus(status);
    }

    // SET DETAILS CALLBACK
    public void setDetailsHandler(
            Consumer<String> handler) {

        this.detailsHandler = handler;
    }

    // VIEW DETAILS
    @FXML
    private void handleViewDetails() {

        if (detailsHandler != null
                && reservationId != null
                && !reservationId.isBlank()) {

            detailsHandler.accept(reservationId);
        }
    }

    // CANCEL BUTTON - NOT YET AVAILABLE
    @FXML
    private void handleCancelReservation() {

        // Cancellation functionality is not available yet.
    }

    // STATUS BADGE
    private void setStatus(String status) {

        String normalizedStatus =
                status == null
                        ? ""
                        : status.trim();

        String displayStatus =
                normalizedStatus.isEmpty()
                        ? "Unknown"
                        : normalizedStatus;

        statusLabel.setText(displayStatus);

        statusLabel.getStyleClass().removeAll(
                "status-pending",
                "status-approved",
                "status-rejected",
                "status-unknown"
        );

        switch (normalizedStatus.toLowerCase(Locale.ROOT)) {

            case "pending" ->
                    statusLabel.getStyleClass()
                            .add("status-pending");

            case "approved" ->
                    statusLabel.getStyleClass()
                            .add("status-approved");

            case "rejected" ->
                    statusLabel.getStyleClass()
                            .add("status-rejected");

            default ->
                    statusLabel.getStyleClass()
                            .add("status-unknown");
        }
    }

    // FALLBACK TEXT
    private String valueOrFallback(String value) {

        if (value == null || value.isBlank()) {
            return "-";
        }

        return value.trim();
    }

    // INITIALIZE BUTTONS
    @FXML
    public void initialize() {

        if (cancelButton != null) {

            cancelButton.setDisable(true);

            cancelButton.setTooltip(
                    new Tooltip(
                            "Cancellation feature is not available yet."
                    )
            );
        }
    }
}