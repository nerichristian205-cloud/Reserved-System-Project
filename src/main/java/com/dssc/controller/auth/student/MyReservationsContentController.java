package com.dssc.controller.auth.student;

import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.User;
import com.dssc.util.SessionManager;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public class MyReservationsContentController {

    // FILTER CONTROLS
    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker dateFilter;
    @FXML private TextField searchField;
    @FXML private Label reservationCountLabel;

    // CONTENT CONTAINERS
    @FXML private VBox reservationsTableContainer;
    @FXML private VBox emptyStateContainer;
    @FXML private VBox noResultsContainer;

    // DATABASE
    private final ReservationDAOImpl reservationDAO =
            new ReservationDAOImpl();

    private final ReservationItemDAOImpl reservationItemDAO =
            new ReservationItemDAOImpl();

    // RESERVATION DATA
    private final List<ReservationDisplayData> reservations =
            new ArrayList<>();

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private final DateTimeFormatter timeFormatter =
            DateTimeFormatter.ofPattern("h:mm a");

    private final DateTimeFormatter dateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM dd, yyyy h:mm a");

    // INITIALIZATION
    @FXML
    public void initialize() {

        initializeStatusFilter();
        initializeDateFilter();
        initializePageState();

        loadReservationsFromDatabase();

        System.out.println("My Reservations initialized.");
    }

    // STATUS FILTER
    private void initializeStatusFilter() {

        if (statusFilter == null) {
            return;
        }

        statusFilter.getItems().setAll(
                "All Status",
                "Pending",
                "Approved",
                "Rejected"
        );

        statusFilter.setValue("All Status");
    }

    // DATE FILTER
    private void initializeDateFilter() {

        if (dateFilter == null) {
            return;
        }

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("MMM dd, yyyy");

        dateFilter.setEditable(false);

        dateFilter.setConverter(
                new StringConverter<LocalDate>() {

                    @Override
                    public String toString(LocalDate date) {
                        return date == null
                                ? ""
                                : date.format(formatter);
                    }

                    @Override
                    public LocalDate fromString(String text) {

                        if (text == null || text.isBlank()) {
                            return null;
                        }

                        return LocalDate.parse(text, formatter);
                    }
                }
        );

        dateFilter.setDayCellFactory(
                picker -> new DateCell() {

                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty) {

                        super.updateItem(date, empty);

                        if (empty || date == null) {
                            setDisable(false);
                            setStyle("");
                            return;
                        }

                        setDisable(date.isBefore(LocalDate.now()));
                    }
                }
        );
    }

    // INITIAL PAGE STATE
    private void initializePageState() {

        if (reservationsTableContainer != null) {
            reservationsTableContainer.getChildren().clear();
        }

        updateReservationCount(0);
        showEmptyState();
    }

    // LOAD DATABASE RECORDS
    private void loadReservationsFromDatabase() {

        reservations.clear();

        User currentUser = SessionManager.getCurrentUser();

        if (currentUser == null) {

            showError(
                    "Session Error",
                    "No logged-in user was found.",
                    "Please log in again to view your reservations."
            );

            showEmptyState();
            return;
        }

        try {

            // Fetch only the current student's reservations.
            List<Reservation> databaseRecords =
                    reservationDAO.getReservationsByUserId(
                            currentUser.getUserId()
                    );

            if (databaseRecords == null
                    || databaseRecords.isEmpty()) {

                applyFilters();
                return;
            }

            for (Reservation reservation : databaseRecords) {

                if (reservation == null) {
                    continue;
                }

                // Fetch equipment assigned to this reservation.
                List<ReservationItem> equipmentItems =
                        reservationItemDAO.getItemsByReservationId(
                                reservation.getReservationId()
                        );

                String equipmentText =
                        formatEquipment(equipmentItems);

                String scheduleText =
                        formatSchedule(
                                reservation.getStartTime(),
                                reservation.getEndTime()
                        );

                String submittedDate =
                        reservation.getCreatedAt() == null
                                ? "-"
                                : reservation.getCreatedAt()
                                .format(dateTimeFormatter);

                reservations.add(
                        new ReservationDisplayData(
                                reservation.getReservationCode(),
                                reservation.getClassroomName(),
                                equipmentText,
                                reservation.getReservationDate(),
                                scheduleText,
                                reservation.getStatus(),
                                "-", // Purpose is not currently in Reservation table.
                                submittedDate,
                                reservation.getAdminRemarks()
                        )
                );
            }

            applyFilters();

            System.out.println(
                    "Loaded " + reservations.size()
                            + " reservations for user ID "
                            + currentUser.getUserId()
            );

        } catch (SQLException e) {

            e.printStackTrace();

            reservations.clear();

            updateReservationCount(0);
            showEmptyState();

            showError(
                    "Database Error",
                    "Unable to load your reservation records.",
                    "Please check the database connection and try again."
            );
        }
    }

    // FORMAT EQUIPMENT
    private String formatEquipment(
            List<ReservationItem> equipmentItems) {

        if (equipmentItems == null
                || equipmentItems.isEmpty()) {
            return "No equipment";
        }

        return equipmentItems.stream()
                .filter(Objects::nonNull)
                .map(item ->
                        item.getEquipmentName()
                                + " × "
                                + item.getQuantity()
                )
                .collect(Collectors.joining(", "));
    }

    // FORMAT SCHEDULE
    private String formatSchedule(
            LocalTime startTime,
            LocalTime endTime) {

        if (startTime == null || endTime == null) {
            return "-";
        }

        return startTime.format(timeFormatter)
                + " - "
                + endTime.format(timeFormatter);
    }

    // STATUS FILTER
    @FXML
    private void handleFilterChanged() {
        applyFilters();
    }

    // SEARCH
    @FXML
    private void handleSearch() {
        applyFilters();
    }

    // RESET FILTERS
    @FXML
    private void handleResetFilters() {

        if (statusFilter != null) {
            statusFilter.setValue("All Status");
        }

        if (dateFilter != null) {
            dateFilter.setValue(null);
        }

        if (searchField != null) {
            searchField.clear();
        }

        applyFilters();
    }

    // APPLY FILTERS
    private void applyFilters() {

        if (reservationsTableContainer == null) {
            return;
        }

        reservationsTableContainer.getChildren().clear();

        if (reservations.isEmpty()) {

            updateReservationCount(0);
            showEmptyState();
            return;
        }

        String selectedStatus =
                statusFilter != null
                        ? statusFilter.getValue()
                        : "All Status";

        LocalDate selectedDate =
                dateFilter != null
                        ? dateFilter.getValue()
                        : null;

        String searchKeyword =
                searchField != null
                        && searchField.getText() != null
                        ? searchField.getText()
                        .trim()
                        .toLowerCase(Locale.ROOT)
                        : "";

        List<ReservationDisplayData> filteredReservations =
                reservations.stream()

                        .filter(Objects::nonNull)

                        // STATUS
                        .filter(reservation ->
                                selectedStatus == null
                                        || "All Status".equals(selectedStatus)
                                        || safeText(reservation.getStatus())
                                        .equalsIgnoreCase(selectedStatus)
                        )

                        // DATE
                        .filter(reservation ->
                                selectedDate == null
                                        || selectedDate.equals(
                                        reservation.getReservationDate()
                                )
                        )

                        // SEARCH BY RESERVATION CODE
                        .filter(reservation ->
                                searchKeyword.isEmpty()
                                        || safeText(
                                        reservation.getReservationId()
                                )
                                        .toLowerCase(Locale.ROOT)
                                        .contains(searchKeyword)
                        )

                        .collect(Collectors.toList());

        updateReservationCount(filteredReservations.size());

        if (filteredReservations.isEmpty()) {
            showNoResultsState();
            return;
        }

        for (ReservationDisplayData reservation :
                filteredReservations) {

            reservationsTableContainer.getChildren().add(
                    createReservationRow(reservation)
            );
        }

        showTableState();
    }

    // CREATE RESERVATION ROW
    private GridPane createReservationRow(
            ReservationDisplayData reservation) {

        GridPane row = new GridPane();

        row.getStyleClass().add("table-row-box");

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

        Label reservationIdLabel =
                createCellLabel(
                        safeText(reservation.getReservationId()),
                        "cell-text-bold"
                );

        Label classroomLabel =
                createCellLabel(
                        safeText(reservation.getClassroom()),
                        "cell-text"
                );

        Label equipmentLabel =
                createCellLabel(
                        safeText(reservation.getEquipment()),
                        "cell-text"
                );

        equipmentLabel.setWrapText(true);

        Label dateLabel =
                createCellLabel(
                        formatDate(reservation.getReservationDate()),
                        "cell-text"
                );

        Label scheduleLabel =
                createCellLabel(
                        safeText(reservation.getSchedule()),
                        "cell-text"
                );

        Label statusLabel =
                createStatusLabel(reservation.getStatus());

        VBox actionContainer =
                createActionButtons(reservation);

        row.add(reservationIdLabel, 0, 0);
        row.add(classroomLabel, 1, 0);
        row.add(equipmentLabel, 2, 0);
        row.add(dateLabel, 3, 0);
        row.add(scheduleLabel, 4, 0);
        row.add(statusLabel, 5, 0);
        row.add(actionContainer, 6, 0);

        return row;
    }

    // COLUMN
    private ColumnConstraints createColumn(double percentage) {

        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(percentage);
        return column;
    }

    // CELL LABEL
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

    // STATUS BADGE
    private Label createStatusLabel(String status) {

        String safeStatus =
                status == null || status.isBlank()
                        ? "Unknown"
                        : status.trim();

        Label label = new Label(safeStatus);

        label.getStyleClass().add("status-pill");

        switch (safeStatus.toLowerCase(Locale.ROOT)) {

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

    // ACTION BUTTONS
    private VBox createActionButtons(
            ReservationDisplayData reservation) {

        VBox actions = new VBox(6);

        actions.getStyleClass().add("table-action-container");
        actions.setAlignment(Pos.CENTER);

        Button detailsButton = new Button("Details");

        detailsButton.getStyleClass().addAll(
                "table-action",
                "details-button"
        );

        detailsButton.setOnAction(
                event -> handleViewDetails(reservation)
        );

        Button cancelButton = new Button("Cancel");

        cancelButton.getStyleClass().addAll(
                "table-action",
                "cancel-button"
        );

        cancelButton.setDisable(true);

        cancelButton.setTooltip(
                new Tooltip(
                        "Cancellation feature is not available yet."
                )
        );

        actions.getChildren().addAll(
                detailsButton,
                cancelButton
        );

        return actions;
    }

    // VIEW DETAILS
    private void handleViewDetails(
            ReservationDisplayData reservation) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Reservation Details");

        alert.setHeaderText(
                "Reservation "
                        + safeText(
                        reservation.getReservationId()
                )
        );

        String details =
                "Reservation ID: "
                        + safeText(reservation.getReservationId())

                        + "\n\nStatus: "
                        + safeText(reservation.getStatus())

                        + "\n\nClassroom: "
                        + safeText(reservation.getClassroom())

                        + "\n\nEquipment: "
                        + safeText(reservation.getEquipment())

                        + "\n\nDate: "
                        + formatDate(reservation.getReservationDate())

                        + "\n\nSchedule: "
                        + safeText(reservation.getSchedule())

                        + "\n\nPurpose: "
                        + safeText(reservation.getPurpose())

                        + "\n\nSubmitted Date: "
                        + safeText(reservation.getSubmittedDate())

                        + "\n\nAdmin Remarks: "
                        + safeText(reservation.getAdminRemarks());

        alert.setContentText(details);
        alert.showAndWait();
    }

    // ERROR ALERT
    private void showError(
            String title,
            String header,
            String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);

        alert.showAndWait();
    }

    // SAFE TEXT
    private String safeText(String value) {

        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }

    // DATE FORMAT
    private String formatDate(LocalDate date) {

        return date == null
                ? "-"
                : date.format(dateFormatter);
    }

    // COUNT
    private void updateReservationCount(int count) {

        if (reservationCountLabel == null) {
            return;
        }

        reservationCountLabel.setText(
                count == 1
                        ? "1 Reservation"
                        : count + " Reservations"
        );
    }

    // TABLE STATE
    private void showTableState() {
        setContainerState(emptyStateContainer, false);
        setContainerState(noResultsContainer, false);
    }

    // EMPTY STATE
    private void showEmptyState() {
        setContainerState(emptyStateContainer, true);
        setContainerState(noResultsContainer, false);
    }

    // NO RESULTS
    private void showNoResultsState() {
        setContainerState(emptyStateContainer, false);
        setContainerState(noResultsContainer, true);
    }

    // CONTAINER VISIBILITY
    private void setContainerState(
            VBox container,
            boolean visible) {

        if (container == null) {
            return;
        }

        container.setVisible(visible);
        container.setManaged(visible);
    }

    // MANUAL DATA RELOAD
    public void reloadReservations() {
        loadReservationsFromDatabase();
    }

    // RESERVATION DISPLAY MODEL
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