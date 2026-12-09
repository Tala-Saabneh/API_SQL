
package com.tala.miniapi.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConfig {

    // Store the database configuration properties
    private static final Properties properties = new Properties();

    // Load the database configuration
    static {
        try (FileInputStream input =new FileInputStream("config/application.properties")) {

            properties.load(input);

        } catch (IOException e) {

            throw new RuntimeException("Could not load database configuration", e
            );
        }

        // Retrieve the database connection URL
        String url = properties.getProperty("db.url");

        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Database URL is missing");
        }
    }

    // Create and return a connection to the database
    public static Connection getConnection() throws SQLException {

        try {
            // Load the SQL Server JDBC driver
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");

        } catch (ClassNotFoundException e) {

            // Throw an SQL exception if the JDBC driver is unavailable
            throw new SQLException("SQL Server JDBC Driver was not found", e);
        }

        // Establish the database connection using the configured URL
        return DriverManager.getConnection(properties.getProperty("db.url"));
    }
}
