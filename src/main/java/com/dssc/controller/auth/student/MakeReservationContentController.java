
package com.dssc.controller.auth.student;

import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.model.*;
import com.dssc.service.ClassroomService;
import com.dssc.service.EquipmentService;
import com.dssc.service.ReservationService;
import com.dssc.service.impl.ClassroomServiceImpl;
import com.dssc.service.impl.EquipmentServiceImpl;
import com.dssc.service.impl.ReservationServiceImpl;
import com.dssc.util.SessionManager;
import com.dssc.view.dialog.ReservationSuccessDialog;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.io.File;


public class MakeReservationContentController {

    // ---------- OOP Composition ----------
    private final EquipmentService equipmentService =
            new EquipmentServiceImpl(new EquipmentDAOImpl());

    private final ClassroomService classroomService =
            new ClassroomServiceImpl(new ClassroomDAOImpl());

    private final ReservationService reservationService =
            new ReservationServiceImpl(
                    new ReservationDAOImpl(),
                    new ReservationItemDAOImpl()
            );

    // ---------- Encapsulated state ----------
    private Classroom selectedClassroom;
    // Version ng image request para hindi makialam ang lumang loading sa bagong selection
    private int classroomImageRequestId = 0;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;



    // Temporary snapshot ng reservation form habang nagpapalit ng classroom
    public static class ReservationFormState {

        // Stored date at time ng reservation
        private final Classroom classroom;
        private final LocalDate date;
        private final LocalTime start;
        private final LocalTime end;

        // Stored copy ng selected equipment at quantities
        private final List<ReservationItem> items;

        // Kinukuha at kinokopya ang current reservation details
        public ReservationFormState(
                Classroom classroom,
                LocalDate date,
                LocalTime start,
                LocalTime end,
                List<ReservationItem> items
        ) {
            this.classroom = classroom;
            this.date = date;
            this.start = start;
            this.end = end;
            this.items = new ArrayList<>();

            // Copy bawat equipment item para hindi mawala ang quantity
            for (ReservationItem item : items) {
                ReservationItem copy = new ReservationItem(
                        item.getEquipmentId(),
                        item.getQuantity()
                );

                copy.setEquipmentName(item.getEquipmentName());
                copy.setEquipmentCode(item.getEquipmentCode());

                this.items.add(copy);
            }
        }

        public Classroom getClassroom() {
            return classroom;
        }


        // Getter para makuha ang saved reservation date
        public LocalDate getDate() {
            return date;
        }

        // Getter para makuha ang saved start time
        public LocalTime getStart() {
            return start;
        }

        // Getter para makuha ang saved end time
        public LocalTime getEnd() {
            return end;
        }

        // Getter para makuha ang saved equipment list
        public List<ReservationItem> getItems() {
            return items;
        }
    }


    private StudentDashboardController dashboardController;

    // ---------- Time Format (12-hour AM/PM) ----------
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final ObservableList<ReservationItem> cartItems =
            FXCollections.observableArrayList();

    private final Map<Integer, Equipment> equipmentCache =
            new LinkedHashMap<>();

    // ---------- FXML fields (MATCH SA FXML MO) ----------

    @FXML
    private StackPane classroomImagePreview;

    @FXML
    private Label noClassroomImageLabel;

    @FXML
    private VBox equipmentRowsContainer;

    @FXML
    private Label selectedClassroomNameLabel;

    @FXML
    private Label selectedClassroomDetailsLabel;

    @FXML
    private DatePicker reservationDatePicker;

    @FXML
    private ComboBox<LocalTime> startTimeComboBox;

    @FXML
    private ComboBox<LocalTime> endTimeComboBox;

    @FXML
    private Label summaryClassroomLabel;

    @FXML
    private VBox summaryEquipmentContainer;

    @FXML
    private Label summaryDateLabel;

    @FXML
    private Label summaryTimeLabel;

    @FXML
    private Label availabilityTitleLabel;

    @FXML
    private Label availabilityMessageLabel;

    @FXML
    private Label submitStatusLabel;

    @FXML
    private Button submitReservationButton;

    @FXML
    public void initialize() {
        loadClassrooms();
        loadEquipment();
        loadTimeSlots();
        setupDateTimeListeners();
        updateSummary();
        reservationDatePicker.setEditable(false);
    }

    /* ================= STEP 1: CLASSROOM ================= */

    // Naglo-load ng classrooms nang walang automatic selection

    private void loadClassrooms() {
        try {
            classroomService.getAllClassrooms();

        } catch (Exception e) {
            System.err.println(
                    "Error loading classrooms: " + e.getMessage()
            );
        }
    }


    @FXML
    private void handleChangeClassroom() {
        if (dashboardController != null) {

            // Save muna ang current reservation details bago umalis sa page
            dashboardController.saveReservationDraft(captureReservationState());

            // Return sa classroom list para makapili ulit
            dashboardController.showClassroomList();
        }
    }



    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;
    }


    private void applySelectedClassroom(Classroom classroom) {
        this.selectedClassroom = classroom;

        // I-update ang preview gamit ang image ng selected classroom
        updateClassroomImagePreview(classroom.getImagePath());

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText(
                    classroom.getClassroomName()
            );
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    classroom.getClassroomCode()
                            + " · Capacity: "
                            + classroom.getCapacity()
            );
        }

        updateSummary();
    }


    // Ipinapakita ang classroom image o NO IMAGE placeholder
    private void updateClassroomImagePreview(String imagePath) {

        // Gumagawa ng unique ID para sa kasalukuyang image request
        int currentRequestId = ++classroomImageRequestId;

        if (classroomImagePreview == null
                || noClassroomImageLabel == null) {
            return;
        }

        // Inaalis ang dating image sa preview
        classroomImagePreview.getChildren().removeIf(
                node -> node instanceof ImageView
        );

        // NO IMAGE muna ang ipapakita habang naglo-load
        noClassroomImageLabel.setVisible(true);
        noClassroomImageLabel.setManaged(true);

        // Kapag walang image path, placeholder lang ang ipapakita
        if (imagePath == null || imagePath.isBlank()) {
            return;
        }

        try {
            String path = imagePath.trim();
            Image image;

            // Binabasa ang image gamit ang file URL o local file path
            if (path.startsWith("file:/")) {
                image = new Image(path, true);
            } else {
                File imageFile = new File(path);

                if (!imageFile.exists() || !imageFile.isFile()) {
                    return;
                }

                image = new Image(
                        imageFile.toURI().toString(),
                        true
                );
            }

            ImageView imageView = new ImageView(image);

            imageView.setFitWidth(100);
            imageView.setFitHeight(50);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);

            classroomImagePreview.getChildren().add(imageView);

            // Sinisigurado na ang kasalukuyang request lang ang makakapag-update
            image.progressProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        // Hindi pinapansin ang lumang image request
                        if (currentRequestId != classroomImageRequestId) {
                            return;
                        }

                        if (newValue.doubleValue() >= 1.0
                                && !image.isError()) {

                            noClassroomImageLabel.setVisible(false);
                            noClassroomImageLabel.setManaged(false);
                        }
                    }
            );

            // Hinahandle ang error kung hindi ma-load ang image
            image.errorProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        // Hindi pinapansin ang error ng lumang request
                        if (currentRequestId != classroomImageRequestId) {
                            return;
                        }

                        if (newValue) {
                            classroomImagePreview.getChildren()
                                    .remove(imageView);

                            noClassroomImageLabel.setVisible(true);
                            noClassroomImageLabel.setManaged(true);

                            System.err.println(
                                    "Error loading classroom image: "
                                            + image.getException()
                            );
                        }
                    }
            );

            // Sinisigurado kung tapos na ang loading bago pa naidagdag ang listener
            if (currentRequestId == classroomImageRequestId
                    && image.getProgress() >= 1.0
                    && !image.isError()) {

                noClassroomImageLabel.setVisible(false);
                noClassroomImageLabel.setManaged(false);
            }

        } catch (Exception e) {
            // Ipinapakita ang placeholder kapag may loading exception
            if (currentRequestId == classroomImageRequestId) {

                noClassroomImageLabel.setVisible(true);
                noClassroomImageLabel.setManaged(true);
            }

            System.err.println(
                    "Error loading classroom image: "
                            + e.getMessage()
            );
        }
    }

    public void setSelectedClassroom(Classroom classroom) {
        if (classroom != null) {
            applySelectedClassroom(classroom);
        }
    }

    @FXML
    private void handleRemoveClassroom() {
        // Remove the selected classroom
        selectedClassroom = null;

        // Ibalik ang preview sa NO IMAGE
        updateClassroomImagePreview(null);


        // Update classroom labels
        selectedClassroomNameLabel.setText("No classroom selected");
        selectedClassroomDetailsLabel.setText("Equipment-only reservation");

        // Update reservation summary
        updateSummary();

        // Disable submission until availability is checked again
        submitReservationButton.setDisable(true);

        // Reset availability status
        setAvailability(
                false,
                "Check availability again",
                "Please check availability again."
        );
    }

    // Kinukuha ang current form data para pansamantalang ma-save
    public ReservationFormState captureReservationState() {
        return new ReservationFormState(
                selectedClassroom,
                reservationDate,
                startTime,
                endTime,
                new ArrayList<>(cartItems)
        );
    }

    // Ibinabalik ang saved form data kapag bumalik sa reservation page
    public void restoreReservationState(ReservationFormState state) {
        if (state == null) {
            return;
        }

        // Restore selected classroom
        if (state.getClassroom() != null) {
            applySelectedClassroom(state.getClassroom());
        } else {
            selectedClassroom = null;
            updateClassroomImagePreview(null);

            if (selectedClassroomNameLabel != null) {
                selectedClassroomNameLabel.setText("No classroom selected");
            }

            if (selectedClassroomDetailsLabel != null) {
                selectedClassroomDetailsLabel.setText(
                        "Equipment-only reservation"
                );
            }
        }


        // Restore equipment selections at quantities
        cartItems.clear();
        cartItems.addAll(state.getItems());

        // Restore reservation date
        reservationDate = state.getDate();
        if (reservationDatePicker != null) {
            reservationDatePicker.setValue(state.getDate());
        }

        // Restore start at end time
        startTime = state.getStart();
        endTime = state.getEnd();

        if (startTimeComboBox != null) {
            startTimeComboBox.setValue(state.getStart());
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setValue(state.getEnd());
        }

        // Rebuild equipment rows at summary gamit ang restored data
        rebuildEquipmentRows();
        updateSummary();

        // Availability ay kailangang i-check ulit sa bagong classroom
        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }

        // I-reset ang dating availability result
        setAvailability(
                false,
                "Check availability again",
                "Please check availability for the selected classroom."
        );
    }


    /* ================= STEP 2: EQUIPMENT ================= */

    private void loadEquipment() {
        try {
            List<Equipment> equipmentList =
                    equipmentService.getAllEquipment();

            equipmentCache.clear();

            for (Equipment e : equipmentList) {
                equipmentCache.put(e.getEquipmentId(), e);
            }

            rebuildEquipmentRows();

        } catch (Exception e) {
            System.err.println(
                    "Error loading equipment: " + e.getMessage()
            );
        }
    }


    @FXML
    private void handleAddEquipment() {

        if (dashboardController == null) {
            setStatus("Unable to open Equipment List.", true);
            return;
        }

        // Save the current reservation draft before navigating
        dashboardController.saveReservationDraft(
                captureReservationState()
        );

        // Navigate to Equipment List
        dashboardController.showEquipmentList();
    }

    // Public method para ma-add ang equipment mula sa ibang controller
    public boolean addEquipmentFromNavigation(Equipment equipment) {
        return addEquipmentToCart(equipment);
    }

    /**
     * Encapsulates the process of adding equipment
     * to the reservation cart.
     */
    private boolean addEquipmentToCart(Equipment equipment) {

        if (equipment == null) {
            return false;
        }

        Equipment selectedEquipment =
                equipmentCache.get(equipment.getEquipmentId());

        if (selectedEquipment == null) {
            selectedEquipment = equipmentService.findById(
                    equipment.getEquipmentId()
            );

            if (selectedEquipment == null) {
                setStatus(
                        "Equipment could not be found in the database.",
                        true
                );

                return false;
            }

            equipmentCache.put(
                    selectedEquipment.getEquipmentId(),
                    selectedEquipment
            );
        }

        // Default availability is based on total equipment stock
        int databaseAvailable = selectedEquipment.getTotalQuantity();

// Check schedule-based availability only when a complete schedule is selected
        if (reservationDate != null
                && startTime != null
                && endTime != null) {

            if (!startTime.isBefore(endTime)) {
                setStatus(
                        "End time must be after start time.",
                        true
                );

                return false;
            }

            databaseAvailable = equipmentService.getAvailableQuantity(
                    selectedEquipment.getEquipmentId(),
                    reservationDate,
                    startTime,
                    endTime
            );

            if (databaseAvailable <= 0) {
                setStatus(
                        selectedEquipment.getEquipmentName()
                                + " is unavailable for the selected schedule.",
                        true
                );

                return false;
            }
        }

        // Check whether the equipment already exists in the cart
        for (ReservationItem item : cartItems) {

            if (item.getEquipmentId()
                    == selectedEquipment.getEquipmentId()) {

                // Draft cart quantity must not exceed DB availability
                if (item.getQuantity() >= databaseAvailable) {

                    setStatus(
                            "Only " + databaseAvailable
                                    + " unit(s) available for "
                                    + selectedEquipment.getEquipmentName()
                                    + " during your selected schedule.",
                            true
                    );

                    return false;
                }

                // Increase existing cart quantity
                item.setQuantity(item.getQuantity() + 1);

                refreshCartAfterEquipmentChange();

                setStatus(
                        "Added " + selectedEquipment.getEquipmentName(),
                        false
                );

                return true;
            }
        }

        if (databaseAvailable <= 0) {
            setStatus(
                    selectedEquipment.getEquipmentName()
                            + " is currently out of stock.",
                    true
            );

            return false;
        }

        // Add a new equipment item if at least one unit is available
        ReservationItem newItem = new ReservationItem(
                selectedEquipment.getEquipmentId(),
                1
        );

        newItem.setEquipmentName(
                selectedEquipment.getEquipmentName()
        );

        newItem.setEquipmentCode(
                selectedEquipment.getEquipmentCode()
        );

        cartItems.add(newItem);

        refreshCartAfterEquipmentChange();

        setStatus(
                "Added " + selectedEquipment.getEquipmentName(),
                false
        );

        return true;
    }


    /**
     * Updates the cart UI and invalidates the previous
     * availability check whenever the cart changes.
     */
    private void refreshCartAfterEquipmentChange() {

        rebuildEquipmentRows();
        updateSummary();
        resetAvailabilityCheck();
    }


    private void rebuildEquipmentRows() {
        if (equipmentRowsContainer == null) {
            return;
        }

        equipmentRowsContainer.getChildren().clear();

        for (ReservationItem item : cartItems) {
            equipmentRowsContainer.getChildren().add(
                    buildEquipmentRow(item)
            );
        }
    }

    private HBox buildEquipmentRow(ReservationItem item) {

        StackPane thumb = new StackPane();
        thumb.getStyleClass().add("equipment-thumb");

        thumb.setMinSize(52, 52);
        thumb.setPrefSize(52, 52);
        thumb.setMaxSize(52, 52);

        Label nameLabel =
                new Label(item.getEquipmentName());

        nameLabel.getStyleClass().add(
                "equipment-row-name"
        );

        Equipment eq =
                equipmentCache.get(item.getEquipmentId());

        int totalStock = eq != null ? eq.getTotalQuantity() : 0;

        Label availableLabel = new Label("Total stock: " + totalStock);

        availableLabel.getStyleClass().add(
                "equipment-row-available"
        );

        VBox infoBox =
                new VBox(2, nameLabel, availableLabel);

        infoBox.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(
                infoBox,
                Priority.ALWAYS
        );

        Button minus = new Button("−");
        minus.getStyleClass().add("qty-button");

        minus.setOnAction(
                e -> changeQuantity(item, -1)
        );

        Label qtyLabel =
                new Label(String.valueOf(item.getQuantity()));

        qtyLabel.getStyleClass().add("qty-value");

        Button plus = new Button("+");
        plus.getStyleClass().add("qty-button");

        plus.setOnAction(
                e -> changeQuantity(item, +1)
        );

        Button remove = new Button("×");
        remove.getStyleClass().add("remove-button");

        remove.setOnAction(
                e -> removeItem(item)
        );

        HBox row =
                new HBox(
                        16,
                        thumb,
                        infoBox,
                        minus,
                        qtyLabel,
                        plus,
                        remove
                );

        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("equipment-row");

        return row;
    }

    private void changeQuantity(
            ReservationItem item,
            int delta
    ) {
        int newQty = item.getQuantity() + delta;

        if (newQty < 1) {
            return;
        }

        // Decrease is always allowed for an existing cart item
        if (delta < 0) {
            item.setQuantity(newQty);

            rebuildEquipmentRows();
            updateSummary();
            resetAvailabilityCheck();
            return;
        }


        Equipment eq =
                equipmentCache.get(item.getEquipmentId());

        if (eq == null) {
            setStatus(
                    "Equipment information could not be loaded.",
                    true
            );
            return;
        }

        // Default availability is based on total equipment stock
        int available = eq.getTotalQuantity();

// Check schedule-based availability only when a complete schedule is selected
        if (reservationDate != null
                && startTime != null
                && endTime != null) {

            if (!startTime.isBefore(endTime)) {
                setStatus(
                        "End time must be after start time.",
                        true
                );
                return;
            }

            available = equipmentService.getAvailableQuantity(
                    item.getEquipmentId(),
                    reservationDate,
                    startTime,
                    endTime
            );
        }

        if (newQty > available) {
            setStatus(
                    "Only " + available
                            + " unit(s) available for the selected schedule.",
                    true
            );
            return;
        }

        item.setQuantity(newQty);

        rebuildEquipmentRows();
        updateSummary();
        resetAvailabilityCheck();
    }

    @FXML
    private void handleDecreaseQuantity(ActionEvent event) {
        // Hindi na ginagamit (dynamic buttons na),
        // pero kailangan ng FXML.
    }

    @FXML
    private void handleIncreaseQuantity(ActionEvent event) {
        // Hindi na ginagamit (dynamic buttons na),
        // pero kailangan ng FXML.
    }

    @FXML
    private void handleRemoveEquipment(ActionEvent event) {
        // Hindi na ginagamit (dynamic buttons na),
        // pero kailangan ng FXML.
    }

    private void removeItem(ReservationItem item) {
        cartItems.remove(item);

        rebuildEquipmentRows();
        updateSummary();
        resetAvailabilityCheck();

        setStatus(
                "Removed " + item.getEquipmentName(),
                false
        );
    }

    /* ================= STEP 3: DATE & TIME ================= */

    private void loadTimeSlots() {

        // Generate hourly start time choices from 12 AM to 11 PM
        List<LocalTime> startSlots = new ArrayList<>();

        for (int hour = 0; hour < 24; hour++) {
            startSlots.add(LocalTime.of(hour, 0));
        }

        // Generate end time choices, including 11:59 PM
        List<LocalTime> endSlots = new ArrayList<>();

        for (int hour = 1; hour < 24; hour++) {
            endSlots.add(LocalTime.of(hour, 0));
        }

        // Add end-of-day option
        endSlots.add(LocalTime.of(23, 59));

        // Format time display using 12-hour format (AM/PM)
        StringConverter<LocalTime> conv =
                new StringConverter<>() {

                    @Override
                    public String toString(LocalTime time) {
                        if (time == null) {
                            return "";
                        }

                        return time.format(TIME_FORMATTER);
                    }

                    @Override
                    public LocalTime fromString(String text) {
                        if (text == null || text.isBlank()) {
                            return null;
                        }

                        return LocalTime.parse(
                                text,
                                TIME_FORMATTER
                        );
                    }
                };

        // START TIME: 12:00 AM hanggang 11:00 PM
        if (startTimeComboBox != null) {
            startTimeComboBox.setItems(
                    FXCollections.observableArrayList(startSlots)
            );

            startTimeComboBox.setConverter(conv);
        }

        // END TIME: hourly choices at 11:59 PM
        if (endTimeComboBox != null) {
            endTimeComboBox.setItems(
                    FXCollections.observableArrayList(endSlots)
            );

            endTimeComboBox.setConverter(conv);
        }
    }

    private void setupDateTimeListeners() {

        // ================= CALENDAR PICKER SETUP =================

        if (reservationDatePicker != null) {

            // Date display format: Nov 28, 2026
            DateTimeFormatter dateFormatter =
                    DateTimeFormatter.ofPattern("MMM dd, yyyy");

            reservationDatePicker.setConverter(
                    new StringConverter<LocalDate>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(dateFormatter);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    dateFormatter
                            );
                        }
                    }
            );

            // Disable past dates
            reservationDatePicker.setDayCellFactory(
                    picker -> new DateCell() {

                        @Override
                        public void updateItem(
                                LocalDate date,
                                boolean empty
                        ) {
                            super.updateItem(date, empty);

                            if (empty || date == null) {
                                setDisable(false);
                                setStyle("");
                                return;
                            }

                            // Past dates cannot be selected
                            setDisable(
                                    date.isBefore(LocalDate.now())
                            );
                        }
                    }
            );

            // Date selection listener
            reservationDatePicker.valueProperty().addListener(
                    (obs, oldValue, newValue) -> {
                        reservationDate = newValue;
                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        // ================= START TIME LISTENER =================

        if (startTimeComboBox != null) {
            startTimeComboBox.valueProperty().addListener(
                    (obs, oldValue, newValue) -> {
                        startTime = newValue;
                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        // ================= END TIME LISTENER =================

        if (endTimeComboBox != null) {
            endTimeComboBox.valueProperty().addListener(
                    (obs, oldValue, newValue) -> {
                        endTime = newValue;
                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }

    /* ================= STEP 4: SUMMARY / SUBMIT ================= */

    private void updateSummary() {

        if (summaryClassroomLabel != null) {
            summaryClassroomLabel.setText(
                    selectedClassroom != null
                            ? selectedClassroom.getClassroomName()
                            : "Not selected"
            );
        }

        if (summaryEquipmentContainer != null) {
            summaryEquipmentContainer.getChildren().clear();

            if (cartItems.isEmpty()) {

                Label empty =
                        new Label("No equipment selected");

                empty.getStyleClass().add(
                        "summary-field-value"
                );

                summaryEquipmentContainer.getChildren().add(
                        empty
                );

            } else {

                for (ReservationItem item : cartItems) {

                    Label l = new Label(
                            item.getEquipmentName()
                                    + " × "
                                    + item.getQuantity()
                    );

                    l.getStyleClass().add(
                            "summary-field-value"
                    );

                    summaryEquipmentContainer.getChildren().add(
                            l
                    );
                }
            }
        }

        // SUMMARY DATE - Month Day, Year format
        if (summaryDateLabel != null) {
            summaryDateLabel.setText(
                    reservationDate != null
                            ? reservationDate.format(
                            DateTimeFormatter.ofPattern(
                                    "MMM d, yyyy",
                                    Locale.ENGLISH
                            )
                    )
                            : "Not selected"
            );
        }

        // SUMMARY TIME - 12-hour AM/PM format
        if (summaryTimeLabel != null) {
            summaryTimeLabel.setText(
                    startTime != null && endTime != null
                            ? startTime.format(TIME_FORMATTER)
                            + " – "
                            + endTime.format(TIME_FORMATTER)
                            : "Not selected"
            );
        }
    }


    @FXML
    private void handleCheckAvailability() {

        // Validate muna ang reservation details
        String problem = validateForm();

        if (problem != null) {
            setAvailability(
                    false,
                    "✗ " + problem,
                    "Please review your reservation details."
            );

            if (submitReservationButton != null) {
                submitReservationButton.setDisable(true);
            }

            return;
        }

        // Kunin ang classroom ID, null kung equipment-only
        Integer classroomId = selectedClassroom != null
                ? selectedClassroom.getClassroomId()
                : null;

        try {

            // Check kung available ang classroom at equipment
            boolean available =
                    reservationService.areResourcesAvailable(
                            classroomId,
                            reservationDate,
                            startTime,
                            endTime,
                            new ArrayList<>(cartItems)
                    );

            // Kapag available lahat ng resources
            if (available) {

                setAvailability(
                        true,
                        "✓ All resources are available",
                        "Your selected schedule is available."
                );

                if (submitReservationButton != null) {
                    submitReservationButton.setDisable(false);
                }

                return;
            }

            // Kapag may conflict, disable muna ang Submit
            if (submitReservationButton != null) {
                submitReservationButton.setDisable(true);
            }

            // Default conflict message
            String conflictMessage =
                    "The classroom or equipment is unavailable "
                            + "for the selected schedule. "
                            + "Please choose another schedule or resource.";

            // Kung may classroom na selected,
            // kunin ang available time ranges sa araw na iyon
            if (classroomId != null) {

                List<AvailableTimeSlot> availableSlots =
                        reservationService.getAvailableTimeSlots(
                                classroomId,
                                reservationDate,
                                LocalTime.MIDNIGHT,
                                LocalTime.of(23, 59)
                        );

                // Build available and booked time lists
                StringBuilder message = new StringBuilder();

               // ===============================
              // AVAILABLE CLASSROOM TIMES
             // ===============================
                message.append("Available classroom times:\n");

                if (availableSlots.isEmpty()) {

                    message.append("No available time slots for this date.\n");

                } else {

                    for (AvailableTimeSlot slot : availableSlots) {

                        String formattedStart =
                                slot.getStartTime().format(TIME_FORMATTER);

                        String formattedEnd =
                                slot.getEndTime().format(TIME_FORMATTER);

                        message.append("• ")
                                .append(formattedStart)
                                .append(" - ")
                                .append(formattedEnd)
                                .append("\n");
                    }
                }

             // ===============================
              // BOOKED CLASSROOM TIMES
              // ===============================
                message.append("\nBooked classroom times:\n");

                List<Reservation> bookedReservations =
                        reservationService.getReservationsByClassroomAndDate(
                                classroomId,
                                reservationDate
                        );

                if (bookedReservations.isEmpty()) {

                    message.append("No booked times for this date.\n");

                } else {

                    for (Reservation booked : bookedReservations) {

                        String bookedStart =
                                booked.getStartTime().format(TIME_FORMATTER);

                        String bookedEnd =
                                booked.getEndTime().format(TIME_FORMATTER);

                        message.append("• ")
                                .append(bookedStart)
                                .append(" - ")
                                .append(bookedEnd)
                                .append("\n");
                    }
                }

                conflictMessage = message.toString();
            }

            // Display conflict and available times
            setAvailability(
                    false,
                    "✗ Resources unavailable",
                    conflictMessage
            );

        } catch (Exception e) {

            // Kapag may database/service error,
            // huwag ipagpalagay na available ang reservation
            if (submitReservationButton != null) {
                submitReservationButton.setDisable(true);
            }

            setAvailability(
                    false,
                    "Unable to check availability",
                    "An error occurred while checking availability. "
                            + "Please try again."
            );

            System.err.println(
                    "Availability check error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    @FXML
    private void handleSubmitReservation() {

        // Validate reservation details
        String problem = validateForm();

        if (problem != null) {
            setStatus(problem, true);
            return;
        }

        // Require a successful availability check before submission
        if (submitReservationButton == null
                || submitReservationButton.isDisable()) {

            setStatus(
                    "Please check availability before submitting.",
                    true
            );
            return;
        }

        // Dashboard controller is required for the success overlay
        if (dashboardController == null) {
            setStatus(
                    "Dashboard connection is unavailable. Please try again.",
                    true
            );
            return;
        }

        try {

            var user = SessionManager.getCurrentUser();

            if (user == null) {
                setStatus(
                        "No active session. Log in again.",
                        true
                );
                return;
            }

            // Generate reservation code
            String code =
                    "RES-"
                            + UUID.randomUUID()
                            .toString()
                            .substring(0, 8)
                            .toUpperCase();

            // Get classroom information if selected
            Integer classroomId = selectedClassroom != null
                    ? selectedClassroom.getClassroomId()
                    : null;

            String classroomName = selectedClassroom != null
                    ? selectedClassroom.getClassroomName()
                    : null;

            // Create reservation object
            Reservation reservation =
                    new Reservation(
                            code,
                            user.getUserId(),
                            classroomId,
                            reservationDate,
                            startTime,
                            endTime
                    );

            reservation.setUserName(user.getFullName());
            reservation.setClassroomName(classroomName);
            reservation.setStatus("Pending");

            // Save reservation and equipment items
            boolean ok =
                    reservationService.createReservationWithItems(
                            reservation,
                            new ArrayList<>(cartItems)
                    );

            // Show success overlay after successful database submission
            if (ok) {

                new ReservationSuccessDialog(
                        dashboardController,
                        code,
                        dashboardController::showMyReservations,
                        this::resetForm
                );

            } else {

                setStatus(
                        "Failed to submit reservation.",
                        true
                );
            }

        } catch (Exception e) {

            setStatus(
                    "Error submitting reservation. Please try again.",
                    true
            );

            System.err.println(
                    "Reservation submission error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }


    private String validateForm() {

        if (selectedClassroom == null && cartItems.isEmpty()) {
            return "Please select a classroom or add at least one equipment.";
        }

        if (reservationDate == null) {
            return "Please select a date.";
        }

        // Past dates are not allowed
        if (reservationDate.isBefore(LocalDate.now())) {
            return "Reservation date cannot be in the past.";
        }

        if (startTime == null || endTime == null) {
            return "Please select start and end time.";
        }

        if (!startTime.isBefore(endTime)) {
            return "End time must be after start time.";
        }

        // Prevent booking a time that has already started today
        if (reservationDate.equals(LocalDate.now())
                && startTime.isBefore(LocalTime.now())) {
            return "Start time has already passed. Please select a future time.";
        }

        return null;
    }


    private void resetForm() {

        // Clear selected classroom
        selectedClassroom = null;

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText("No classroom selected");
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    "Equipment-only reservation"
            );
        }

        // Reset classroom image preview
        updateClassroomImagePreview(null);

        // Clear equipment cart
        cartItems.clear();

        // Clear date and time
        reservationDate = null;
        startTime = null;
        endTime = null;

        if (reservationDatePicker != null) {
            reservationDatePicker.setValue(null);
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.getSelectionModel().clearSelection();
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.getSelectionModel().clearSelection();
        }

        // Disable submit until availability is checked again
        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }

        // Rebuild form and summary
        rebuildEquipmentRows();
        updateSummary();

        // Reset availability status
        setAvailability(
                false,
                "Not checked",
                "Select your resources and schedule, then check availability."
        );
    }

    /* ================= HELPERS ================= */

    // Reset availability kapag may binago sa reservation details
    private void resetAvailabilityCheck() {

        // Disable Submit until availability is checked again
        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }

        // Reset availability display
        setAvailability(
                false,
                "Check availability again",
                "Reservation details have changed. "
                        + "Please check availability again."
        );
    }

    private void setStatus(
            String message,
            boolean isError
    ) {
        if (availabilityTitleLabel != null) {
            availabilityTitleLabel.setText(
                    isError
                            ? "✗ " + message
                            : message
            );
        }

        if (availabilityMessageLabel != null) {
            availabilityMessageLabel.setText("");
        }

        System.out.println(
                (isError ? "[ERROR] " : "[OK] ")
                        + message
        );
    }

    private void setAvailability(
            boolean ok,
            String title,
            String message
    ) {
        if (availabilityTitleLabel != null) {
            availabilityTitleLabel.setText(title);
        }

        if (availabilityMessageLabel != null) {
            availabilityMessageLabel.setText(message);
        }
    }
}
