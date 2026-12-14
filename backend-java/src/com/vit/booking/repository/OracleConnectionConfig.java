
package com.vit.booking.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class OracleConnectionConfig {
    // Update host, port, service/SID, username, and password to match your Oracle setup
    private static final String JDBC_URL =
            System.getenv().getOrDefault("ORACLE_JDBC_URL", "jdbc:oracle:thin:@localhost:1521/FREEPDB1");
    private static final String DB_USER =
            System.getenv().getOrDefault("ORACLE_DB_USER", "SYSTEM");
    private static final String DB_PASSWORD =
            System.getenv().getOrDefault("ORACLE_DB_PASSWORD", "your_password_here");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD);
    }
}