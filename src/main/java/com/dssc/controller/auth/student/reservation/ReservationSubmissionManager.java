
package com.dssc.controller.auth.student.reservation;

import com.dssc.controller.auth.student.StudentDashboardController;
import com.dssc.model.Classroom;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.User;
import com.dssc.service.ReservationService;
import com.dssc.util.SessionManager;
import com.dssc.view.dialog.ReservationSuccessDialog;

import javafx.scene.control.Button;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

public class ReservationSubmissionManager {

    private final ReservationService reservationService;
    private final Button submitReservationButton;
    private final Consumer<String> errorStatus;

    public ReservationSubmissionManager(
            ReservationService reservationService,
            Button submitReservationButton,
            Consumer<String> errorStatus
    ) {
        this.reservationService = reservationService;
        this.submitReservationButton = submitReservationButton;
        this.errorStatus = errorStatus;
    }

    public void submitReservation(
            String validationProblem,
            StudentDashboardController dashboardController,
            Classroom selectedClassroom,
            List<ReservationItem> cartItems,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            String purpose,
            Runnable resetForm,
            Runnable resetAvailabilityCheck
    ) {

        // 1. Form validation
        if (validationProblem != null) {
            errorStatus.accept(validationProblem);
            return;
        }

        // 2. Availability must be checked first
        if (submitReservationButton == null
                || submitReservationButton.isDisable()) {

            errorStatus.accept(
                    "Please check availability before submitting."
            );
            return;
        }

        // 3. Dashboard connection validation
        if (dashboardController == null) {
            errorStatus.accept(
                    "Dashboard connection is unavailable. Please try again."
            );
            return;
        }

        try {

            // 4. Get logged-in user
            User user = SessionManager.getCurrentUser();

            if (user == null) {
                errorStatus.accept(
                        "No active session. Log in again."
                );
                return;
            }

            // 5. Generate reservation code
            String code = "RES-"
                    + UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase(Locale.ROOT);

            // 6. Classroom information (nullable for equipment-only)
            Integer classroomId = selectedClassroom != null
                    ? selectedClassroom.getClassroomId()
                    : null;

            String classroomName = selectedClassroom != null
                    ? selectedClassroom.getClassroomName()
                    : null;

            // 7. Create reservation object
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
            reservation.setPurpose(purpose.trim());

            // 8. Set equipment borrowing schedule
            if (cartItems == null || cartItems.isEmpty()) {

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

            // 9. Save reservation and equipment items
            boolean saved =
                    reservationService.createReservationWithItems(
                            reservation,
                            cartItems == null
                                    ? new ArrayList<>()
                                    : new ArrayList<>(cartItems)
                    );

            // 10. Handle result
            if (saved) {

                new ReservationSuccessDialog(
                        dashboardController,
                        code,
                        dashboardController::showMyReservations,
                        resetForm
                );

            } else {

                errorStatus.accept(
                        "The reservation could not be saved. "
                                + "Availability may have changed. "
                                + "Please check availability again."
                );

                resetAvailabilityCheck.run();
            }

        } catch (Exception e) {

            errorStatus.accept(
                    "Error submitting reservation. Please try again."
            );

            System.err.println(
                    "Reservation submission error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }
}
