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

    @Override
    public boolean createReservationWithItems(
            Reservation reservation,
            List<ReservationItem> items
    ) {
        if (!isValidReservation(reservation, items)) {
            return false;
        }

        reservation.setPurpose(reservation.getPurpose().trim());

        List<ReservationItem> safeItems =
                items == null ? List.of() : new ArrayList<>(items);

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();

            try {
                connection.setAutoCommit(false);

                // Final resource availability check inside the transaction.
                boolean available =
                        reservationDAO.areResourcesAvailable(
                                connection,
                                reservation.getClassroomId(),
                                reservation.getReservationDate(),
                                reservation.getStartTime(),
                                reservation.getEndTime(),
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

        if (items != null && !items.isEmpty()) {

            if (reservation.getReturnDate() == null
                    || reservation.getReturnTime() == null) {
                return false;
            }

            LocalDateTime reservationEnd = LocalDateTime.of(
                    reservation.getReservationDate(),
                    reservation.getEndTime()
            );

            LocalDateTime equipmentReturn = LocalDateTime.of(
                    reservation.getReturnDate(),
                    reservation.getReturnTime()
            );

            if (equipmentReturn.isBefore(reservationEnd)) {
                return false;
            }
        }

        return true;
    }

    // Existing availability method retained for compatibility.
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

    // New availability method using the complete equipment return period.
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