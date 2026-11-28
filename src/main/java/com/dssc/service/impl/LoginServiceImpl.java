package com.dssc.service.impl;


import com.dssc.dao.UserDAO;
import com.dssc.model.User;
import com.dssc.service.LoginService;
import com.dssc.validation.LoginValidator;

import java.sql.SQLException;

public class LoginServiceImpl implements LoginService {

    private final UserDAO userDAO;
    private final LoginValidator validator;

    public LoginServiceImpl(
            UserDAO userDAO,
            LoginValidator validator) {

        this.userDAO = userDAO;
        this.validator = validator;
    }

    @Override
    public User login(String identifier, String password) {

        // Validate login inputs
        String validationError = validator.validateLogin(
                identifier, password);

        if (validationError != null) {
            return null;
        }

        try {
            // Find account using School ID or Email
            User user = userDAO.findByIdentifier(identifier.trim());

            if (user == null) {
                return null;
            }

            // Check account status
            if (!"Active".equalsIgnoreCase(user.getStatus())) {
                return null;
            }

            // Verify password
            if (!user.getPassword().equals(password)) {
                return null;
            }

            return user;

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}
