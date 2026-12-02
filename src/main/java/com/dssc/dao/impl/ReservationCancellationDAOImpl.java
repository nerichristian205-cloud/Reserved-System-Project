package com.dssc.dao.impl;

import com.dssc.dao.ReservationCancellationDAO;
import com.dssc.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;




public class ReservationCancellationDAOImpl
        implements ReservationCancellationDAO {

    @Override
    public boolean cancelPendingReservation(
            int reservationId,
            int userId
    ) throws SQLException {

        if (reservationId <= 0 || userId <= 0) {
            return false;
        }

        









        String sql = """
                UPDATE Reservation
                SET status = 'Cancelled'
                WHERE reservation_id = ?
                  AND user_id = ?
                  AND LOWER(status) = 'pending'
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);
            statement.setInt(2, userId);

            return statement.executeUpdate() == 1;
        }
    }
}
