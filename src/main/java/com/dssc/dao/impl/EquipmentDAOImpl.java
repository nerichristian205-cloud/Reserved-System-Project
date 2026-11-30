
package com.dssc.dao.impl;

import com.dssc.dao.EquipmentDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class EquipmentDAOImpl implements EquipmentDAO {

    @Override
    public List<Equipment> getAllEquipment() throws SQLException {

        List<Equipment> equipmentList = new ArrayList<>();

        String sql = """
                SELECT e.equipment_id,
                       e.equipment_code,
                       e.equipment_name,
                       e.category_id,
                       ec.category_name,
                       e.description,
                       e.image_path,
                       e.total_quantity,
                       e.status
                FROM Equipment e
                JOIN EquipmentCategory ec
                    ON e.category_id = ec.category_id
                ORDER BY e.equipment_name ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                equipmentList.add(mapResultSet(resultSet));
            }
        }

        return equipmentList;
    }

    @Override
    public Equipment findById(int equipmentId) throws SQLException {

        String sql = """
                SELECT e.equipment_id,
                       e.equipment_code,
                       e.equipment_name,
                       e.category_id,
                       ec.category_name,
                       e.description,
                       e.image_path,
                       e.total_quantity,
                       e.status
                FROM Equipment e
                JOIN EquipmentCategory ec
                    ON e.category_id = ec.category_id
                WHERE e.equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, equipmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }

    @Override
    public Equipment findByCode(String equipmentCode) throws SQLException {

        String sql = """
                SELECT e.equipment_id,
                       e.equipment_code,
                       e.equipment_name,
                       e.category_id,
                       ec.category_name,
                       e.description,
                       e.image_path,
                       e.total_quantity,
                       e.status
                FROM Equipment e
                JOIN EquipmentCategory ec
                    ON e.category_id = ec.category_id
                WHERE e.equipment_code = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, equipmentCode);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }

    // --------------------------------------------------
    // LEGACY SINGLE-DAY AVAILABILITY
    // --------------------------------------------------

    @Override
    public int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) throws SQLException {

        return getAvailableQuantity(
                equipmentId,
                reservationDate,
                startTime,
                reservationDate,
                endTime
        );
    }

    // --------------------------------------------------
    // EQUIPMENT BORROWING-PERIOD AVAILABILITY
    // --------------------------------------------------

    @Override
    public int getAvailableQuantity(
            int equipmentId,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException {

        if (equipmentId <= 0
                || equipmentBorrowDate == null
                || equipmentBorrowTime == null
                || returnDate == null
                || returnTime == null) {
            return 0;
        }

        LocalDateTime requestedBorrow = LocalDateTime.of(
                equipmentBorrowDate,
                equipmentBorrowTime
        );

        LocalDateTime requestedReturn = LocalDateTime.of(
                returnDate,
                returnTime
        );

        if (!requestedBorrow.isBefore(requestedReturn)) {
            return 0;
        }

        String equipmentSql = """
                SELECT total_quantity, status
                FROM Equipment
                WHERE equipment_id = ?
                """;

        /*
         * Check overlapping equipment borrowing periods.
         *
         * Legacy reservations without equipment_borrow_date/time
         * use the event reservation date and start time.
         *
         * Legacy reservations without return_date/time
         * use the event reservation date and end time.
         */
        String reservedSql = """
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

        try (Connection connection = DatabaseConnection.getConnection()) {

            int totalQuantity;
            String status;

            // Get equipment quantity and status.
            try (PreparedStatement statement =
                         connection.prepareStatement(equipmentSql)) {

                statement.setInt(1, equipmentId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        return 0;
                    }

                    totalQuantity =
                            resultSet.getInt("total_quantity");

                    status =
                            resultSet.getString("status");
                }
            }

            if (!"Active".equalsIgnoreCase(status)
                    || totalQuantity <= 0) {
                return 0;
            }

            int reservedQuantity;

            try (PreparedStatement statement =
                         connection.prepareStatement(reservedSql)) {

                statement.setInt(1, equipmentId);

                // Requested return datetime.
                statement.setDate(
                        2,
                        Date.valueOf(returnDate)
                );

                statement.setTime(
                        3,
                        Time.valueOf(returnTime)
                );

                // Requested borrow datetime.
                statement.setDate(
                        4,
                        Date.valueOf(equipmentBorrowDate)
                );

                statement.setTime(
                        5,
                        Time.valueOf(equipmentBorrowTime)
                );

                try (ResultSet resultSet = statement.executeQuery()) {
                    reservedQuantity = resultSet.next()
                            ? resultSet.getInt(1)
                            : 0;
                }
            }

            return Math.max(
                    0,
                    totalQuantity - reservedQuantity
            );
        }
    }

    // --------------------------------------------------
    // EQUIPMENT MANAGEMENT
    // --------------------------------------------------

    @Override
    public boolean addEquipment(Equipment equipment) throws SQLException {

        String sql = """
                INSERT INTO Equipment
                (
                    equipment_code,
                    equipment_name,
                    category_id,
                    description,
                    image_path,
                    total_quantity,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, equipment.getEquipmentCode());
            statement.setString(2, equipment.getEquipmentName());
            statement.setInt(3, equipment.getCategoryId());
            statement.setString(4, equipment.getDescription());
            statement.setString(5, equipment.getImagePath());
            statement.setInt(6, equipment.getTotalQuantity());
            statement.setString(7, equipment.getStatus());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateEquipment(Equipment equipment) throws SQLException {

        String sql = """
                UPDATE Equipment
                SET equipment_code = ?,
                    equipment_name = ?,
                    category_id = ?,
                    description = ?,
                    image_path = ?,
                    total_quantity = ?,
                    status = ?
                WHERE equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, equipment.getEquipmentCode());
            statement.setString(2, equipment.getEquipmentName());
            statement.setInt(3, equipment.getCategoryId());
            statement.setString(4, equipment.getDescription());
            statement.setString(5, equipment.getImagePath());
            statement.setInt(6, equipment.getTotalQuantity());
            statement.setString(7, equipment.getStatus());
            statement.setInt(8, equipment.getEquipmentId());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteEquipment(int equipmentId) throws SQLException {

        String sql = """
                DELETE FROM Equipment
                WHERE equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, equipmentId);

            return statement.executeUpdate() > 0;
        }
    }

    // --------------------------------------------------
    // RESULT MAPPING
    // --------------------------------------------------

    private Equipment mapResultSet(ResultSet resultSet)
            throws SQLException {

        return new Equipment(
                resultSet.getInt("equipment_id"),
                resultSet.getString("equipment_code"),
                resultSet.getString("equipment_name"),
                resultSet.getInt("category_id"),
                resultSet.getString("category_name"),
                resultSet.getString("description"),
                resultSet.getString("image_path"),
                resultSet.getInt("total_quantity"),
                resultSet.getString("status")
        );
    }
}
