
package com.dssc.dao.impl;

import com.dssc.dao.UserDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class UserDAOImpl implements UserDAO {

    // Check if School ID already exists
    @Override
    public boolean isSchoolIdExists(String schoolId) throws SQLException {

        String sql = "SELECT COUNT(*) FROM `User` WHERE school_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, schoolId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Check if Email already exists
    @Override
    public boolean isEmailExists(String email) throws SQLException {

        String sql = "SELECT COUNT(*) FROM `User` WHERE email = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Register new user
    @Override
    public boolean registerUser(User user) throws SQLException {

        String sql = """
                INSERT INTO `User`
                (full_name, school_id, email, password, role_id, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getFullName());
            statement.setString(2, user.getSchoolId());
            statement.setString(3, user.getEmail());
            statement.setString(4, user.getPassword());
            statement.setInt(5, user.getRoleId());
            statement.setString(6, user.getStatus());

            return statement.executeUpdate() > 0;
        }
    }

    // Find user using School ID or Email
    @Override
    public User findByIdentifier(String identifier) throws SQLException {

        String sql = """
                SELECT *
                FROM `User`
                WHERE school_id = ? OR email = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, identifier);
            statement.setString(2, identifier);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    Timestamp timestamp = resultSet.getTimestamp("created_at");

                    return new User(
                            resultSet.getInt("user_id"),
                            resultSet.getString("full_name"),
                            resultSet.getString("school_id"),
                            resultSet.getString("email"),
                            resultSet.getString("password"),
                            resultSet.getInt("role_id"),
                            resultSet.getString("status"),
                            timestamp != null
                                    ? timestamp.toLocalDateTime()
                                    : null
                    );
                }
            }
        }

        return null;
    }
}
