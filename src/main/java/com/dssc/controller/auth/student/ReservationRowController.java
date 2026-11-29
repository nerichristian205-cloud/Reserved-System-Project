
package com.dssc.controller.auth.student;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.util.function.Consumer;

public class ReservationRowController {

    @FXML private Label reservationIdLabel;
    @FXML private Label classroomLabel;
    @FXML private Label equipmentLabel;
    @FXML private Label dateLabel;
    @FXML private Label scheduleLabel;
    @FXML private Label statusLabel;

    @FXML private Button viewDetailsButton;

    private String reservationId;

    // Callback for opening reservation details
    private Consumer<String> detailsHandler;

    /**
     * Sets the reservation information displayed in this row.
     * This will be called using actual reservation data later.
     */
    public void setReservationData(
            String reservationId,
            String classroom,
            String equipment,
            String date,
            String schedule,
            String status
    ) {
        this.reservationId = reservationId;

        reservationIdLabel.setText(valueOrFallback(reservationId));
        classroomLabel.setText(valueOrFallback(classroom));
        equipmentLabel.setText(valueOrFallback(equipment));
        dateLabel.setText(valueOrFallback(date));
        scheduleLabel.setText(valueOrFallback(schedule));

        setStatus(status);
    }

    /**
     * Allows the parent page to handle the View Details action.
     */
    public void setDetailsHandler(Consumer<String> handler) {
        this.detailsHandler = handler;
    }

    @FXML
    private void handleViewDetails() {
        if (detailsHandler != null && reservationId != null) {
            detailsHandler.accept(reservationId);
        }
    }

    private void setStatus(String status) {
        String normalizedStatus = status == null
                ? ""
                : status.trim();

        statusLabel.setText(
                normalizedStatus.isEmpty()
                        ? "Unknown"
                        : normalizedStatus
        );

        statusLabel.getStyleClass().removeAll(
                "status-pending",
                "status-approved",
                "status-rejected"
        );

        switch (normalizedStatus.toLowerCase()) {
            case "pending" ->
                    statusLabel.getStyleClass().add("status-pending");

            case "approved" ->
                    statusLabel.getStyleClass().add("status-approved");

            case "rejected" ->
                    statusLabel.getStyleClass().add("status-rejected");

            default -> {
                // Unknown status will use the default label style.
            }
        }
    }

    private String valueOrFallback(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }

        return value;
    }
}
