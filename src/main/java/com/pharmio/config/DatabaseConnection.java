package com.pharmio.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DatabaseConnection {

        private static final Logger LOGGER = Logger.getLogger(DatabaseConnection.class.getName());

        private static final String URL = "jdbc:sqlserver://localhost:1433;"
                        + "databaseName=PHARMIO;"
                        + "encrypt=true;"
                        + "trustServerCertificate=true;";

        private static final String USER = System.getenv("sqlserver");

        private static final String PASSWORD = System.getenv("sqlserverpw");

        public static Connection getConnection()
                        throws SQLException {

                LOGGER.info("Connecting to SQL Server database...");
                try {
                        Connection conn = DriverManager.getConnection(URL, "ANHPHANSQL", "Hanh_1234");
                        LOGGER.info("Connected to SQL Server database successfully.");
                        return conn;
                } catch (SQLException e) {
                        LOGGER.log(Level.SEVERE, "Failed to connect to SQL Server database: " + e.getMessage(), e);
                        throw e;
                }
        }
}