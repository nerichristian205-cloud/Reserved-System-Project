
package com.dssc.service.impl;

import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.service.ReservationService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;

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
