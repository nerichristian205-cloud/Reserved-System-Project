
package com.dssc.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/dssc_reservation_db";

    private static final String USERNAME = "root";

    private static final String PASSWORD = "Chris&prince18";

    private DatabaseConnection() {
        // Prevent object instantiation
    }

    public static Connection getConnection() throws SQLException {

        return DriverManager.getConnection(
                URL,
                USERNAME,
                PASSWORD
        );
    }
}
