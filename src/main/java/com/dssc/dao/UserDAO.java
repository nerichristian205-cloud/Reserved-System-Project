
package com.dssc.dao;

import com.dssc.model.User;
import java.sql.SQLException;

public interface UserDAO {

    // Registration Method
    boolean isSchoolIdExists(String schoolId) throws SQLException;

    boolean isEmailExists(String email) throws SQLException;

    boolean registerUser(User user) throws SQLException;

    // Login method
    User findByIdentifier(String identifier) throws SQLException;
}
