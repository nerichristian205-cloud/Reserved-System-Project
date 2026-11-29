
package com.dssc.controller.auth.student;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class MyReservationsContentController {

    // =========================================
    // FILTER CONTROLS
    // =========================================

    @FXML
    private ComboBox<String> statusFilter;

    @FXML
    private DatePicker dateFilter;

    @FXML
    private TextField searchField;

    @FXML
    private Label reservationCountLabel;


    // =========================================
    // CONTENT CONTAINERS
    // =========================================

    @FXML
    private VBox reservationsTableContainer;

    @FXML
    private VBox emptyStateContainer;

    @FXML
    private VBox noResultsContainer;


    // =========================================
    // RESERVATION DATA
    // =========================================

    /*
     * Actual reservation records will be loaded from
     * the database in the future.
     *
     * No dummy/sample records are created.
     */
    private final List<ReservationDisplayData> reservations =
            new ArrayList<>();

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("MMM dd, yyyy");


    // =========================================
    // INITIALIZATION
    // =========================================

    @FXML
    public void initialize() {

        initializeStatusFilter();

        initializePageState();

        System.out.println("My Reservations UI initialized.");
    }


    // =========================================
    // STATUS FILTER
    // =========================================

    private void initializeStatusFilter() {

        if (statusFilter == null) {
            return;
        }

        statusFilter.getItems().setAll(
                "All Statuses",
                "Pending",
                "Approved",
                "Rejected"
        );

        statusFilter.setValue("All Statuses");
    }


    // =========================================
    // INITIAL PAGE STATE
    // =========================================

    private void initializePageState() {

        if (reservationsTableContainer != null) {
            reservationsTableContainer.getChildren().clear();
        }

        updateReservationCount(0);

        showEmptyState();
    }


    // =========================================
    // RESERVATION COUNT
    // =========================================

    private void updateReservationCount(int count) {

        if (reservationCountLabel == null) {
            return;
        }

        String text = count == 1
                ? "1 Reservation"
                : count + " Reservations";

        reservationCountLabel.setText(text);
    }


    // =========================================
    // FILTER HANDLER
    // =========================================

    @FXML
    private void handleFilterChanged() {

        applyFilters();
    }


    // =========================================
    // SEARCH HANDLER
    // =========================================

    @FXML
    private void handleSearch() {

        applyFilters();
    }


    // =========================================
    // RESET FILTERS
    // =========================================

    @FXML
    private void handleResetFilters() {

        if (statusFilter != null) {
            statusFilter.setValue("All Statuses");
        }

        if (dateFilter != null) {
            dateFilter.setValue(null);
        }

        if (searchField != null) {
            searchField.clear();
        }

        applyFilters();

        System.out.println("Reservation filters reset.");
    }


    // =========================================
    // APPLY FILTERS
    // =========================================

    private void applyFilters() {

        if (reservationsTableContainer == null) {
            return;
        }

        reservationsTableContainer.getChildren().clear();

        /*
         * No database records have been loaded.
         * Show the original empty state.
         */
        if (reservations.isEmpty()) {

            updateReservationCount(0);

            showEmptyState();

            return;
        }

        String selectedStatus = statusFilter != null
                ? statusFilter.getValue()
                : "All Statuses";

        LocalDate selectedDate = dateFilter != null
                ? dateFilter.getValue()
                : null;

        String searchKeyword = searchField != null
                ? searchField.getText().trim().toLowerCase()
                : "";

        // Apply status, date, and Reservation ID filters.
        List<ReservationDisplayData> filteredReservations =
                reservations.stream()
                        .filter(reservation ->
                                selectedStatus == null
                                        || selectedStatus.equals("All Statuses")
                                        || reservation.getStatus()
                                        .equalsIgnoreCase(selectedStatus)
                        )
                        .filter(reservation ->
                                selectedDate == null
                                        || reservation.getReservationDate()
                                        .equals(selectedDate)
                        )
                        .filter(reservation ->
                                searchKeyword.isEmpty()
                                        || reservation.getReservationId()
                                        .toLowerCase()
                                        .contains(searchKeyword)
                        )
                        .collect(Collectors.toList());

        updateReservationCount(filteredReservations.size());

        // No records match the selected filters.
        if (filteredReservations.isEmpty()) {

            showNoResultsState();

            return;
        }

        // Display matching reservations.
        for (ReservationDisplayData reservation :
                filteredReservations) {

            reservationsTableContainer.getChildren().add(
                    createReservationRow(reservation)
            );
        }

        showTableState();
    }


    // =========================================
    // CREATE RESERVATION ROW
    // =========================================

    private GridPane createReservationRow(
            ReservationDisplayData reservation) {

        GridPane row = new GridPane();

        row.getStyleClass().add("table-row-box");

        // Column proportions match the FXML table header.
        row.getColumnConstraints().addAll(
                createColumn(15),
                createColumn(14),
                createColumn(18),
                createColumn(13),
                createColumn(14),
                createColumn(12),
                createColumn(14)
        );

        row.setMinHeight(65);
        row.setPrefHeight(GridPane.USE_COMPUTED_SIZE);

        // Reservation ID
        Label reservationIdLabel =
                createCellLabel(
                        reservation.getReservationId(),
                        "cell-text-bold"
                );

        // Classroom
        Label classroomLabel =
                createCellLabel(
                        reservation.getClassroom(),
                        "cell-text"
                );

        // Equipment
        Label equipmentLabel =
                createCellLabel(
                        reservation.getEquipment(),
                        "cell-text"
                );

        equipmentLabel.setWrapText(true);

        // Reservation Date
        Label dateLabel =
                createCellLabel(
                        formatDate(reservation.getReservationDate()),
                        "cell-text"
                );

        // Schedule
        Label scheduleLabel =
                createCellLabel(
                        reservation.getSchedule(),
                        "cell-text"
                );

        // Status
        Label statusLabel =
                createStatusLabel(reservation.getStatus());

        // Actions
        VBox actionContainer = createActionButtons(reservation);

        row.add(reservationIdLabel, 0, 0);
        row.add(classroomLabel, 1, 0);
        row.add(equipmentLabel, 2, 0);
        row.add(dateLabel, 3, 0);
        row.add(scheduleLabel, 4, 0);
        row.add(statusLabel, 5, 0);
        row.add(actionContainer, 6, 0);

        return row;
    }


    // =========================================
    // CREATE TABLE COLUMN
    // =========================================

    private javafx.scene.layout.ColumnConstraints createColumn(
            double percentage) {

        javafx.scene.layout.ColumnConstraints column =
                new javafx.scene.layout.ColumnConstraints();

        column.setPercentWidth(percentage);

        return column;
    }


    // =========================================
    // CREATE CELL LABEL
    // =========================================

    private Label createCellLabel(
            String text,
            String styleClass) {

        Label label = new Label(
                text == null || text.isBlank()
                        ? "-"
                        : text
        );

        label.setMaxWidth(Double.MAX_VALUE);

        label.setWrapText(true);

        label.getStyleClass().add(styleClass);

        return label;
    }


    // =========================================
    // STATUS BADGE
    // =========================================

    private Label createStatusLabel(String status) {

        String safeStatus = status == null
                ? "Unknown"
                : status;

        Label label = new Label(safeStatus);

        label.getStyleClass().add("status-pill");

        switch (safeStatus.toLowerCase()) {

            case "pending" ->
                    label.getStyleClass().add("status-pending");

            case "approved" ->
                    label.getStyleClass().add("status-approved");

            case "rejected" ->
                    label.getStyleClass().add("status-rejected");

            default ->
                    label.getStyleClass().add("status-unknown");
        }

        return label;
    }


    // =========================================
    // ACTION BUTTONS
    // =========================================

    private VBox createActionButtons(
            ReservationDisplayData reservation) {

        VBox actions = new VBox(6);

        actions.getStyleClass().add("table-action-container");

        actions.setAlignment(
                javafx.geometry.Pos.CENTER
        );

        // View Details
        Button detailsButton = new Button("Details");

        detailsButton.getStyleClass().addAll(
                "table-action",
                "details-button"
        );

        detailsButton.setOnAction(event ->
                handleViewDetails(reservation)
        );


        // Cancel (UI only - functionality will be added later)
        Button cancelButton = new Button("Cancel");

        cancelButton.getStyleClass().addAll(
                "table-action",
                "cancel-button"
        );

        cancelButton.setDisable(true);

        cancelButton.setTooltip(
                new Tooltip("Cancellation feature is not available yet.")
        );


        actions.getChildren().addAll(
                detailsButton,
                cancelButton
        );

        return actions;
    }


    // =========================================
    // VIEW RESERVATION DETAILS
    // =========================================

    private void handleViewDetails(
            ReservationDisplayData reservation) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Reservation Details");

        alert.setHeaderText(
                "Reservation " + reservation.getReservationId()
        );

        String details =
                "Reservation ID: "
                        + reservation.getReservationId()
                        + "\n\nStatus: "
                        + reservation.getStatus()
                        + "\n\nClassroom: "
                        + reservation.getClassroom()
                        + "\n\nEquipment: "
                        + reservation.getEquipment()
                        + "\n\nDate: "
                        + formatDate(reservation.getReservationDate())
                        + "\n\nSchedule: "
                        + reservation.getSchedule()
                        + "\n\nPurpose: "
                        + reservation.getPurpose()
                        + "\n\nSubmitted Date: "
                        + reservation.getSubmittedDate()
                        + "\n\nAdmin Remarks: "
                        + reservation.getAdminRemarks();

        alert.setContentText(details);

        alert.showAndWait();
    }


    // =========================================
    // DATE FORMATTING
    // =========================================

    private String formatDate(LocalDate date) {

        if (date == null) {
            return "-";
        }

        return date.format(dateFormatter);
    }


    // =========================================
    // TABLE STATE
    // =========================================

    private void showTableState() {

        setContainerState(emptyStateContainer, false);

        setContainerState(noResultsContainer, false);
    }


    // =========================================
    // EMPTY STATE
    // =========================================

    private void showEmptyState() {

        setContainerState(emptyStateContainer, true);

        setContainerState(noResultsContainer, false);
    }


    // =========================================
    // NO RESULTS STATE
    // =========================================

    private void showNoResultsState() {

        setContainerState(emptyStateContainer, false);

        setContainerState(noResultsContainer, true);
    }


    // =========================================
    // REUSABLE CONTAINER STATE
    // =========================================

    private void setContainerState(
            VBox container,
            boolean visible) {

        if (container == null) {
            return;
        }

        container.setVisible(visible);

        container.setManaged(visible);
    }


    // =========================================
    // LOAD RESERVATION RECORDS
    // =========================================

    /*
     * Future database integration:
     *
     * The database/service layer will pass the current
     * student's actual reservation records to this method.
     *
     * No sample data should be inserted here.
     */

    public void setReservations(
            List<ReservationDisplayData> records) {

        reservations.clear();

        if (records != null) {
            reservations.addAll(records);
        }

        applyFilters();
    }


    // =========================================
    // RESERVATION DISPLAY MODEL
    // =========================================

    public static class ReservationDisplayData {

        private final String reservationId;
        private final String classroom;
        private final String equipment;
        private final LocalDate reservationDate;
        private final String schedule;
        private final String status;
        private final String purpose;
        private final String submittedDate;
        private final String adminRemarks;


        public ReservationDisplayData(
                String reservationId,
                String classroom,
                String equipment,
                LocalDate reservationDate,
                String schedule,
                String status,
                String purpose,
                String submittedDate,
                String adminRemarks) {

            this.reservationId = reservationId;
            this.classroom = classroom;
            this.equipment = equipment;
            this.reservationDate = reservationDate;
            this.schedule = schedule;
            this.status = status;
            this.purpose = purpose;
            this.submittedDate = submittedDate;
            this.adminRemarks = adminRemarks;
        }


        public String getReservationId() {
            return reservationId;
        }

        public String getClassroom() {
            return classroom;
        }

        public String getEquipment() {
            return equipment;
        }

        public LocalDate getReservationDate() {
            return reservationDate;
        }

        public String getSchedule() {
            return schedule;
        }

        public String getStatus() {
            return status;
        }

        public String getPurpose() {
            return purpose;
        }

        public String getSubmittedDate() {
            return submittedDate;
        }

        public String getAdminRemarks() {
            return adminRemarks;
        }
    }

}
