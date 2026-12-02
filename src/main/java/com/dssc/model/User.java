package com.dssc.model;

import java.time.LocalDateTime;

/**
 * Concrete, backward-compatible user model used by existing DAO,
 * login, registration, and session code.
 */
public class User extends AbstractUser {

    public User(String fullName, String schoolId, String email,
                String password, int roleId) {
        super(fullName, schoolId, email, password, roleId);
    }

    public User(int userId, String fullName, String schoolId,
                String email, String password, int roleId,
                String status, LocalDateTime createdAt) {
        super(userId, fullName, schoolId, email, password,
                roleId, status, createdAt);
    }

    @Override
    public String getUserType() {
        return "User";
    }
}
