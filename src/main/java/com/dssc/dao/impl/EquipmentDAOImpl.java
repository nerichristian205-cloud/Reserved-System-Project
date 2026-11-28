
package com.dssc.dao.impl;

import com.dssc.dao.EquipmentDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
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

    // Sa Available Quantity sa Equipment Details
    @Override
    public int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) throws SQLException {

        String equipmentSql = """
            SELECT total_quantity, status
            FROM Equipment
            WHERE equipment_id = ?
            """;

        String reservedSql = """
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

        try (Connection connection = DatabaseConnection.getConnection()) {

            int totalQuantity;
            String status;

            // Get total quantity and equipment status
            try (PreparedStatement statement =
                         connection.prepareStatement(equipmentSql)) {

                statement.setInt(1, equipmentId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        return 0;
                    }

                    totalQuantity = resultSet.getInt("total_quantity");
                    status = resultSet.getString("status");
                }
            }

            // Inactive equipment cannot be reserved
            if (!"Active".equalsIgnoreCase(status)) {
                return 0;
            }

            int reservedQuantity = 0;

            // Calculate reserved quantity for the selected date and time
            try (PreparedStatement statement =
                         connection.prepareStatement(reservedSql)) {

                statement.setInt(1, equipmentId);
                statement.setDate(2, java.sql.Date.valueOf(reservationDate));
                statement.setTime(3, java.sql.Time.valueOf(endTime));
                statement.setTime(4, java.sql.Time.valueOf(startTime));

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {
                        reservedQuantity = resultSet.getInt(1);
                    }
                }
            }

            // Available = Total - Reserved
            return Math.max(0, totalQuantity - reservedQuantity);
        }
    }

    @Override
    public boolean addEquipment(Equipment equipment) throws SQLException {

        String sql = """
                INSERT INTO Equipment
                (equipment_code, equipment_name, category_id,
                 description, image_path, total_quantity, status)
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

        String sql = "DELETE FROM Equipment WHERE equipment_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, equipmentId);

            return statement.executeUpdate() > 0;
        }
    }

    private Equipment mapResultSet(ResultSet resultSet) throws SQLException {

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
