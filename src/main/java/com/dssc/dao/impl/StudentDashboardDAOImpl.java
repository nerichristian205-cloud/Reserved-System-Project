package com.dssc.dao.impl;

import com.dssc.dao.StudentDashboardDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Reservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class StudentDashboardDAOImpl implements StudentDashboardDAO {

    @Override
    public int getAvailableClassroomsCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM Classroom WHERE status = 'Active'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }
        return 0;
    }

    @Override
    public int getAvailableEquipmentCount() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_quantity), 0) FROM Equipment WHERE status = 'Active'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }
        return 0;
    }

    @Override
    public int getPendingReservationsCount(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Reservation WHERE user_id = ? AND status = 'Pending'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }
        return 0;
    }

    @Override
    public int getApprovedReservationsCount(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Reservation WHERE user_id = ? AND status = 'Approved'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }
        return 0;
    }

    // --- MGA BAGONG SQL QUERIES PARA SA USED STATS ---

    @Override
    public int getUsedClassroomsCount() throws SQLException {
        // Bilangin kung ilang unique classrooms ang nasa 'Approved' reservations
        String sql = "SELECT COUNT(DISTINCT classroom_id) FROM Reservation WHERE status = 'Approved'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }
        return 0;
    }

    @Override
    public int getUsedEquipmentCount() throws SQLException {
        // I-sum ang quantity ng equipment mula sa 'Approved' reservations
        String sql = """
                SELECT COALESCE(SUM(ri.quantity), 0)
                FROM ReservationItem ri
                JOIN Reservation r ON ri.reservation_id = r.reservation_id
                WHERE r.status = 'Approved'
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }
        return 0;
    }

    // ------------------------------------------------

    @Override
    public List<Reservation> getRecentReservations(int userId, int limit) throws SQLException {
        List<Reservation> reservations = new ArrayList<>();
        String sql = """
                SELECT r.*,
                       u.full_name AS user_name,
                       c.classroom_name,
                       reviewer.full_name AS reviewer_name
                FROM Reservation r
                JOIN User u ON r.user_id = u.user_id
                LEFT JOIN Classroom c ON r.classroom_id = c.classroom_id
                LEFT JOIN User reviewer ON r.reviewed_by = reviewer.user_id
                WHERE r.user_id = ?
                ORDER BY r.created_at DESC
                LIMIT ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, Math.max(1, limit));
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    int classroomIdValue = resultSet.getInt("classroom_id");
                    Integer classroomId = resultSet.wasNull() ? null : classroomIdValue;
                    Date reservationDate = resultSet.getDate("reservation_date");
                    Time startTime = resultSet.getTime("start_time");
                    Time endTime = resultSet.getTime("end_time");
                    Timestamp createdAt = resultSet.getTimestamp("created_at");
                    Timestamp updatedAt = resultSet.getTimestamp("updated_at");
                    Timestamp reviewedAt = resultSet.getTimestamp("reviewed_at");
                    int reviewedByValue = resultSet.getInt("reviewed_by");
                    Integer reviewedBy = resultSet.wasNull() ? null : reviewedByValue;

                    Reservation reservation = new Reservation(
                            resultSet.getInt("reservation_id"),
                            resultSet.getString("reservation_code"),
                            resultSet.getInt("user_id"),
                            resultSet.getString("user_name"),
                            classroomId,
                            resultSet.getString("classroom_name"),
                            reservationDate != null ? reservationDate.toLocalDate() : null,
                            startTime != null ? startTime.toLocalTime() : null,
                            endTime != null ? endTime.toLocalTime() : null,
                            resultSet.getString("status"),
                            resultSet.getString("admin_remarks"),
                            createdAt != null ? createdAt.toLocalDateTime() : null,
                            updatedAt != null ? updatedAt.toLocalDateTime() : null,
                            reviewedBy,
                            resultSet.getString("reviewer_name"),
                            reviewedAt != null ? reviewedAt.toLocalDateTime() : null
                    );
                    reservations.add(reservation);
                }
            }
        }
        return reservations;
    }

    @Override
    public List<String> getReservationEquipmentNames(int reservationId) throws SQLException {
        List<String> equipmentNames = new ArrayList<>();
        String sql = """
                SELECT e.equipment_name
                FROM ReservationItem ri
                JOIN Equipment e ON ri.equipment_id = e.equipment_id
                WHERE ri.reservation_id = ?
                ORDER BY e.equipment_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    equipmentNames.add(resultSet.getString("equipment_name"));
                }
            }
        }
        return equipmentNames;
    }
}