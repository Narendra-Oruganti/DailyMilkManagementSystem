package com.milkapp.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central JDBC connection factory.
 *
 * Configure DB_URL, DB_USER and DB_PASS in the Tomcat process environment.
 * No credentials are stored in source control.
 */
public final class DBConnection {

    private DBConnection() {
        // Utility class
    }

    public static Connection getConnection() throws SQLException {
        String url = requiredEnv("DB_URL");
        String username = requiredEnv("DB_USER");
        String password = requiredEnv("DB_PASS");

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver is not available. Check the WAR dependencies.", e);
        }

        return DriverManager.getConnection(url, username, password);
    }

    private static String requiredEnv(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            throw new SQLException("Required database environment variable is not configured: " + name);
        }
        return value.trim();
    }
}
