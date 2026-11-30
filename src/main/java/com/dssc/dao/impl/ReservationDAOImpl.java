
package com.dssc.dao.impl;

import com.dssc.dao.ReservationDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;


import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

public class ReservationDAOImpl implements ReservationDAO {

    @Override
    public List<Reservation> getAllReservations() throws SQLException {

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
                ORDER BY r.created_at DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                reservations.add(mapResultSet(resultSet));
            }
        }

        return reservations;
    }

    @Override
    public List<Reservation> getReservationsByUserId(int userId)
            throws SQLException {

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
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reservations.add(mapResultSet(resultSet));
                }
            }
        }

        return reservations;
    }

    @Override
    public Reservation findById(int reservationId) throws SQLException {

        String sql = """
                SELECT r.*,
                       u.full_name AS user_name,
                       c.classroom_name,
                       reviewer.full_name AS reviewer_name
                FROM Reservation r
                JOIN User u ON r.user_id = u.user_id
               LEFT JOIN Classroom c ON r.classroom_id = c.classroom_id
                LEFT JOIN User reviewer ON r.reviewed_by = reviewer.user_id
                WHERE r.reservation_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }

    @Override
    public Reservation findByCode(String reservationCode)
            throws SQLException {

        String sql = """
                SELECT r.*,
                       u.full_name AS user_name,
                       c.classroom_name,
                       reviewer.full_name AS reviewer_name
                FROM Reservation r
                JOIN User u ON r.user_id = u.user_id
                LEFT JOIN Classroom c ON r.classroom_id = c.classroom_id
                LEFT JOIN User reviewer ON r.reviewed_by = reviewer.user_id
                WHERE r.reservation_code = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, reservationCode);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }


    @Override
    public List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException {

        // Lalagyan ng reservations na makukuha mula sa database
        List<Reservation> reservations = new ArrayList<>();

        // Kunin lamang ang reservations sa classroom at date na pinili
        // Pending at Approved lamang ang considered na occupied
        String sql = """
            SELECT r.*,
                   u.full_name AS user_name,
                   c.classroom_name,
                   reviewer.full_name AS reviewer_name
            FROM Reservation r
            JOIN User u ON r.user_id = u.user_id
            LEFT JOIN Classroom c ON r.classroom_id = c.classroom_id
            LEFT JOIN User reviewer ON r.reviewed_by = reviewer.user_id
            WHERE r.classroom_id = ?
              AND r.reservation_date = ?
              AND r.status = 'Approved'
            ORDER BY r.start_time ASC
            """;

        // Kumonekta sa database at isagawa ang query
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // I-set ang classroom ID
            statement.setInt(1, classroomId);

            // I-set ang napiling reservation date
            statement.setDate(2, Date.valueOf(reservationDate));

            try (ResultSet resultSet = statement.executeQuery()) {

                // Kunin ang bawat reservation sa result
                while (resultSet.next()) {

                    // Gamitin ang existing mapper para gawing Reservation object
                    reservations.add(mapResultSet(resultSet));
                }
            }
        }

        // Ibalik ang list ng reservations
        return reservations;
    }


    @Override
    public int addReservation(
            Connection connection,
            Reservation reservation
    ) throws SQLException {

        String sql = """
                INSERT INTO Reservation
                (reservation_code, user_id, classroom_id,
                 reservation_date, start_time, end_time, status)
                VALUES (?, ?, ?, ?, ?, ?, 'Pending')
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, reservation.getReservationCode());
            statement.setInt(2, reservation.getUserId());
            if (reservation.getClassroomId() == null) {
                statement.setNull(3, java.sql.Types.INTEGER);
            } else {
                statement.setInt(3, reservation.getClassroomId());
            }
            statement.setDate(4, Date.valueOf(reservation.getReservationDate()));
            statement.setTime(5, Time.valueOf(reservation.getStartTime()));
            statement.setTime(6, Time.valueOf(reservation.getEndTime()));

            int affectedRows = statement.executeUpdate();

            if (affectedRows == 0) {
                throw new SQLException("Creating reservation failed.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }

            throw new SQLException("No reservation ID was generated.");
        }
    }

    @Override
    public boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    ) throws SQLException {

        String sql = """
                UPDATE Reservation
                SET status = ?,
                    admin_remarks = ?,
                    reviewed_by = ?,
                    reviewed_at = CURRENT_TIMESTAMP
                WHERE reservation_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);
            statement.setString(2, adminRemarks);
            statement.setInt(3, reviewedBy);
            statement.setInt(4, reservationId);

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            return areResourcesAvailable(
                    connection,
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    items
            );
        }
    }

    @Override
    public boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException {

        // Validate reservation schedule
        if (reservationDate == null
                || startTime == null
                || endTime == null
                || !startTime.isBefore(endTime)) {
            return false;
        }

        // ==========================================
        // 1. CHECK CLASSROOM AVAILABILITY
        // ==========================================

        if (classroomId != null) {

            // Check if the selected classroom is Active
            String classroomStatusSql = """
        SELECT status
        FROM Classroom
        WHERE classroom_id = ?
        """;

            try (PreparedStatement statement =
                         connection.prepareStatement(classroomStatusSql)) {

                statement.setInt(1, classroomId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    // Classroom does not exist
                    if (!resultSet.next()) {
                        return false;
                    }

                    // Classroom must be Active
                    if (!"Active".equalsIgnoreCase(
                            resultSet.getString("status"))) {
                        return false;
                    }
                }
            }

            // Check overlapping classroom reservations
            String classroomConflictSql = """
        SELECT COUNT(*)
        FROM Reservation
        WHERE classroom_id = ?
          AND reservation_date = ?
          AND status IN ('Pending', 'Approved')
          AND start_time < ?
          AND end_time > ?
        """;

            try (PreparedStatement statement =
                         connection.prepareStatement(classroomConflictSql)) {

                statement.setInt(1, classroomId);
                statement.setDate(
                        2,
                        java.sql.Date.valueOf(reservationDate)
                );
                statement.setTime(
                        3,
                        java.sql.Time.valueOf(endTime)
                );
                statement.setTime(
                        4,
                        java.sql.Time.valueOf(startTime)
                );

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()
                            && resultSet.getInt(1) > 0) {

                        // Classroom has an existing conflict
                        return false;
                    }
                }
            }

        }


        // ==========================================
        // 2. CHECK EQUIPMENT AVAILABILITY
        // ==========================================

        if (items != null) {

            // Combine requested quantities by equipment ID.
            // Defensive protection against duplicate cart entries.
            Map<Integer, Integer> requestedQuantities =
                    new HashMap<>();

            for (ReservationItem item : items) {

                // Validate equipment item
                if (item == null
                        || item.getEquipmentId() <= 0
                        || item.getQuantity() <= 0) {

                    return false;
                }

                requestedQuantities.merge(
                        item.getEquipmentId(),
                        item.getQuantity(),
                        Integer::sum
                );
            }

            // Check each equipment using its combined requested quantity
            for (Map.Entry<Integer, Integer> entry
                    : requestedQuantities.entrySet()) {

                int equipmentId = entry.getKey();
                int requestedQuantity = entry.getValue();

                // Check equipment status and total quantity
                String equipmentSql = """
                    SELECT status, total_quantity
                    FROM Equipment
                    WHERE equipment_id = ?
                    """;

                int totalQuantity;
                String equipmentStatus;

                try (PreparedStatement statement =
                             connection.prepareStatement(equipmentSql)) {

                    statement.setInt(1, equipmentId);

                    try (ResultSet resultSet =
                                 statement.executeQuery()) {

                        if (!resultSet.next()) {
                            return false;
                        }

                        equipmentStatus =
                                resultSet.getString("status");

                        totalQuantity =
                                resultSet.getInt("total_quantity");
                    }
                }

                // Equipment must be Active
                if (!"Active".equalsIgnoreCase(equipmentStatus)) {
                    return false;
                }

                // Calculate reserved quantity for overlapping schedules
                String reservedQuantitySql = """
                    SELECT COALESCE(SUM(ri.quantity), 0)
                    FROM ReservationItem ri
                    JOIN Reservation r
                        ON ri.reservation_id = r.reservation_id
                    WHERE ri.equipment_id = ?
                      AND r.reservation_date = ?
                      AND r.status IN ('Pending', 'Approved')
                      AND r.start_time < ?
                      AND r.end_time > ?
                    """;

                int reservedQuantity;

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     reservedQuantitySql)) {

                    statement.setInt(1, equipmentId);

                    statement.setDate(
                            2,
                            java.sql.Date.valueOf(reservationDate)
                    );

                    statement.setTime(
                            3,
                            java.sql.Time.valueOf(endTime)
                    );

                    statement.setTime(
                            4,
                            java.sql.Time.valueOf(startTime)
                    );

                    try (ResultSet resultSet =
                                 statement.executeQuery()) {

                        if (resultSet.next()) {
                            reservedQuantity =
                                    resultSet.getInt(1);
                        } else {
                            reservedQuantity = 0;
                        }
                    }
                }

                // Compute available quantity
                int availableQuantity =
                        totalQuantity - reservedQuantity;

                // Validate combined requested quantity
                if (requestedQuantity > availableQuantity) {
                    return false;
                }
            }
        }


        // All availability checks passed
        return true;
    }

    private Reservation mapResultSet(ResultSet resultSet)
            throws SQLException {

        Date reservationDate = resultSet.getDate("reservation_date");
        Time startTime = resultSet.getTime("start_time");
        Time endTime = resultSet.getTime("end_time");

        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        Timestamp reviewedAt = resultSet.getTimestamp("reviewed_at");

        int reviewedByValue = resultSet.getInt("reviewed_by");
        Integer reviewedBy = resultSet.wasNull()
                ? null
                : reviewedByValue;

        return new Reservation(
                resultSet.getInt("reservation_id"),
                resultSet.getString("reservation_code"),
                resultSet.getInt("user_id"),
                resultSet.getString("user_name"),
                getNullableInt(resultSet, "classroom_id"),
                resultSet.getString("classroom_name"),
                reservationDate.toLocalDate(),
                startTime.toLocalTime(),
                endTime.toLocalTime(),
                resultSet.getString("status"),
                resultSet.getString("admin_remarks"),
                createdAt != null ? createdAt.toLocalDateTime() : null,
                updatedAt != null ? updatedAt.toLocalDateTime() : null,
                reviewedBy,
                resultSet.getString("reviewer_name"),
                reviewedAt != null ? reviewedAt.toLocalDateTime() : null
        );
    }

    // Get integer value while preserving NULL
    private Integer getNullableInt(ResultSet resultSet, String columnName)
            throws SQLException {

        int value = resultSet.getInt(columnName);

        return resultSet.wasNull() ? null : value;
    }

}
