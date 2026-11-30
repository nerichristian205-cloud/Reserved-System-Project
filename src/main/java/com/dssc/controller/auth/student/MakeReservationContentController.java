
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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class MakeReservationContentController {

    // =========================================================
    // OOP SERVICES
    // =========================================================

    private final EquipmentService equipmentService =
            new EquipmentServiceImpl(new EquipmentDAOImpl());

    private final ClassroomService classroomService =
            new ClassroomServiceImpl(new ClassroomDAOImpl());

    private final ReservationService reservationService =
            new ReservationServiceImpl(
                    new ReservationDAOImpl(),
                    new ReservationItemDAOImpl()
            );

    // =========================================================
    // RESERVATION FORM STATE
    // =========================================================

    private Classroom selectedClassroom;

    private int classroomImageRequestId;

    // Actual event schedule.
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;

    // Independent equipment borrowing schedule.
    private LocalDate equipmentBorrowDate;
    private LocalTime equipmentBorrowTime;

    // Equipment return schedule.
    private LocalDate returnDate;
    private LocalTime returnTime;

    private StudentDashboardController dashboardController;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "MMM dd, yyyy",
                    Locale.ENGLISH
            );

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "h:mm a",
                    Locale.ENGLISH
            );

    private final ObservableList<ReservationItem> cartItems =
            FXCollections.observableArrayList();

    private final Map<Integer, Equipment> equipmentCache =
            new LinkedHashMap<>();

    // =========================================================
    // RESERVATION DRAFT STATE
    // =========================================================

    public static class ReservationFormState {

        private final Classroom classroom;

        private final LocalDate date;
        private final LocalTime start;
        private final LocalTime end;

        private final LocalDate equipmentBorrowDate;
        private final LocalTime equipmentBorrowTime;

        private final LocalDate returnDate;
        private final LocalTime returnTime;

        private final String purpose;

        private final List<ReservationItem> items;

        public ReservationFormState(
                Classroom classroom,
                LocalDate date,
                LocalTime start,
                LocalTime end,
                LocalDate equipmentBorrowDate,
                LocalTime equipmentBorrowTime,
                LocalDate returnDate,
                LocalTime returnTime,
                String purpose,
                List<ReservationItem> items
        ) {
            this.classroom = classroom;

            this.date = date;
            this.start = start;
            this.end = end;

            this.equipmentBorrowDate = equipmentBorrowDate;
            this.equipmentBorrowTime = equipmentBorrowTime;

            this.returnDate = returnDate;
            this.returnTime = returnTime;

            this.purpose = purpose;

            this.items = new ArrayList<>();

            if (items != null) {
                for (ReservationItem item : items) {

                    if (item == null) {
                        continue;
                    }

                    ReservationItem copy = new ReservationItem(
                            item.getEquipmentId(),
                            item.getQuantity()
                    );

                    copy.setEquipmentName(item.getEquipmentName());
                    copy.setEquipmentCode(item.getEquipmentCode());

                    this.items.add(copy);
                }
            }
        }

        public Classroom getClassroom() {
            return classroom;
        }

        public LocalDate getDate() {
            return date;
        }

        public LocalTime getStart() {
            return start;
        }

        public LocalTime getEnd() {
            return end;
        }

        public LocalDate getEquipmentBorrowDate() {
            return equipmentBorrowDate;
        }

        public LocalTime getEquipmentBorrowTime() {
            return equipmentBorrowTime;
        }

        public LocalDate getReturnDate() {
            return returnDate;
        }

        public LocalTime getReturnTime() {
            return returnTime;
        }

        public String getPurpose() {
            return purpose;
        }

        public List<ReservationItem> getItems() {
            return new ArrayList<>(items);
        }
    }

    // =========================================================
    // FXML CONTROLS
    // =========================================================

    @FXML private StackPane classroomImagePreview;
    @FXML private Label noClassroomImageLabel;

    @FXML private VBox equipmentRowsContainer;

    @FXML private VBox equipmentBorrowScheduleBox;
    @FXML private DatePicker equipmentBorrowDatePicker;
    @FXML private ComboBox<LocalTime> equipmentBorrowTimeComboBox;

    @FXML private VBox returnScheduleBox;
    @FXML private DatePicker returnDatePicker;
    @FXML private ComboBox<LocalTime> returnTimeComboBox;

    @FXML private Label selectedClassroomNameLabel;
    @FXML private Label selectedClassroomDetailsLabel;

    @FXML private DatePicker reservationDatePicker;
    @FXML private ComboBox<LocalTime> startTimeComboBox;
    @FXML private ComboBox<LocalTime> endTimeComboBox;

    @FXML private TextField purposeTextField;
    @FXML private Label purposeCountLabel;

    @FXML private Label summaryClassroomLabel;
    @FXML private VBox summaryEquipmentContainer;
    @FXML private Label summaryDateLabel;
    @FXML private Label summaryTimeLabel;
    @FXML private Label summaryReturnDateLabel;
    @FXML private Label summaryPurposeLabel;

    @FXML private VBox availabilityBox;
    @FXML private Label availabilityTitleLabel;
    @FXML private Label availabilityMessageLabel;

    @FXML private Label submitStatusLabel;
    @FXML private Button submitReservationButton;

    // =========================================================
    // INITIALIZATION
    // =========================================================

    @FXML
    public void initialize() {

        loadClassrooms();
        loadEquipment();

        loadTimeSlots();

        setupDateTimeListeners();
        setupEquipmentBorrowScheduleListeners();
        setupReturnScheduleListeners();
        setupPurposeInput();

        updateEquipmentBorrowDateRules();
        updateReturnDateRules();

        updateReturnScheduleVisibility();
        updateSummary();

        if (reservationDatePicker != null) {
            reservationDatePicker.setEditable(false);
        }

        if (equipmentBorrowDatePicker != null) {
            equipmentBorrowDatePicker.setEditable(false);
        }

        if (returnDatePicker != null) {
            returnDatePicker.setEditable(false);
        }

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }
    }

    private void loadClassrooms() {
        try {
            classroomService.getAllClassrooms();
        } catch (Exception e) {
            System.err.println(
                    "Error loading classrooms: " + e.getMessage()
            );
        }
    }

    private void loadEquipment() {
        try {
            List<Equipment> equipmentList =
                    equipmentService.getAllEquipment();

            equipmentCache.clear();

            for (Equipment equipment : equipmentList) {
                equipmentCache.put(
                        equipment.getEquipmentId(),
                        equipment
                );
            }

            rebuildEquipmentRows();

        } catch (Exception e) {
            System.err.println(
                    "Error loading equipment: " + e.getMessage()
            );
        }
    }

    public void setDashboardController(
            StudentDashboardController dashboardController
    ) {
        this.dashboardController = dashboardController;
    }

    // =========================================================
    // CLASSROOM SELECTION
    // =========================================================

    @FXML
    private void handleChangeClassroom() {

        if (dashboardController == null) {
            setStatus("Unable to open Classroom List.", true);
            return;
        }

        dashboardController.saveReservationDraft(
                captureReservationState()
        );

        dashboardController.showClassroomList();
    }

    public void setSelectedClassroom(Classroom classroom) {
        if (classroom != null) {
            applySelectedClassroom(classroom);
        }
    }

    private void applySelectedClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        selectedClassroom = classroom;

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
        resetAvailabilityCheck();
    }

    @FXML
    private void handleRemoveClassroom() {

        selectedClassroom = null;

        updateClassroomImagePreview(null);

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText(
                    "No classroom selected"
            );
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    "Equipment-only reservation"
            );
        }

        updateSummary();
        resetAvailabilityCheck();
    }

    // =========================================================
    // CLASSROOM IMAGE
    // =========================================================

    private void updateClassroomImagePreview(String imagePath) {

        int currentRequestId = ++classroomImageRequestId;

        if (classroomImagePreview == null
                || noClassroomImageLabel == null) {
            return;
        }

        classroomImagePreview.getChildren().removeIf(
                node -> node instanceof ImageView
        );

        noClassroomImageLabel.setVisible(true);
        noClassroomImageLabel.setManaged(true);

        if (imagePath == null || imagePath.isBlank()) {
            return;
        }

        try {
            String path = imagePath.trim();
            Image image;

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

            image.progressProperty().addListener(
                    (observable, oldValue, newValue) -> {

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

            image.errorProperty().addListener(
                    (observable, oldValue, newValue) -> {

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

            if (currentRequestId == classroomImageRequestId
                    && image.getProgress() >= 1.0
                    && !image.isError()) {

                noClassroomImageLabel.setVisible(false);
                noClassroomImageLabel.setManaged(false);
            }

        } catch (Exception e) {

            if (currentRequestId == classroomImageRequestId) {
                noClassroomImageLabel.setVisible(true);
                noClassroomImageLabel.setManaged(true);
            }

            System.err.println(
                    "Error loading classroom image: " + e.getMessage()
            );
        }
    }

    // =========================================================
    // FORM STATE SAVE / RESTORE
    // =========================================================

    public ReservationFormState captureReservationState() {

        return new ReservationFormState(
                selectedClassroom,
                reservationDate,
                startTime,
                endTime,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime,
                purposeTextField != null
                        ? purposeTextField.getText()
                        : "",
                new ArrayList<>(cartItems)
        );
    }

    public void restoreReservationState(ReservationFormState state) {

        if (state == null) {
            return;
        }

        if (state.getClassroom() != null) {
            applySelectedClassroom(state.getClassroom());
        } else {
            selectedClassroom = null;
            updateClassroomImagePreview(null);

            if (selectedClassroomNameLabel != null) {
                selectedClassroomNameLabel.setText(
                        "No classroom selected"
                );
            }

            if (selectedClassroomDetailsLabel != null) {
                selectedClassroomDetailsLabel.setText(
                        "Equipment-only reservation"
                );
            }
        }

        cartItems.clear();
        cartItems.addAll(state.getItems());

        reservationDate = state.getDate();
        startTime = state.getStart();
        endTime = state.getEnd();

        equipmentBorrowDate = state.getEquipmentBorrowDate();
        equipmentBorrowTime = state.getEquipmentBorrowTime();

        returnDate = state.getReturnDate();
        returnTime = state.getReturnTime();

        if (reservationDatePicker != null) {
            reservationDatePicker.setValue(reservationDate);
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.setValue(startTime);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setValue(endTime);
        }

        if (equipmentBorrowDatePicker != null) {
            equipmentBorrowDatePicker.setValue(equipmentBorrowDate);
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.setValue(equipmentBorrowTime);
        }

        if (returnDatePicker != null) {
            returnDatePicker.setValue(returnDate);
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.setValue(returnTime);
        }

        if (purposeTextField != null) {
            purposeTextField.setText(state.getPurpose());
        }

        rebuildEquipmentRows();

        updateEquipmentBorrowDateRules();
        updateReturnDateRules();

        clearInvalidBorrowSchedule();
        clearInvalidReturnSchedule();

        updateSummary();
        resetAvailabilityCheck();
    }

    // =========================================================
    // EQUIPMENT NAVIGATION
    // =========================================================

    @FXML
    private void handleAddEquipment() {

        if (dashboardController == null) {
            setStatus("Unable to open Equipment List.", true);
            return;
        }

        dashboardController.saveReservationDraft(
                captureReservationState()
        );

        dashboardController.showEquipmentList();
    }

    public boolean addEquipmentFromNavigation(Equipment equipment) {
        return addEquipmentToCart(equipment);
    }

    // =========================================================
    // EQUIPMENT CART
    // =========================================================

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

        int availableQuantity =
                getAvailableQuantityForCurrentForm(selectedEquipment);

        for (ReservationItem item : cartItems) {

            if (item.getEquipmentId()
                    == selectedEquipment.getEquipmentId()) {

                if (item.getQuantity() >= availableQuantity) {
                    setStatus(
                            "Only " + availableQuantity
                                    + " unit(s) available for "
                                    + selectedEquipment.getEquipmentName()
                                    + " during the selected period.",
                            true
                    );
                    return false;
                }

                item.setQuantity(item.getQuantity() + 1);

                refreshCartAfterEquipmentChange();

                setStatus(
                        "Added " + selectedEquipment.getEquipmentName(),
                        false
                );

                return true;
            }
        }

        if (availableQuantity <= 0) {
            setStatus(
                    selectedEquipment.getEquipmentName()
                            + " is unavailable for the selected period.",
                    true
            );
            return false;
        }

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

    private int getAvailableQuantityForCurrentForm(Equipment equipment) {

        if (equipment == null) {
            return 0;
        }

        if (equipmentBorrowDate != null
                && equipmentBorrowTime != null
                && returnDate != null
                && returnTime != null) {

            return equipmentService.getAvailableQuantity(
                    equipment.getEquipmentId(),
                    equipmentBorrowDate,
                    equipmentBorrowTime,
                    returnDate,
                    returnTime
            );
        }

        /*
         * When the borrow schedule is already selected but the return
         * schedule is not yet complete, use the event end as a temporary
         * availability estimate. The final check always uses the full
         * borrow-to-return period.
         */
        if (equipmentBorrowDate != null
                && equipmentBorrowTime != null
                && reservationDate != null
                && endTime != null) {

            LocalDateTime borrowStart = LocalDateTime.of(
                    equipmentBorrowDate,
                    equipmentBorrowTime
            );

            LocalDateTime eventEnd = LocalDateTime.of(
                    reservationDate,
                    endTime
            );

            if (borrowStart.isBefore(eventEnd)) {
                return equipmentService.getAvailableQuantity(
                        equipment.getEquipmentId(),
                        equipmentBorrowDate,
                        equipmentBorrowTime,
                        reservationDate,
                        endTime
                );
            }
        }

        /*
         * The user may add equipment before setting the event or
         * borrowing schedule. Final submission still requires all
         * applicable dates and times.
         */
        return equipment.getTotalQuantity();
    }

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

        updateReturnScheduleVisibility();
    }

    private HBox buildEquipmentRow(ReservationItem item) {

        StackPane thumb = new StackPane();
        thumb.getStyleClass().add("equipment-thumb");
        thumb.setMinSize(52, 52);
        thumb.setPrefSize(52, 52);
        thumb.setMaxSize(52, 52);

        Label nameLabel = new Label(item.getEquipmentName());
        nameLabel.getStyleClass().add("equipment-row-name");

        Equipment equipment =
                equipmentCache.get(item.getEquipmentId());

        int totalStock = equipment != null
                ? equipment.getTotalQuantity()
                : 0;

        Label availableLabel = new Label(
                "Total stock: " + totalStock
        );

        availableLabel.getStyleClass().add(
                "equipment-row-available"
        );

        VBox infoBox = new VBox(2, nameLabel, availableLabel);
        infoBox.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(infoBox, Priority.ALWAYS);

        Button minus = new Button("−");
        minus.getStyleClass().add("qty-button");
        minus.setOnAction(event -> changeQuantity(item, -1));

        Label quantityLabel =
                new Label(String.valueOf(item.getQuantity()));

        quantityLabel.getStyleClass().add("qty-value");

        Button plus = new Button("+");
        plus.getStyleClass().add("qty-button");
        plus.setOnAction(event -> changeQuantity(item, 1));

        Button remove = new Button("×");
        remove.getStyleClass().add("remove-button");
        remove.setOnAction(event -> removeItem(item));

        HBox row = new HBox(
                16,
                thumb,
                infoBox,
                minus,
                quantityLabel,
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

        int newQuantity = item.getQuantity() + delta;

        if (newQuantity < 1) {
            return;
        }

        if (delta > 0) {

            Equipment equipment =
                    equipmentCache.get(item.getEquipmentId());

            if (equipment == null) {
                setStatus(
                        "Equipment information could not be loaded.",
                        true
                );
                return;
            }

            int available =
                    getAvailableQuantityForCurrentForm(equipment);

            if (newQuantity > available) {
                setStatus(
                        "Only " + available
                                + " unit(s) are available for the selected period.",
                        true
                );
                return;
            }
        }

        item.setQuantity(newQuantity);

        rebuildEquipmentRows();
        updateSummary();
        resetAvailabilityCheck();
    }

    @FXML
    private void handleDecreaseQuantity(ActionEvent event) {
        // Dynamic equipment rows use their own event handlers.
    }

    @FXML
    private void handleIncreaseQuantity(ActionEvent event) {
        // Dynamic equipment rows use their own event handlers.
    }

    @FXML
    private void handleRemoveEquipment(ActionEvent event) {
        // Dynamic equipment rows use their own event handlers.
    }

    private void removeItem(ReservationItem item) {

        if (item == null) {
            return;
        }

        cartItems.remove(item);

        rebuildEquipmentRows();
        updateSummary();
        resetAvailabilityCheck();

        setStatus(
                "Removed " + item.getEquipmentName(),
                false
        );
    }

    // =========================================================
    // EQUIPMENT SCHEDULE VISIBILITY
    // =========================================================

    private void updateReturnScheduleVisibility() {

        boolean hasEquipment = !cartItems.isEmpty();

        if (equipmentBorrowScheduleBox != null) {
            equipmentBorrowScheduleBox.setVisible(hasEquipment);
            equipmentBorrowScheduleBox.setManaged(hasEquipment);
        }

        if (returnScheduleBox != null) {
            returnScheduleBox.setVisible(hasEquipment);
            returnScheduleBox.setManaged(hasEquipment);
        }

        if (!hasEquipment) {

            equipmentBorrowDate = null;
            equipmentBorrowTime = null;

            returnDate = null;
            returnTime = null;

            if (equipmentBorrowDatePicker != null) {
                equipmentBorrowDatePicker.setValue(null);
            }

            if (equipmentBorrowTimeComboBox != null) {
                equipmentBorrowTimeComboBox.setValue(null);
            }

            if (returnDatePicker != null) {
                returnDatePicker.setValue(null);
            }

            if (returnTimeComboBox != null) {
                returnTimeComboBox.setValue(null);
            }
        }
    }

    // =========================================================
    // TIME SLOT SETUP
    // =========================================================

    private void loadTimeSlots() {

        List<LocalTime> eventStartSlots = new ArrayList<>();

        for (int hour = 0; hour < 24; hour++) {
            eventStartSlots.add(LocalTime.of(hour, 0));
        }

        List<LocalTime> eventEndSlots = new ArrayList<>();

        for (int hour = 1; hour < 24; hour++) {
            eventEndSlots.add(LocalTime.of(hour, 0));
        }

        eventEndSlots.add(LocalTime.of(23, 59));

        List<LocalTime> equipmentTimeSlots = new ArrayList<>();
        equipmentTimeSlots.add(LocalTime.MIDNIGHT);

        for (int hour = 1; hour < 24; hour++) {
            equipmentTimeSlots.add(LocalTime.of(hour, 0));
        }

        equipmentTimeSlots.add(LocalTime.of(23, 59));

        StringConverter<LocalTime> converter =
                new StringConverter<>() {

                    @Override
                    public String toString(LocalTime time) {
                        return time == null
                                ? ""
                                : time.format(TIME_FORMATTER);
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

        if (startTimeComboBox != null) {
            startTimeComboBox.setItems(
                    FXCollections.observableArrayList(eventStartSlots)
            );
            startTimeComboBox.setConverter(converter);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setItems(
                    FXCollections.observableArrayList(eventEndSlots)
            );
            endTimeComboBox.setConverter(converter);
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.setItems(
                    FXCollections.observableArrayList(equipmentTimeSlots)
            );
            equipmentBorrowTimeComboBox.setConverter(converter);
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.setItems(
                    FXCollections.observableArrayList(equipmentTimeSlots)
            );
            returnTimeComboBox.setConverter(converter);
        }
    }

    // =========================================================
    // RESERVATION DATE AND TIME LISTENERS
    // =========================================================

    private void setupDateTimeListeners() {

        if (reservationDatePicker != null) {

            reservationDatePicker.setConverter(
                    new StringConverter<>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(DATE_FORMATTER);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    DATE_FORMATTER
                            );
                        }
                    }
            );

            reservationDatePicker.setDayCellFactory(
                    picker -> new DateCell() {

                        @Override
                        public void updateItem(
                                LocalDate date,
                                boolean empty
                        ) {
                            super.updateItem(date, empty);

                            setDisable(
                                    empty
                                            || date == null
                                            || date.isBefore(LocalDate.now())
                            );
                        }
                    }
            );

            reservationDatePicker.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        reservationDate = newValue;

                        updateEquipmentBorrowDateRules();
                        updateReturnDateRules();

                        clearInvalidBorrowSchedule();
                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        startTime = newValue;

                        clearInvalidBorrowSchedule();
                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        endTime = newValue;

                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }

    // =========================================================
    // EQUIPMENT BORROW DATE AND TIME LISTENERS
    // =========================================================

    private void setupEquipmentBorrowScheduleListeners() {

        if (equipmentBorrowDatePicker != null) {

            equipmentBorrowDatePicker.setConverter(
                    new StringConverter<>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(DATE_FORMATTER);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    DATE_FORMATTER
                            );
                        }
                    }
            );

            updateEquipmentBorrowDateRules();

            equipmentBorrowDatePicker.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        equipmentBorrowDate = newValue;

                        clearInvalidBorrowSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        equipmentBorrowTime = newValue;

                        clearInvalidBorrowSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }



    private void updateEquipmentBorrowDateRules() {

        if (equipmentBorrowDatePicker == null) {
            return;
        }

        LocalDate minimumDate = LocalDate.now();
        LocalDate maximumDate = reservationDate;

        equipmentBorrowDatePicker.setDayCellFactory(
                picker -> new DateCell() {

                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty
                    ) {
                        super.updateItem(date, empty);

                        boolean invalid =
                                empty
                                        || date == null
                                        || date.isBefore(minimumDate)
                                        || (maximumDate != null
                                        && date.isAfter(maximumDate));

                        setDisable(invalid);
                    }
                }
        );
    }



    private void clearInvalidBorrowSchedule() {

        if (equipmentBorrowDate == null
                || reservationDate == null
                || startTime == null) {
            return;
        }

        boolean borrowDateAfterEvent =
                equipmentBorrowDate.isAfter(reservationDate);

        boolean sameDateBorrowAfterEvent =
                equipmentBorrowDate.equals(reservationDate)
                        && equipmentBorrowTime != null
                        && equipmentBorrowTime.isAfter(startTime);

        if (borrowDateAfterEvent || sameDateBorrowAfterEvent) {

            equipmentBorrowDate = null;
            equipmentBorrowTime = null;

            if (equipmentBorrowDatePicker != null) {
                equipmentBorrowDatePicker.setValue(null);
            }

            if (equipmentBorrowTimeComboBox != null) {
                equipmentBorrowTimeComboBox.setValue(null);
            }
        }
    }

    // =========================================================
    // EQUIPMENT RETURN DATE AND TIME LISTENERS
    // =========================================================

    private void setupReturnScheduleListeners() {

        if (returnDatePicker != null) {

            returnDatePicker.setConverter(
                    new StringConverter<>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(DATE_FORMATTER);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    DATE_FORMATTER
                            );
                        }
                    }
            );

            updateReturnDateRules();

            returnDatePicker.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        returnDate = newValue;

                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        returnTime = newValue;

                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }

    private void updateReturnDateRules() {

        if (returnDatePicker == null) {
            return;
        }

        LocalDate minimumDate = reservationDate != null
                ? reservationDate
                : LocalDate.now();

        returnDatePicker.setDayCellFactory(
                picker -> new DateCell() {

                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty
                    ) {
                        super.updateItem(date, empty);

                        setDisable(
                                empty
                                        || date == null
                                        || date.isBefore(minimumDate)
                        );
                    }
                }
        );
    }

    private void clearInvalidReturnSchedule() {

        if (returnDate == null
                || reservationDate == null
                || endTime == null) {
            return;
        }

        boolean dateBeforeEvent =
                returnDate.isBefore(reservationDate);

        boolean sameDateButBeforeEventEnd =
                returnDate.equals(reservationDate)
                        && returnTime != null
                        && returnTime.isBefore(endTime);

        boolean beforeEquipmentBorrow =
                equipmentBorrowDate != null
                        && equipmentBorrowTime != null
                        && returnTime != null
                        && LocalDateTime.of(returnDate, returnTime)
                        .isBefore(
                                LocalDateTime.of(
                                        equipmentBorrowDate,
                                        equipmentBorrowTime
                                )
                        );

        if (dateBeforeEvent
                || sameDateButBeforeEventEnd
                || beforeEquipmentBorrow) {

            returnDate = null;
            returnTime = null;

            if (returnDatePicker != null) {
                returnDatePicker.setValue(null);
            }

            if (returnTimeComboBox != null) {
                returnTimeComboBox.setValue(null);
            }
        }
    }

    // =========================================================
    // PURPOSE INPUT
    // =========================================================

    private void setupPurposeInput() {

        if (purposeTextField == null) {
            return;
        }

        TextFormatter<String> formatter =
                new TextFormatter<>(change ->
                        change.getControlNewText().length() <= 120
                                ? change
                                : null
                );

        purposeTextField.setTextFormatter(formatter);

        purposeTextField.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    updatePurposeCounter();
                    updateSummary();
                    resetAvailabilityCheck();
                }
        );

        updatePurposeCounter();
    }

    private void updatePurposeCounter() {

        if (purposeCountLabel == null) {
            return;
        }

        String purpose = purposeTextField == null
                || purposeTextField.getText() == null
                ? ""
                : purposeTextField.getText();

        purposeCountLabel.setText(
                purpose.length() + " / 120"
        );
    }

    // =========================================================
    // RESERVATION SUMMARY
    // =========================================================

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

                Label emptyLabel =
                        new Label("No equipment selected");

                emptyLabel.getStyleClass().add(
                        "summary-field-value"
                );

                summaryEquipmentContainer.getChildren().add(
                        emptyLabel
                );

            } else {

                for (ReservationItem item : cartItems) {

                    Label equipmentLabel = new Label(
                            item.getEquipmentName()
                                    + " × "
                                    + item.getQuantity()
                    );

                    equipmentLabel.getStyleClass().add(
                            "summary-field-value"
                    );

                    equipmentLabel.setWrapText(true);

                    summaryEquipmentContainer.getChildren().add(
                            equipmentLabel
                    );
                }
            }
        }

        if (summaryDateLabel != null) {
            summaryDateLabel.setText(
                    reservationDate != null
                            ? reservationDate.format(DATE_FORMATTER)
                            : "Not selected"
            );
        }

        if (summaryTimeLabel != null) {
            summaryTimeLabel.setText(
                    startTime != null && endTime != null
                            ? startTime.format(TIME_FORMATTER)
                            + " - "
                            + endTime.format(TIME_FORMATTER)
                            : "Not selected"
            );
        }

        // Summary displays Return Date only.
        if (summaryReturnDateLabel != null) {

            if (cartItems.isEmpty()) {
                summaryReturnDateLabel.setText("Not applicable");
            } else if (returnDate != null) {
                summaryReturnDateLabel.setText(
                        returnDate.format(DATE_FORMATTER)
                );
            } else {
                summaryReturnDateLabel.setText("Not selected");
            }
        }

        if (summaryPurposeLabel != null) {

            String purpose = purposeTextField != null
                    && purposeTextField.getText() != null
                    ? purposeTextField.getText().trim()
                    : "";

            summaryPurposeLabel.setText(
                    purpose.isEmpty()
                            ? "Not provided"
                            : purpose
            );

            summaryPurposeLabel.setWrapText(true);
        }
    }

    // =========================================================
    // AVAILABILITY CHECK
    // =========================================================

    @FXML
    private void handleCheckAvailability() {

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

        Integer classroomId = selectedClassroom != null
                ? selectedClassroom.getClassroomId()
                : null;

        // Classroom-only reservations do not have equipment dates.
        LocalDate borrowDateForCheck =
                cartItems.isEmpty() ? null : equipmentBorrowDate;

        LocalTime borrowTimeForCheck =
                cartItems.isEmpty() ? null : equipmentBorrowTime;

        LocalDate returnDateForCheck =
                cartItems.isEmpty() ? null : returnDate;

        LocalTime returnTimeForCheck =
                cartItems.isEmpty() ? null : returnTime;

        try {

            boolean available =
                    reservationService.areResourcesAvailable(
                            classroomId,
                            reservationDate,
                            startTime,
                            endTime,
                            borrowDateForCheck,
                            borrowTimeForCheck,
                            returnDateForCheck,
                            returnTimeForCheck,
                            new ArrayList<>(cartItems)
                    );

            if (available) {

                String successMessage;

                if (selectedClassroom != null && !cartItems.isEmpty()) {
                    successMessage =
                            "Your classroom and equipment schedules are available.";
                } else if (selectedClassroom != null) {
                    successMessage =
                            "Your classroom schedule is available.";
                } else {
                    successMessage =
                            "Your equipment borrowing schedule is available.";
                }

                setAvailability(
                        true,
                        "✓ All resources are available",
                        successMessage
                );

                if (submitReservationButton != null) {
                    submitReservationButton.setDisable(false);
                }

                return;
            }

            if (submitReservationButton != null) {
                submitReservationButton.setDisable(true);
            }

            String conflictMessage =
                    "The classroom or equipment is unavailable "
                            + "for the selected schedule. "
                            + "Please choose another schedule or resource.";

            if (classroomId != null) {

                List<AvailableTimeSlot> availableSlots =
                        reservationService.getAvailableTimeSlots(
                                classroomId,
                                reservationDate,
                                LocalTime.MIDNIGHT,
                                LocalTime.of(23, 59)
                        );

                StringBuilder message = new StringBuilder();

                message.append("Available classroom times:\n");

                if (availableSlots.isEmpty()) {
                    message.append(
                            "No available time slots for this date.\n"
                    );
                } else {
                    for (AvailableTimeSlot slot : availableSlots) {

                        message.append("• ")
                                .append(
                                        slot.getStartTime()
                                                .format(TIME_FORMATTER)
                                )
                                .append(" - ")
                                .append(
                                        slot.getEndTime()
                                                .format(TIME_FORMATTER)
                                )
                                .append("\n");
                    }
                }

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

                        message.append("• ")
                                .append(
                                        booked.getStartTime()
                                                .format(TIME_FORMATTER)
                                )
                                .append(" - ")
                                .append(
                                        booked.getEndTime()
                                                .format(TIME_FORMATTER)
                                )
                                .append("\n");
                    }
                }

                conflictMessage = message.toString();
            }

            setAvailability(
                    false,
                    "✗ Resources unavailable",
                    conflictMessage
            );

        } catch (Exception e) {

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

    // =========================================================
    // SUBMIT RESERVATION
    // =========================================================

    @FXML
    private void handleSubmitReservation() {

        String problem = validateForm();

        if (problem != null) {
            setStatus(problem, true);
            return;
        }

        if (submitReservationButton == null
                || submitReservationButton.isDisable()) {

            setStatus(
                    "Please check availability before submitting.",
                    true
            );
            return;
        }

        if (dashboardController == null) {
            setStatus(
                    "Dashboard connection is unavailable. Please try again.",
                    true
            );
            return;
        }

        try {

            User user = SessionManager.getCurrentUser();

            if (user == null) {
                setStatus(
                        "No active session. Log in again.",
                        true
                );
                return;
            }

            String code = "RES-"
                    + UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase(Locale.ROOT);

            Integer classroomId = selectedClassroom != null
                    ? selectedClassroom.getClassroomId()
                    : null;

            String classroomName = selectedClassroom != null
                    ? selectedClassroom.getClassroomName()
                    : null;

            Reservation reservation = new Reservation(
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

            reservation.setPurpose(
                    purposeTextField.getText().trim()
            );

            if (cartItems.isEmpty()) {

                reservation.setEquipmentBorrowDate(null);
                reservation.setEquipmentBorrowTime(null);

                reservation.setReturnDate(null);
                reservation.setReturnTime(null);

            } else {

                reservation.setEquipmentBorrowDate(
                        equipmentBorrowDate
                );

                reservation.setEquipmentBorrowTime(
                        equipmentBorrowTime
                );

                reservation.setReturnDate(returnDate);
                reservation.setReturnTime(returnTime);
            }

            boolean saved =
                    reservationService.createReservationWithItems(
                            reservation,
                            new ArrayList<>(cartItems)
                    );

            if (saved) {

                new ReservationSuccessDialog(
                        dashboardController,
                        code,
                        dashboardController::showMyReservations,
                        this::resetForm
                );

            } else {

                setStatus(
                        "The reservation could not be saved. "
                                + "Availability may have changed. "
                                + "Please check availability again.",
                        true
                );

                resetAvailabilityCheck();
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

    // =========================================================
    // FORM VALIDATION
    // =========================================================

    private String validateForm() {

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // =====================================================
        // 1. RESOURCE SELECTION
        // =====================================================

        if (selectedClassroom == null && cartItems.isEmpty()) {
            return "Please select a classroom or add at least one equipment.";
        }

        // =====================================================
        // 2. RESERVATION DATE
        // =====================================================

        if (reservationDate == null) {
            return "Please select a reservation date.";
        }

        if (reservationDate.isBefore(today)) {
            return "Reservation date cannot be in the past.";
        }

        // =====================================================
        // 3. RESERVATION TIME
        // =====================================================

        if (startTime == null || endTime == null) {
            return "Please select start and end time.";
        }

        if (!startTime.isBefore(endTime)) {
            return "End time must be after start time.";
        }

        LocalDateTime eventStart =
                LocalDateTime.of(reservationDate, startTime);

        LocalDateTime eventEnd =
                LocalDateTime.of(reservationDate, endTime);

        if (!eventStart.isAfter(now)) {
            return "Reservation start time has already passed. "
                    + "Please select a future time.";
        }

        // =====================================================
        // 4. PURPOSE
        // =====================================================

        String purpose = purposeTextField != null
                && purposeTextField.getText() != null
                ? purposeTextField.getText().trim()
                : "";

        if (purpose.isEmpty()) {
            return "Please provide the purpose of your reservation.";
        }

        if (purpose.length() > 120) {
            return "Purpose must not exceed 120 characters.";
        }

        // =====================================================
        // 5. CLASSROOM-ONLY RESERVATION
        // =====================================================
        // Classroom reservation uses ONLY:
        // Reservation Date + Start Time + End Time.
        //
        // Borrow Date/Time and Return Date/Time are NOT applicable.
        // Do not validate these fields for classroom-only requests.

        if (cartItems.isEmpty()) {
            return null;
        }

        // =====================================================
        // 6. EQUIPMENT BORROW SCHEDULE
        // =====================================================

        if (equipmentBorrowDate == null) {
            return "Please select an equipment borrow date.";
        }

        if (equipmentBorrowTime == null) {
            return "Please select an equipment borrow time.";
        }

        // =====================================================
        // 7. EQUIPMENT RETURN SCHEDULE
        // =====================================================

        if (returnDate == null) {
            return "Please select an equipment return date.";
        }

        if (returnTime == null) {
            return "Please select an equipment return time.";
        }

        // =====================================================
        // 8. BORROW DATE RULES
        // =====================================================

        if (equipmentBorrowDate.isBefore(today)) {
            return "Equipment borrow date cannot be in the past.";
        }

        if (equipmentBorrowDate.isAfter(reservationDate)) {
            return "Equipment borrow date cannot be later "
                    + "than the reservation date.";
        }

        LocalDateTime equipmentBorrow =
                LocalDateTime.of(
                        equipmentBorrowDate,
                        equipmentBorrowTime
                );

        LocalDateTime equipmentReturn =
                LocalDateTime.of(
                        returnDate,
                        returnTime
                );

        if (!equipmentBorrow.isAfter(now)) {
            return "Equipment borrow time has already passed. "
                    + "Please select a future time.";
        }

        if (equipmentBorrow.isAfter(eventStart)) {
            return "Equipment must be borrowed on or before "
                    + "the reservation start time.";
        }

        // =====================================================
        // 9. RETURN DATE RULES
        // =====================================================

        if (returnDate.isBefore(reservationDate)) {
            return "Equipment return date cannot be before "
                    + "the reservation date.";
        }

        if (equipmentReturn.isBefore(eventEnd)) {
            return "Equipment must be returned on or after "
                    + "the reservation end time.";
        }

        if (!equipmentBorrow.isBefore(equipmentReturn)) {
            return "Equipment return must be later than "
                    + "the borrow schedule.";
        }

        // =====================================================
        // 10. EQUIPMENT CART VALIDATION
        // =====================================================

        for (ReservationItem item : cartItems) {

            if (item == null) {
                return "Invalid equipment selection. "
                        + "Please review your equipment list.";
            }

            if (item.getEquipmentId() <= 0) {
                return "Invalid equipment selection. "
                        + "Please select valid equipment.";
            }

            if (item.getQuantity() <= 0) {
                return "Equipment quantity must be greater than zero.";
            }
        }

        return null;
    }

    // =========================================================
    // RESET FORM
    // =========================================================

    private void resetForm() {

        selectedClassroom = null;

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText(
                    "No classroom selected"
            );
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    "Equipment-only reservation"
            );
        }

        updateClassroomImagePreview(null);

        cartItems.clear();

        reservationDate = null;
        startTime = null;
        endTime = null;

        equipmentBorrowDate = null;
        equipmentBorrowTime = null;

        returnDate = null;
        returnTime = null;

        if (reservationDatePicker != null) {
            reservationDatePicker.setValue(null);
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.setValue(null);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setValue(null);
        }

        if (equipmentBorrowDatePicker != null) {
            equipmentBorrowDatePicker.setValue(null);
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.setValue(null);
        }

        if (returnDatePicker != null) {
            returnDatePicker.setValue(null);
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.setValue(null);
        }

        if (purposeTextField != null) {
            purposeTextField.clear();
        }

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }

        rebuildEquipmentRows();

        updateEquipmentBorrowDateRules();
        updateReturnDateRules();

        updateSummary();
        updatePurposeCounter();

        setAvailability(
                false,
                "Not checked",
                "Select your resources and schedule, then check availability."
        );
    }

    // =========================================================
    // AVAILABILITY RESET
    // =========================================================

    private void resetAvailabilityCheck() {

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }

        setAvailability(
                false,
                "Check availability again",
                "Reservation details have changed. "
                        + "Please check availability again."
        );
    }

    // =========================================================
    // STATUS AND AVAILABILITY DISPLAY
    // =========================================================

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
                (isError ? "[ERROR] " : "[OK] ") + message
        );
    }

    private void setAvailability(
            boolean available,
            String title,
            String message
    ) {
        if (availabilityTitleLabel != null) {
            availabilityTitleLabel.setText(title);
        }

        if (availabilityMessageLabel != null) {
            availabilityMessageLabel.setText(message);
        }

        if (availabilityBox != null) {
            availabilityBox.setStyle(
                    available
                            ? "-fx-background-color: #DCFCE7;"
                            + "-fx-background-radius: 10;"
                            + "-fx-border-color: #86EFAC;"
                            + "-fx-border-radius: 10;"
                            + "-fx-border-width: 1.5;"
                            : "-fx-background-color: #FEF2F2;"
                            + "-fx-background-radius: 10;"
                            + "-fx-border-color: #FECACA;"
                            + "-fx-border-radius: 10;"
                            + "-fx-border-width: 1.5;"
            );
        }
    }
}
