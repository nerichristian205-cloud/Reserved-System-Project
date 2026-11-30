
package com.dssc.controller.auth.student.reservation;

import com.dssc.model.AvailableTimeSlot;
import com.dssc.model.Classroom;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.service.ReservationService;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReservationAvailabilityManager {

    private final ReservationService reservationService;

    private final VBox availabilityBox;
    private final Label availabilityTitleLabel;
    private final Label availabilityMessageLabel;
    private final Button submitReservationButton;

    private final DateTimeFormatter timeFormatter;

    public ReservationAvailabilityManager(
            ReservationService reservationService,
            VBox availabilityBox,
            Label availabilityTitleLabel,
            Label availabilityMessageLabel,
            Button submitReservationButton,
            DateTimeFormatter timeFormatter
    ) {
        this.reservationService = reservationService;
        this.availabilityBox = availabilityBox;
        this.availabilityTitleLabel = availabilityTitleLabel;
        this.availabilityMessageLabel = availabilityMessageLabel;
        this.submitReservationButton = submitReservationButton;
        this.timeFormatter = timeFormatter;
    }

    public void checkAvailability(
            String validationProblem,
            Classroom selectedClassroom,
            List<ReservationItem> cartItems,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {

        if (validationProblem != null) {

            setAvailability(
                    false,
                    "✗ " + validationProblem,
                    "Please review your reservation details."
            );

            disableSubmitButton();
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
                            cartItems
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

                enableSubmitButton();
                return;
            }

            disableSubmitButton();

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
                                                .format(timeFormatter)
                                )
                                .append(" - ")
                                .append(
                                        slot.getEndTime()
                                                .format(timeFormatter)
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
                                                .format(timeFormatter)
                                )
                                .append(" - ")
                                .append(
                                        booked.getEndTime()
                                                .format(timeFormatter)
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

            disableSubmitButton();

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

    public void resetAvailabilityCheck() {

        disableSubmitButton();

        setAvailability(
                false,
                "Check availability again",
                "Reservation details have changed. "
                        + "Please check availability again."
        );
    }

    public void showUnchecked() {

        disableSubmitButton();

        setAvailability(
                false,
                "Not checked",
                "Select your resources and schedule, then check availability."
        );
    }

    private void disableSubmitButton() {

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }
    }

    private void enableSubmitButton() {

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(false);
        }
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
