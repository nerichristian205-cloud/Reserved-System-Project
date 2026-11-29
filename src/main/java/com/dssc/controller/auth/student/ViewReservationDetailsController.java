
package com.dssc.controller.auth.student;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public class ViewReservationDetailsController {

    // =====================================================
    // FXML COMPONENTS
    // =====================================================

    @FXML
    private StackPane overlay;

    @FXML
    private Label lblReservationId;

    @FXML
    private Label lblClassroom;

    @FXML
    private Label lblEquipment;

    @FXML
    private Label lblDate;

    @FXML
    private Label lblTime;

    @FXML
    private Label lblStatus;

    @FXML
    private Label lblPurpose;

    @FXML
    private Button btnClose;

    @FXML
    private Button btnCloseIcon;


    // =====================================================
    // FORMATTERS
    // =====================================================

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private final DateTimeFormatter timeFormatter =
            DateTimeFormatter.ofPattern("h:mm a");


    // =====================================================
    // INITIALIZATION
    // =====================================================

    @FXML
    public void initialize() {

        // Initial values are placeholders only.
        // Actual values are populated using setReservationDetails().
        clearDetails();
    }


    // =====================================================
    // POPULATE DETAILS FROM DATABASE RECORDS
    // =====================================================

    public void setReservationDetails(
            Reservation reservation,
            List<ReservationItem> equipmentItems) {

        if (reservation == null) {
            clearDetails();
            return;
        }

        lblReservationId.setText(
                safeText(reservation.getReservationCode())
        );

        lblClassroom.setText(
                safeText(reservation.getClassroomName())
        );

        lblEquipment.setText(
                formatEquipment(equipmentItems)
        );

        lblDate.setText(
                formatDate(reservation.getReservationDate())
        );

        lblTime.setText(
                formatSchedule(
                        reservation.getStartTime(),
                        reservation.getEndTime()
                )
        );

        setStatus(reservation.getStatus());

        /*
         * The current Reservation model does not contain
         * a purpose field yet.
         *
         * Do not display fabricated or hardcoded reservation
         * purpose data. It will be populated once the actual
         * database purpose field is integrated.
         */
        lblPurpose.setText("-");
    }


    // =====================================================
    // FORMAT EQUIPMENT RECORDS
    // =====================================================

    private String formatEquipment(
            List<ReservationItem> equipmentItems) {

        if (equipmentItems == null
                || equipmentItems.isEmpty()) {

            return "No equipment";
        }

        return equipmentItems.stream()
                .filter(Objects::nonNull)
                .map(item ->
                        safeText(item.getEquipmentName())
                                + " × "
                                + item.getQuantity()
                )
                .collect(Collectors.joining(", "));
    }


    // =====================================================
    // FORMAT DATE
    // =====================================================

    private String formatDate(java.time.LocalDate date) {

        if (date == null) {
            return "-";
        }

        return date.format(dateFormatter);
    }


    // =====================================================
    // FORMAT TIME
    // =====================================================

    private String formatSchedule(
            java.time.LocalTime startTime,
            java.time.LocalTime endTime) {

        if (startTime == null || endTime == null) {
            return "-";
        }

        return startTime.format(timeFormatter)
                + " - "
                + endTime.format(timeFormatter);
    }


    // =====================================================
    // STATUS BADGE
    // =====================================================

    private void setStatus(String status) {

        String displayStatus =
                status == null || status.isBlank()
                        ? "Unknown"
                        : status.trim();

        lblStatus.setText(displayStatus);

        lblStatus.getStyleClass().removeAll(
                "dlg-badge-pending",
                "dlg-badge-approved",
                "dlg-badge-rejected",
                "dlg-badge-unknown"
        );

        lblStatus.getStyleClass().add(
                getStatusStyleClass(displayStatus)
        );
    }


    // =====================================================
    // GET STATUS STYLE CLASS
    // =====================================================

    private String getStatusStyleClass(String status) {

        return switch (status.toLowerCase(Locale.ROOT)) {

            case "pending" ->
                    "dlg-badge-pending";

            case "approved" ->
                    "dlg-badge-approved";

            case "rejected" ->
                    "dlg-badge-rejected";

            default ->
                    "dlg-badge-unknown";
        };
    }


    // =====================================================
    // CLEAR DETAILS
    // =====================================================

    private void clearDetails() {

        if (lblReservationId != null) {
            lblReservationId.setText("-");
        }

        if (lblClassroom != null) {
            lblClassroom.setText("-");
        }

        if (lblEquipment != null) {
            lblEquipment.setText("-");
        }

        if (lblDate != null) {
            lblDate.setText("-");
        }

        if (lblTime != null) {
            lblTime.setText("-");
        }

        if (lblPurpose != null) {
            lblPurpose.setText("-");
        }

        if (lblStatus != null) {
            setStatus("Unknown");
        }
    }


    // =====================================================
    // SAFE DISPLAY VALUE
    // =====================================================

    private String safeText(String value) {

        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }


    // =====================================================
    // CLOSE DIALOG
    // =====================================================

    @FXML
    private void handleClose() {

        if (overlay == null
                || overlay.getScene() == null) {
            return;
        }

        Window window =
                overlay.getScene().getWindow();

        if (window != null) {
            window.hide();
        }
    }
}
