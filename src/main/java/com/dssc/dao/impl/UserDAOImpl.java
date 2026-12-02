
package com.dssc.dao.impl;

import com.dssc.dao.UserDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.User;
import com.dssc.model.StudentUser;
import com.dssc.model.FacultyUser;
import com.dssc.model.AdminUser;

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

                    int roleId = resultSet.getInt("role_id");
                    int userId = resultSet.getInt("user_id");
                    String fullName = resultSet.getString("full_name");
                    String schoolId = resultSet.getString("school_id");
                    String email = resultSet.getString("email");
                    String password = resultSet.getString("password");
                    String status = resultSet.getString("status");
                    java.time.LocalDateTime createdAt = timestamp != null
                            ? timestamp.toLocalDateTime()
                            : null;

                    // Role IDs follow the existing Role table:
                    // 1 = Student, 2 = Faculty, 3 = Admin.
                    // Return each specialized object through the existing User type.
                    switch (roleId) {
                        case 1:
                            return new StudentUser(userId, fullName, schoolId,
                                    email, password, roleId, status, createdAt);
                        case 2:
                            return new FacultyUser(userId, fullName, schoolId,
                                    email, password, roleId, status, createdAt);
                        case 3:
                            return new AdminUser(userId, fullName, schoolId,
                                    email, password, roleId, status, createdAt);
                        default:
                            // Preserve compatibility for any other role already in the database.
                            return new User(userId, fullName, schoolId,
                                    email, password, roleId, status, createdAt);
                    }
                }
            }
        }

        return null;
    }
}
