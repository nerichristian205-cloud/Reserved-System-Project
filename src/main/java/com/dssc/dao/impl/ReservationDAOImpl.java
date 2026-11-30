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
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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

        List<Reservation> reservations = new ArrayList<>();

        // Pending and Approved reservations both occupy the classroom.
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
                  AND r.status IN ('Pending', 'Approved')
                ORDER BY r.start_time ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, classroomId);
            statement.setDate(2, Date.valueOf(reservationDate));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reservations.add(mapResultSet(resultSet));
                }
            }
        }

        return reservations;
    }

    @Override
    public int addReservation(
            Connection connection,
            Reservation reservation
    ) throws SQLException {

        String sql = """
                INSERT INTO Reservation
                (
                    reservation_code,
                    user_id,
                    classroom_id,
                    reservation_date,
                    start_time,
                    end_time,
                    return_date,
                    return_time,
                    purpose,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Pending')
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS
        )) {

            statement.setString(1, reservation.getReservationCode());
            statement.setInt(2, reservation.getUserId());

            if (reservation.getClassroomId() == null) {
                statement.setNull(3, Types.INTEGER);
            } else {
                statement.setInt(3, reservation.getClassroomId());
            }

            statement.setDate(
                    4,
                    Date.valueOf(reservation.getReservationDate())
            );

            statement.setTime(
                    5,
                    Time.valueOf(reservation.getStartTime())
            );

            statement.setTime(
                    6,
                    Time.valueOf(reservation.getEndTime())
            );

            if (reservation.getReturnDate() == null) {
                statement.setNull(7, Types.DATE);
            } else {
                statement.setDate(
                        7,
                        Date.valueOf(reservation.getReturnDate())
                );
            }

            if (reservation.getReturnTime() == null) {
                statement.setNull(8, Types.TIME);
            } else {
                statement.setTime(
                        8,
                        Time.valueOf(reservation.getReturnTime())
                );
            }

            statement.setString(9, reservation.getPurpose());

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

    // Compatibility overload: old reservations use their original end time.
    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException {

        return areResourcesAvailable(
                classroomId,
                reservationDate,
                startTime,
                endTime,
                reservationDate,
                endTime,
                items
        );
    }

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            return areResourcesAvailable(
                    connection,
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    returnDate,
                    returnTime,
                    items
            );
        }
    }

    // Compatibility overload for existing transaction callers.
    @Override
    public boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException {

        return areResourcesAvailable(
                connection,
                classroomId,
                reservationDate,
                startTime,
                endTime,
                reservationDate,
                endTime,
                items
        );
    }

    @Override
    public boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException {

        // Validate the classroom reservation schedule.
        if (reservationDate == null
                || startTime == null
                || endTime == null
                || !startTime.isBefore(endTime)) {
            return false;
        }

        List<ReservationItem> requestedItems =
                items == null ? List.of() : items;

        LocalDateTime requestedStart =
                LocalDateTime.of(reservationDate, startTime);

        LocalDate effectiveReturnDate =
                returnDate == null ? reservationDate : returnDate;

        LocalTime effectiveReturnTime =
                returnTime == null ? endTime : returnTime;

        LocalDateTime requestedReturn =
                LocalDateTime.of(
                        effectiveReturnDate,
                        effectiveReturnTime
                );

        LocalDateTime reservationEnd =
                LocalDateTime.of(reservationDate, endTime);

        if (!requestedItems.isEmpty()
                && requestedReturn.isBefore(reservationEnd)) {
            return false;
        }

        // ==========================================
        // 1. CHECK CLASSROOM AVAILABILITY
        // ==========================================

        if (classroomId != null) {

            String classroomStatusSql = """
                    SELECT status
                    FROM Classroom
                    WHERE classroom_id = ?
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(classroomStatusSql)) {

                statement.setInt(1, classroomId);

                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return false;
                    }

                    if (!"Active".equalsIgnoreCase(
                            resultSet.getString("status")
                    )) {
                        return false;
                    }
                }
            }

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
                        Date.valueOf(reservationDate)
                );
                statement.setTime(
                        3,
                        Time.valueOf(endTime)
                );
                statement.setTime(
                        4,
                        Time.valueOf(startTime)
                );

                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()
                            && resultSet.getInt(1) > 0) {
                        return false;
                    }
                }
            }
        }

        // ==========================================
        // 2. CHECK EQUIPMENT AVAILABILITY
        // ==========================================

        if (requestedItems.isEmpty()) {
            return true;
        }

        // Combine quantities in case duplicate equipment IDs are supplied.
        Map<Integer, Integer> requestedQuantities = new HashMap<>();

        for (ReservationItem item : requestedItems) {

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

        for (Map.Entry<Integer, Integer> entry
                : requestedQuantities.entrySet()) {

            int equipmentId = entry.getKey();
            int requestedQuantity = entry.getValue();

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

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        return false;
                    }

                    equipmentStatus =
                            resultSet.getString("status");

                    totalQuantity =
                            resultSet.getInt("total_quantity");
                }
            }

            if (!"Active".equalsIgnoreCase(equipmentStatus)) {
                return false;
            }

            /*
             * Equipment is occupied from the existing reservation's
             * start datetime until its return datetime.
             *
             * Older rows without return_date/return_time fall back to
             * reservation_date + end_time.
             *
             * Intervals use:
             * existing start < requested return
             * AND existing return > requested start
             */
            String reservedQuantitySql = """
                    SELECT COALESCE(SUM(ri.quantity), 0)
                    FROM ReservationItem ri
                    JOIN Reservation r
                        ON ri.reservation_id = r.reservation_id
                    WHERE ri.equipment_id = ?
                      AND r.status IN ('Pending', 'Approved')
                      AND TIMESTAMP(r.reservation_date, r.start_time)
                            < TIMESTAMP(?, ?)
                      AND COALESCE(
                            TIMESTAMP(r.return_date, r.return_time),
                            TIMESTAMP(r.reservation_date, r.end_time)
                          ) > TIMESTAMP(?, ?)
                    """;

            int reservedQuantity;

            try (PreparedStatement statement =
                         connection.prepareStatement(
                                 reservedQuantitySql
                         )) {

                statement.setInt(1, equipmentId);

                // Requested return datetime.
                statement.setDate(
                        2,
                        Date.valueOf(effectiveReturnDate)
                );
                statement.setTime(
                        3,
                        Time.valueOf(effectiveReturnTime)
                );

                // Requested start datetime.
                statement.setDate(
                        4,
                        Date.valueOf(reservationDate)
                );
                statement.setTime(
                        5,
                        Time.valueOf(startTime)
                );

                try (ResultSet resultSet = statement.executeQuery()) {
                    reservedQuantity = resultSet.next()
                            ? resultSet.getInt(1)
                            : 0;
                }
            }

            int availableQuantity =
                    totalQuantity - reservedQuantity;

            if (requestedQuantity > availableQuantity) {
                return false;
            }
        }

        return true;
    }

    private Reservation mapResultSet(ResultSet resultSet)
            throws SQLException {

        Date reservationDate =
                resultSet.getDate("reservation_date");

        Time startTime =
                resultSet.getTime("start_time");

        Time endTime =
                resultSet.getTime("end_time");

        Date returnDate =
                resultSet.getDate("return_date");

        Time returnTime =
                resultSet.getTime("return_time");

        Timestamp createdAt =
                resultSet.getTimestamp("created_at");

        Timestamp updatedAt =
                resultSet.getTimestamp("updated_at");

        Timestamp reviewedAt =
                resultSet.getTimestamp("reviewed_at");

        int reviewedByValue =
                resultSet.getInt("reviewed_by");

        Integer reviewedBy = resultSet.wasNull()
                ? null
                : reviewedByValue;

        Reservation reservation = new Reservation(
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
                createdAt != null
                        ? createdAt.toLocalDateTime()
                        : null,
                updatedAt != null
                        ? updatedAt.toLocalDateTime()
                        : null,
                reviewedBy,
                resultSet.getString("reviewer_name"),
                reviewedAt != null
                        ? reviewedAt.toLocalDateTime()
                        : null
        );

        reservation.setReturnDate(
                returnDate != null
                        ? returnDate.toLocalDate()
                        : null
        );

        reservation.setReturnTime(
                returnTime != null
                        ? returnTime.toLocalTime()
                        : null
        );

        reservation.setPurpose(
                resultSet.getString("purpose")
        );

        return reservation;
    }

    private Integer getNullableInt(
            ResultSet resultSet,
            String columnName
    ) throws SQLException {

        int value = resultSet.getInt(columnName);

        return resultSet.wasNull() ? null : value;
    }
}