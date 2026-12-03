
package com.tala.miniapi.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConfig {

    private static final Properties properties = new Properties();

    static {
        try (FileInputStream input =
                     new FileInputStream("config/application.properties")) {

            properties.load(input);

        } catch (IOException e) {
            throw new RuntimeException(
                    "Could not load database configuration", e
            );
        }

        String url = properties.getProperty("db.url");

        if (url == null || url.isBlank()) {
            throw new IllegalStateException(
                    "Database URL is missing"
            );
        }
    }

public static Connection getConnection() throws SQLException {
        try {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
        throw new SQLException("SQL Server JDBC Driver was not found", e);
        }

    return DriverManager.getConnection(properties.getProperty("db.url"));
    }
}
