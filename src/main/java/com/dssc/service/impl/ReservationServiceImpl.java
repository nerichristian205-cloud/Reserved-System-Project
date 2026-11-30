
package com.dssc.service.impl;

import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.AvailableTimeSlot;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.service.ReservationService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ReservationServiceImpl implements ReservationService {

    private final ReservationDAO reservationDAO;
    private final ReservationItemDAO reservationItemDAO;

    public ReservationServiceImpl(
            ReservationDAO reservationDAO,
            ReservationItemDAO reservationItemDAO
    ) {
        this.reservationDAO = Objects.requireNonNull(
                reservationDAO,
                "reservationDAO must not be null"
        );

        this.reservationItemDAO = Objects.requireNonNull(
                reservationItemDAO,
                "reservationItemDAO must not be null"
        );
    }

    @Override
    public List<Reservation> getAllReservations() {
        try {
            return reservationDAO.getAllReservations();
        } catch (SQLException e) {
            System.err.println(
                    "Error retrieving reservations: " + e.getMessage()
            );
            return List.of();
        }
    }

    @Override
    public List<Reservation> getReservationsByUserId(int userId) {
        try {
            return reservationDAO.getReservationsByUserId(userId);
        } catch (SQLException e) {
            System.err.println(
                    "Error retrieving user reservations: " + e.getMessage()
            );
            return List.of();
        }
    }

    @Override
    public Reservation findById(int reservationId) {
        try {
            return reservationDAO.findById(reservationId);
        } catch (SQLException e) {
            System.err.println(
                    "Error finding reservation: " + e.getMessage()
            );
            return null;
        }
    }

    @Override
    public Reservation findByCode(String reservationCode) {
        try {
            return reservationDAO.findByCode(reservationCode);
        } catch (SQLException e) {
            System.err.println(
                    "Error finding reservation code: " + e.getMessage()
            );
            return null;
        }
    }

    // --------------------------------------------------
    // CREATE RESERVATION WITH EQUIPMENT ITEMS
    // --------------------------------------------------

    @Override
    public boolean createReservationWithItems(
            Reservation reservation,
            List<ReservationItem> items
    ) {

        List<ReservationItem> safeItems =
                items == null
                        ? List.of()
                        : new ArrayList<>(items);

        if (!isValidReservation(reservation, safeItems)) {
            return false;
        }

        reservation.setPurpose(reservation.getPurpose().trim());

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();

            try {
                connection.setAutoCommit(false);

                /*
                 * Final availability check is performed again
                 * inside the transaction before inserting the record.
                 */
                boolean available =
                        reservationDAO.areResourcesAvailable(
                                connection,
                                reservation.getClassroomId(),
                                reservation.getReservationDate(),
                                reservation.getStartTime(),
                                reservation.getEndTime(),
                                reservation.getEquipmentBorrowDate(),
                                reservation.getEquipmentBorrowTime(),
                                reservation.getReturnDate(),
                                reservation.getReturnTime(),
                                safeItems
                        );

                if (!available) {
                    connection.rollback();
                    return false;
                }

                int reservationId =
                        reservationDAO.addReservation(
                                connection,
                                reservation
                        );

                boolean itemsSaved =
                        reservationItemDAO.addReservationItems(
                                connection,
                                reservationId,
                                safeItems
                        );

                if (!itemsSaved) {
                    throw new SQLException(
                            "Failed to save reservation items."
                    );
                }

                connection.commit();
                return true;

            } catch (SQLException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                System.err.println(
                        "Error creating reservation: " + e.getMessage()
                );

                return false;

            } finally {
                try {
                    connection.setAutoCommit(originalAutoCommit);
                } catch (SQLException e) {
                    System.err.println(
                            "Error restoring connection settings: "
                                    + e.getMessage()
                    );
                }
            }

        } catch (SQLException e) {
            System.err.println(
                    "Database connection error: " + e.getMessage()
            );
            return false;
        }
    }

    // --------------------------------------------------
    // RESERVATION VALIDATION
    // --------------------------------------------------


    private boolean isValidReservation(
            Reservation reservation,
            List<ReservationItem> items
    ) {

        if (reservation == null) {
            return false;
        }

        if (reservation.getReservationCode() == null
                || reservation.getReservationCode().isBlank()) {
            return false;
        }

        if (reservation.getUserId() <= 0) {
            return false;
        }

        if (reservation.getPurpose() == null
                || reservation.getPurpose().isBlank()
                || reservation.getPurpose().trim().length() > 120) {
            return false;
        }

        if (reservation.getReservationDate() == null
                || reservation.getStartTime() == null
                || reservation.getEndTime() == null) {
            return false;
        }

        if (!reservation.getStartTime().isBefore(
                reservation.getEndTime()
        )) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime eventStart = LocalDateTime.of(
                reservation.getReservationDate(),
                reservation.getStartTime()
        );

        LocalDateTime eventEnd = LocalDateTime.of(
                reservation.getReservationDate(),
                reservation.getEndTime()
        );

        if (!eventStart.isAfter(now)) {
            return false;
        }

        List<ReservationItem> safeItems =
                items == null ? List.of() : items;

        if (reservation.getClassroomId() == null
                && safeItems.isEmpty()) {
            return false;
        }

        if (reservation.getClassroomId() != null
                && reservation.getClassroomId() <= 0) {
            return false;
        }

        for (ReservationItem item : safeItems) {

            if (item == null
                    || item.getEquipmentId() <= 0
                    || item.getQuantity() <= 0) {
                return false;
            }
        }

        // Classroom-only reservation.
        if (safeItems.isEmpty()) {

            return reservation.getEquipmentBorrowDate() == null
                    && reservation.getEquipmentBorrowTime() == null
                    && reservation.getReturnDate() == null
                    && reservation.getReturnTime() == null;
        }

        // Equipment reservation requires complete schedules.
        if (reservation.getEquipmentBorrowDate() == null
                || reservation.getEquipmentBorrowTime() == null
                || reservation.getReturnDate() == null
                || reservation.getReturnTime() == null) {
            return false;
        }

        LocalDateTime equipmentBorrow = LocalDateTime.of(
                reservation.getEquipmentBorrowDate(),
                reservation.getEquipmentBorrowTime()
        );

        LocalDateTime equipmentReturn = LocalDateTime.of(
                reservation.getReturnDate(),
                reservation.getReturnTime()
        );

        // Borrowing cannot begin in the past.
        if (!equipmentBorrow.isAfter(now)) {
            return false;
        }

        // Equipment must be borrowed on or before the event starts.
        if (equipmentBorrow.isAfter(eventStart)) {
            return false;
        }

        // Equipment must be returned on or after the event ends.
        if (equipmentReturn.isBefore(eventEnd)) {
            return false;
        }

        // Return must always be later than borrowing.
        if (!equipmentBorrow.isBefore(equipmentReturn)) {
            return false;
        }

        return true;
    }


    // --------------------------------------------------
    // LEGACY AVAILABILITY METHOD
    // --------------------------------------------------

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) {
        try {
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    items
            );
        } catch (SQLException e) {
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );
            return false;
        }
    }

    // --------------------------------------------------
    // LEGACY AVAILABILITY METHOD WITH RETURN SCHEDULE
    // --------------------------------------------------

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) {
        try {
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    returnDate,
                    returnTime,
                    items
            );
        } catch (SQLException e) {
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );
            return false;
        }
    }

    // --------------------------------------------------
    // NEW AVAILABILITY METHOD WITH SEPARATE BORROW PERIOD
    // --------------------------------------------------

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) {
        try {
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    equipmentBorrowDate,
                    equipmentBorrowTime,
                    returnDate,
                    returnTime,
                    items
            );
        } catch (SQLException e) {
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );
            return false;
        }
    }

    // --------------------------------------------------
    // CLASSROOM RESERVATION RECORDS
    // --------------------------------------------------

    @Override
    public List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException {

        return reservationDAO.getReservationsByClassroomAndDate(
                classroomId,
                reservationDate
        );
    }

    // --------------------------------------------------
    // AVAILABLE CLASSROOM TIME SLOTS
    // --------------------------------------------------

    @Override
    public List<AvailableTimeSlot> getAvailableTimeSlots(
            int classroomId,
            LocalDate reservationDate,
            LocalTime openingTime,
            LocalTime closingTime
    ) throws SQLException {

        List<AvailableTimeSlot> availableSlots = new ArrayList<>();

        if (reservationDate == null
                || openingTime == null
                || closingTime == null
                || !openingTime.isBefore(closingTime)) {
            return availableSlots;
        }

        List<Reservation> reservations =
                getReservationsByClassroomAndDate(
                        classroomId,
                        reservationDate
                );

        LocalTime currentTime = openingTime;

        for (Reservation reservation : reservations) {

            LocalTime reservationStart =
                    reservation.getStartTime();

            LocalTime reservationEnd =
                    reservation.getEndTime();

            if (reservationStart == null
                    || reservationEnd == null
                    || !reservationStart.isBefore(reservationEnd)) {
                continue;
            }

            if (!reservationStart.isBefore(closingTime)
                    || !reservationEnd.isAfter(openingTime)) {
                continue;
            }

            LocalTime occupiedStart =
                    reservationStart.isBefore(openingTime)
                            ? openingTime
                            : reservationStart;

            LocalTime occupiedEnd =
                    reservationEnd.isAfter(closingTime)
                            ? closingTime
                            : reservationEnd;

            if (occupiedStart.isAfter(currentTime)) {
                availableSlots.add(
                        new AvailableTimeSlot(
                                currentTime,
                                occupiedStart
                        )
                );
            }

            if (occupiedEnd.isAfter(currentTime)) {
                currentTime = occupiedEnd;
            }

            if (!currentTime.isBefore(closingTime)) {
                break;
            }
        }

        if (currentTime.isBefore(closingTime)) {
            availableSlots.add(
                    new AvailableTimeSlot(
                            currentTime,
                            closingTime
                    )
            );
        }

        return availableSlots;
    }

    // --------------------------------------------------
    // UPDATE RESERVATION STATUS
    // --------------------------------------------------

    @Override
    public boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    ) {
        try {
            return reservationDAO.updateReservationStatus(
                    reservationId,
                    status,
                    adminRemarks,
                    reviewedBy
            );
        } catch (SQLException e) {
            System.err.println(
                    "Error updating reservation status: " + e.getMessage()
            );
            return false;
        }
    }
}
