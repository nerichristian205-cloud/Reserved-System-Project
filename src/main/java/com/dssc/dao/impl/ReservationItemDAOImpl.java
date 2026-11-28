
package com.dssc.dao.impl;

import com.dssc.dao.ReservationItemDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.ReservationItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReservationItemDAOImpl implements ReservationItemDAO {

    @Override
    public List<ReservationItem> getItemsByReservationId(int reservationId)
            throws SQLException {

        List<ReservationItem> items = new ArrayList<>();

        String sql = """
                SELECT ri.reservation_item_id,
                       ri.reservation_id,
                       ri.equipment_id,
                       e.equipment_name,
                       e.equipment_code,
                       ri.quantity
                FROM ReservationItem ri
                JOIN Equipment e
                    ON ri.equipment_id = e.equipment_id
                WHERE ri.reservation_id = ?
                ORDER BY e.equipment_name ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapResultSet(resultSet));
                }
            }
        }

        return items;
    }

    @Override
    public boolean addReservationItem(ReservationItem item)
            throws SQLException {

        String sql = """
                INSERT INTO ReservationItem
                (reservation_id, equipment_id, quantity)
                VALUES (?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, item.getReservationId());
            statement.setInt(2, item.getEquipmentId());
            statement.setInt(3, item.getQuantity());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean addReservationItems(
            Connection connection,
            int reservationId,
            List<ReservationItem> items
    ) throws SQLException {

        if (items == null || items.isEmpty()) {
            return true;
        }

        String sql = """
                INSERT INTO ReservationItem
                (reservation_id, equipment_id, quantity)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            for (ReservationItem item : items) {
                statement.setInt(1, reservationId);
                statement.setInt(2, item.getEquipmentId());
                statement.setInt(3, item.getQuantity());

                statement.addBatch();
            }

            int[] results = statement.executeBatch();

            for (int result : results) {
                if (result == PreparedStatement.EXECUTE_FAILED) {
                    throw new SQLException(
                            "Failed to save one or more reservation items."
                    );
                }
            }

            return true;
        }
    }

    @Override
    public boolean deleteItemsByReservationId(int reservationId)
            throws SQLException {

        String sql = """
                DELETE FROM ReservationItem
                WHERE reservation_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);

            return statement.executeUpdate() > 0;
        }
    }

    private ReservationItem mapResultSet(ResultSet resultSet)
            throws SQLException {

        return new ReservationItem(
                resultSet.getInt("reservation_item_id"),
                resultSet.getInt("reservation_id"),
                resultSet.getInt("equipment_id"),
                resultSet.getString("equipment_name"),
                resultSet.getString("equipment_code"),
                resultSet.getInt("quantity")
        );
    }
}
