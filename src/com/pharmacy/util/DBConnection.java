package com.pharmacy.util;

import com.pharmacy.exception.PharmacyException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens JDBC connections. Settings come from the environment variables DB_URL, DB_USER and
 * DB_PASSWORD, falling back to db.properties on the classpath.
 * Callers own the connection and must close it (use try-with-resources).
 */
public final class DBConnection {
    private DBConnection() {
    }

    public static Connection getConnection() throws SQLException {
        Properties file = load();
        return DriverManager.getConnection(
                setting("DB_URL", "db.url", file),
                setting("DB_USER", "db.user", file),
                setting("DB_PASSWORD", "db.password", file));
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                properties.load(in);
            }
            return properties;
        } catch (IOException e) {
            throw new PharmacyException("Could not read db.properties", e);
        }
    }

    private static String setting(String env, String key, Properties file) {
        String value = System.getenv(env);
        if (value == null) {
            value = file.getProperty(key);
        }
        if (value == null) {
            throw new PharmacyException("Missing database setting: " + env + " or " + key);
        }
        return value;
    }
}
