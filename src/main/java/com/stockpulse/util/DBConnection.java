package com.stockpulse.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC connection utility for StockPulse.
 * Reads connection settings from environment variables (DB_URL, DB_USERNAME, DB_PASSWORD)
 * with safe local development defaults.
 */
public final class DBConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/stockpulse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USERNAME = "root";
    private static final String DEFAULT_PASSWORD = "";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("MySQL JDBC Driver not found: " + e.getMessage());
        }
    }

    private DBConnection() {
    }

    /**
     * Opens and returns a new JDBC Connection to MySQL.
     *
     * @return active SQL Connection
     * @throws SQLException if connection fails
     */
    public static Connection getConnection() throws SQLException {
        String url = getConfigValue("DB_URL", DEFAULT_URL);
        String username = getConfigValue("DB_USERNAME", DEFAULT_USERNAME);
        String password = getConfigValue("DB_PASSWORD", DEFAULT_PASSWORD);

        return DriverManager.getConnection(url, username, password);
    }

    private static String getConfigValue(String key, String defaultValue) {
        String envValue = System.getenv(key);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }
        String propValue = System.getProperty(key);
        if (propValue != null && !propValue.isBlank()) {
            return propValue.trim();
        }
        return defaultValue;
    }
}
