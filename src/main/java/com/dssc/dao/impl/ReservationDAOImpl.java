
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

    // =========================================================
    // RETRIEVE RESERVATIONS
    // =========================================================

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

    // =========================================================
    // CLASSROOM RESERVATIONS BY DATE
    // =========================================================

    @Override
    public List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException {

        List<Reservation> reservations = new ArrayList<>();

        // Pending and Approved reservations occupy the classroom.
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

    // =========================================================
    // INSERT RESERVATION
    // =========================================================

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
                    equipment_borrow_date,
                    equipment_borrow_time,
                    return_date,
                    return_time,
                    purpose,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'Pending')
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

            // Equipment-only records have no event schedule (NULL).
            setNullableDate(
                    statement,
                    4,
                    reservation.getReservationDate()
            );

            setNullableTime(
                    statement,
                    5,
                    reservation.getStartTime()
            );

            setNullableTime(
                    statement,
                    6,
                    reservation.getEndTime()
            );

            setNullableDate(
                    statement,
                    7,
                    reservation.getEquipmentBorrowDate()
            );

            setNullableTime(
                    statement,
                    8,
                    reservation.getEquipmentBorrowTime()
            );

            setNullableDate(
                    statement,
                    9,
                    reservation.getReturnDate()
            );

            setNullableTime(
                    statement,
                    10,
                    reservation.getReturnTime()
            );

            statement.setString(11, reservation.getPurpose());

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

    // =========================================================
    // UPDATE RESERVATION STATUS
    // =========================================================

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

    // =========================================================
    // LEGACY AVAILABILITY METHOD
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException {

        boolean hasEquipment =
                items != null && !items.isEmpty();

        return areResourcesAvailable(
                classroomId,
                reservationDate,
                startTime,
                endTime,
                hasEquipment ? reservationDate : null,
                hasEquipment ? startTime : null,
                hasEquipment ? reservationDate : null,
                hasEquipment ? endTime : null,
                items
        );
    }

    // =========================================================
    // LEGACY AVAILABILITY METHOD WITH RETURN SCHEDULE
    // =========================================================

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

        boolean hasEquipment =
                items != null && !items.isEmpty();

        return areResourcesAvailable(
                classroomId,
                reservationDate,
                startTime,
                endTime,
                hasEquipment ? reservationDate : null,
                hasEquipment ? startTime : null,
                hasEquipment ? returnDate : null,
                hasEquipment ? returnTime : null,
                items
        );
    }

    // =========================================================
    // NEW AVAILABILITY METHOD
    // =========================================================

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
    ) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            return areResourcesAvailable(
                    connection,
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
        }
    }

    // =========================================================
    // LEGACY TRANSACTION-BASED AVAILABILITY METHOD
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException {

        boolean hasEquipment =
                items != null && !items.isEmpty();

        return areResourcesAvailable(
                connection,
                classroomId,
                reservationDate,
                startTime,
                endTime,
                hasEquipment ? reservationDate : null,
                hasEquipment ? startTime : null,
                hasEquipment ? reservationDate : null,
                hasEquipment ? endTime : null,
                items
        );
    }

    // =========================================================
    // LEGACY TRANSACTION-BASED METHOD WITH RETURN SCHEDULE
    // =========================================================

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

        boolean hasEquipment =
                items != null && !items.isEmpty();

        return areResourcesAvailable(
                connection,
                classroomId,
                reservationDate,
                startTime,
                endTime,
                hasEquipment ? reservationDate : null,
                hasEquipment ? startTime : null,
                hasEquipment ? returnDate : null,
                hasEquipment ? returnTime : null,
                items
        );
    }

    // =========================================================
    // NEW TRANSACTION-BASED AVAILABILITY METHOD
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException {

        // =====================================================
        // 1. BASIC VALIDATION
        // =====================================================

        if (connection == null
                || reservationDate == null
                || startTime == null
                || endTime == null
                || !startTime.isBefore(endTime)) {
            return false;
        }

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime eventStart =
                LocalDateTime.of(reservationDate, startTime);

        LocalDateTime eventEnd =
                LocalDateTime.of(reservationDate, endTime);

        // Event date must not be in the past.
        // Event start must be strictly in the future.
        if (reservationDate.isBefore(today)
                || !eventStart.isAfter(now)) {
            return false;
        }

        // =====================================================
        // 2. RESOURCE VALIDATION
        // =====================================================

        if (classroomId != null && classroomId <= 0) {
            return false;
        }

        List<ReservationItem> requestedItems =
                items == null ? List.of() : items;

        boolean hasEquipment = !requestedItems.isEmpty();

        // At least one resource is required.
        if (classroomId == null && !hasEquipment) {
            return false;
        }

        // =====================================================
        // 3. EQUIPMENT SCHEDULE VALIDATION
        // Only applicable when equipment is selected.
        // Classroom-only reservations do not use these fields.
        // =====================================================

        if (hasEquipment) {

            // All equipment schedule fields are required.
            if (equipmentBorrowDate == null
                    || equipmentBorrowTime == null
                    || returnDate == null
                    || returnTime == null) {
                return false;
            }

            // Borrow date must be today or later.
            // Borrow date cannot be later than the event date.
            if (equipmentBorrowDate.isBefore(today)
                    || equipmentBorrowDate.isAfter(reservationDate)) {
                return false;
            }

            LocalDateTime equipmentBorrow =
                    LocalDateTime.of(
                            equipmentBorrowDate,
                            equipmentBorrowTime
                    );

            LocalDateTime equipmentReturn =
                    LocalDateTime.of(
                            returnDate,
                            returnTime
                    );

            // Borrow must be strictly in the future.
            if (!equipmentBorrow.isAfter(now)) {
                return false;
            }

            // Equipment must be borrowed on or before event start.
            if (equipmentBorrow.isAfter(eventStart)) {
                return false;
            }

            // Return must cover the event end.
            if (equipmentReturn.isBefore(eventEnd)) {
                return false;
            }

            // Return must be later than borrow.
            if (!equipmentBorrow.isBefore(equipmentReturn)) {
                return false;
            }

            // Validate every requested equipment item.
            for (ReservationItem item : requestedItems) {

                if (item == null
                        || item.getEquipmentId() <= 0
                        || item.getQuantity() <= 0) {
                    return false;
                }
            }
        }

        // =====================================================
        // 4. CLASSROOM PART
        // =====================================================

        if (classroomId != null
                && !isClassroomAvailable(
                connection,
                classroomId,
                reservationDate,
                startTime,
                endTime
        )) {
            return false;
        }

        // Classroom-only reservations finish after classroom checking.
        if (!hasEquipment) {
            return true;
        }

        // =====================================================
        // 5. EQUIPMENT PART
        // =====================================================

        return areEquipmentItemsAvailable(
                connection,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime,
                requestedItems
        );
    }

    // =========================================================
    // CLASSROOM AVAILABILITY (CLASSROOM RECORD)
    // =========================================================

    @Override
    public boolean isClassroomAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) throws SQLException {

        if (connection == null
                || classroomId == null
                || classroomId <= 0
                || reservationDate == null
                || startTime == null
                || endTime == null
                || !startTime.isBefore(endTime)) {
            return false;
        }

        LocalDateTime eventStart =
                LocalDateTime.of(reservationDate, startTime);

        if (reservationDate.isBefore(LocalDate.now())
                || !eventStart.isAfter(LocalDateTime.now())) {
            return false;
        }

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
            statement.setDate(2, Date.valueOf(reservationDate));
            statement.setTime(3, Time.valueOf(endTime));
            statement.setTime(4, Time.valueOf(startTime));

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next() && resultSet.getInt(1) > 0) {
                    return false;
                }
            }
        }

        return true;
    }

    // =========================================================
    // EQUIPMENT AVAILABILITY (EQUIPMENT RECORD)
    // =========================================================

    @Override
    public boolean areEquipmentItemsAvailable(
            Connection connection,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException {

        List<ReservationItem> requestedItems =
                items == null ? List.of() : items;

        if (connection == null
                || requestedItems.isEmpty()
                || equipmentBorrowDate == null
                || equipmentBorrowTime == null
                || returnDate == null
                || returnTime == null) {
            return false;
        }

        LocalDateTime equipmentBorrow =
                LocalDateTime.of(
                        equipmentBorrowDate,
                        equipmentBorrowTime
                );

        LocalDateTime equipmentReturn =
                LocalDateTime.of(returnDate, returnTime);

        // Borrow must be strictly in the future.
        if (equipmentBorrowDate.isBefore(LocalDate.now())
                || !equipmentBorrow.isAfter(LocalDateTime.now())) {
            return false;
        }

        // Return must be later than borrow.
        if (!equipmentBorrow.isBefore(equipmentReturn)) {
            return false;
        }

        for (ReservationItem item : requestedItems) {

            if (item == null
                    || item.getEquipmentId() <= 0
                    || item.getQuantity() <= 0) {
                return false;
            }
        }

        // Combine duplicate equipment IDs before checking quantities.
        Map<Integer, Integer> requestedQuantities = new HashMap<>();

        for (ReservationItem item : requestedItems) {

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

                    equipmentStatus = resultSet.getString("status");
                    totalQuantity = resultSet.getInt("total_quantity");
                }
            }

            if (!"Active".equalsIgnoreCase(equipmentStatus)
                    || totalQuantity <= 0) {
                return false;
            }

            /*
             * Conflict uses the independent borrow period.
             * Older records without borrow/return fields fall back to
             * reservation_date + start_time / end_time.
             */
            String reservedQuantitySql = """
                                SELECT COALESCE(SUM(ri.quantity), 0)
                                FROM ReservationItem ri
                                JOIN Reservation r
                                    ON ri.reservation_id = r.reservation_id
                                WHERE ri.equipment_id = ?
                                  AND r.status IN ('Pending', 'Approved')
                                  AND COALESCE(
                                        TIMESTAMP(
                                            r.equipment_borrow_date,
                                            r.equipment_borrow_time
                                        ),
                                        TIMESTAMP(
                                            r.reservation_date,
                                            r.start_time
                                        )
                                      ) < TIMESTAMP(?, ?)
                                  AND COALESCE(
                                        TIMESTAMP(r.return_date, r.return_time),
                                        TIMESTAMP(r.reservation_date, r.end_time)
                                      ) > TIMESTAMP(?, ?)
                                """;

            int reservedQuantity;

            try (PreparedStatement statement =
                         connection.prepareStatement(reservedQuantitySql)) {

                statement.setInt(1, equipmentId);

                // Requested return datetime.
                statement.setDate(2, Date.valueOf(returnDate));
                statement.setTime(3, Time.valueOf(returnTime));

                // Requested borrow datetime.
                statement.setDate(4, Date.valueOf(equipmentBorrowDate));
                statement.setTime(5, Time.valueOf(equipmentBorrowTime));

                try (ResultSet resultSet = statement.executeQuery()) {
                    reservedQuantity = resultSet.next()
                            ? resultSet.getInt(1)
                            : 0;
                }
            }

            if (requestedQuantity > totalQuantity - reservedQuantity) {
                return false;
            }
        }

        return true;
    }

    // =========================================================
    // RESULT MAPPING
    // =========================================================

    private Reservation mapResultSet(ResultSet resultSet)
            throws SQLException {

        Date reservationDate =
                resultSet.getDate("reservation_date");

        Time startTime =
                resultSet.getTime("start_time");

        Time endTime =
                resultSet.getTime("end_time");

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
                reservationDate != null
                        ? reservationDate.toLocalDate()
                        : null,
                startTime != null
                        ? startTime.toLocalTime()
                        : null,
                endTime != null
                        ? endTime.toLocalTime()
                        : null,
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

        reservation.setEquipmentBorrowDate(
                getNullableDate(
                        resultSet,
                        "equipment_borrow_date"
                )
        );

        reservation.setEquipmentBorrowTime(
                getNullableTime(
                        resultSet,
                        "equipment_borrow_time"
                )
        );

        reservation.setReturnDate(
                getNullableDate(
                        resultSet,
                        "return_date"
                )
        );

        reservation.setReturnTime(
                getNullableTime(
                        resultSet,
                        "return_time"
                )
        );

        reservation.setPurpose(
                resultSet.getString("purpose")
        );

        return reservation;
    }

    // =========================================================
    // NULLABLE RESULT HELPERS
    // =========================================================

    private Integer getNullableInt(
            ResultSet resultSet,
            String columnName
    ) throws SQLException {

        int value = resultSet.getInt(columnName);

        return resultSet.wasNull() ? null : value;
    }

    private LocalDate getNullableDate(
            ResultSet resultSet,
            String columnName
    ) throws SQLException {

        Date value = resultSet.getDate(columnName);

        return value != null ? value.toLocalDate() : null;
    }

    private LocalTime getNullableTime(
            ResultSet resultSet,
            String columnName
    ) throws SQLException {

        Time value = resultSet.getTime(columnName);

        return value != null ? value.toLocalTime() : null;
    }

    // =========================================================
    // NULLABLE STATEMENT HELPERS
    // =========================================================

    private void setNullableDate(
            PreparedStatement statement,
            int parameterIndex,
            LocalDate value
    ) throws SQLException {

        if (value == null) {
            statement.setNull(parameterIndex, Types.DATE);
        } else {
            statement.setDate(
                    parameterIndex,
                    Date.valueOf(value)
            );
        }
    }

    private void setNullableTime(
            PreparedStatement statement,
            int parameterIndex,
            LocalTime value
    ) throws SQLException {

        if (value == null) {
            statement.setNull(parameterIndex, Types.TIME);
        } else {
            statement.setTime(
                    parameterIndex,
                    Time.valueOf(value)
            );
        }
    }
}
