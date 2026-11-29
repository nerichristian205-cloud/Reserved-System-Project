
package com.dssc.service.impl;

import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.service.ReservationService;
import com.dssc.model.AvailableTimeSlot;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;


public class ReservationServiceImpl implements ReservationService {

    private final ReservationDAO reservationDAO;
    private final ReservationItemDAO reservationItemDAO;

    public ReservationServiceImpl(
            ReservationDAO reservationDAO,
            ReservationItemDAO reservationItemDAO
    ) {
        this.reservationDAO = reservationDAO;
        this.reservationItemDAO = reservationItemDAO;
    }

    @Override
    public List<Reservation> getAllReservations() {
        try {
            return reservationDAO.getAllReservations();
        } catch (SQLException e) {
            System.err.println("Error retrieving reservations: " + e.getMessage());
            return List.of();
        }
    }

    @Override
    public List<Reservation> getReservationsByUserId(int userId) {
        try {
            return reservationDAO.getReservationsByUserId(userId);
        } catch (SQLException e) {
            System.err.println("Error retrieving user reservations: " + e.getMessage());
            return List.of();
        }
    }

    @Override
    public Reservation findById(int reservationId) {
        try {
            return reservationDAO.findById(reservationId);
        } catch (SQLException e) {
            System.err.println("Error finding reservation: " + e.getMessage());
            return null;
        }
    }

    @Override
    public Reservation findByCode(String reservationCode) {
        try {
            return reservationDAO.findByCode(reservationCode);
        } catch (SQLException e) {
            System.err.println("Error finding reservation code: " + e.getMessage());
            return null;
        }
    }

    @Override
    public boolean createReservationWithItems(
            Reservation reservation,
            List<ReservationItem> items
    ) {
        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();

            try {
                connection.setAutoCommit(false);

                // Final availability check before saving reservation
                boolean available = reservationDAO.areResourcesAvailable(
                        connection,
                        reservation.getClassroomId(),
                        reservation.getReservationDate(),
                        reservation.getStartTime(),
                        reservation.getEndTime(),
                        items
                );

                if (!available) {
                    connection.rollback();
                    return false;
                }

                int reservationId =
                        reservationDAO.addReservation(connection, reservation);

                boolean itemsSaved =
                        reservationItemDAO.addReservationItems(
                                connection,
                                reservationId,
                                items
                        );

                if (!itemsSaved) {
                    throw new SQLException("Failed to save reservation items.");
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
                            "Error restoring connection settings: " + e.getMessage()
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

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) {

        try {

            // Forward the availability check to the DAO
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    items
            );

        } catch (SQLException e) {

            // Log database error for debugging
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );

            // Treat database errors as unavailable
            // to prevent submitting unchecked reservations
            return false;
        }
    }


    @Override
    public List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException {

        // I-forward ang request sa DAO
        // Kapag may database error, ipapasa ito sa caller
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

        // Lalagyan ng available time slots
        List<AvailableTimeSlot> availableSlots = new ArrayList<>();

        // I-validate ang operating hours
        if (openingTime == null
                || closingTime == null
                || !openingTime.isBefore(closingTime)) {
            return availableSlots;
        }

        // Kunin ang occupied reservations sa selected classroom at date
        List<Reservation> reservations =
                getReservationsByClassroomAndDate(
                        classroomId,
                        reservationDate
                );

        // Simula ng available time range
        LocalTime currentTime = openingTime;

        // I-process ang reservations ayon sa start time
        for (Reservation reservation : reservations) {

            LocalTime reservationStart = reservation.getStartTime();
            LocalTime reservationEnd = reservation.getEndTime();

            // I-ignore ang invalid reservation time
            if (reservationStart == null
                    || reservationEnd == null
                    || !reservationStart.isBefore(reservationEnd)) {
                continue;
            }

            // I-ignore ang reservation na outside operating hours
            if (!reservationStart.isBefore(closingTime)
                    || !reservationEnd.isAfter(openingTime)) {
                continue;
            }

            // I-adjust ang occupied range sa operating hours
            LocalTime occupiedStart = reservationStart.isBefore(openingTime)
                    ? openingTime
                    : reservationStart;

            LocalTime occupiedEnd = reservationEnd.isAfter(closingTime)
                    ? closingTime
                    : reservationEnd;

            // Kapag may gap bago ang reservation, idagdag bilang available
            if (occupiedStart.isAfter(currentTime)) {
                availableSlots.add(
                        new AvailableTimeSlot(
                                currentTime,
                                occupiedStart
                        )
                );
            }

            // I-update ang cursor sa dulo ng occupied schedule
            if (occupiedEnd.isAfter(currentTime)) {
                currentTime = occupiedEnd;
            }

            // Stop kapag umabot na sa closing time
            if (!currentTime.isBefore(closingTime)) {
                break;
            }
        }

        // Idagdag ang remaining time hanggang closing time
        if (currentTime.isBefore(closingTime)) {
            availableSlots.add(
                    new AvailableTimeSlot(
                            currentTime,
                            closingTime
                    )
            );
        }

        // Ibalik ang computed available schedules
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
