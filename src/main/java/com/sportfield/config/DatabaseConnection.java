package com.sportfield.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {
    private static final Properties PROPERTIES = loadProperties();
    private static boolean fieldColumnsChecked;

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(
                PROPERTIES.getProperty("db.url"),
                PROPERTIES.getProperty("db.username"),
                PROPERTIES.getProperty("db.password"));
        try {
            ensureOptionalFieldColumns(connection);
            return connection;
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }
    }

    public static boolean isAvailable() {
        try (Connection connection = getConnection()) {
            return connection.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    private static synchronized void ensureOptionalFieldColumns(Connection connection)
            throws SQLException {
        if (fieldColumnsChecked) return;

        try (java.sql.Statement statement = connection.createStatement()) {
            ensureColumn(connection, statement, "fields", "photo_path",
                    "ALTER TABLE fields ADD COLUMN photo_path VARCHAR(500) NULL");
            ensureColumn(connection, statement, "fields", "facilities",
                    "ALTER TABLE fields ADD COLUMN facilities TEXT NULL");
            ensureColumn(connection, statement, "sports", "is_active",
                    "ALTER TABLE sports ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE");
            ensurePaymentHistorySchema(connection, statement);
            fieldColumnsChecked = true;
        } catch (SQLException e) {
            throw new SQLException(
                    "Database perlu diperbarui. Jalankan database/migration_full_integration.sql. "
                            + "Detail: " + e.getMessage(),
                    e);
        }
    }

    private static void ensurePaymentHistorySchema(Connection connection,
                                                   java.sql.Statement statement) throws SQLException {
        if (!tableExists(connection, "payment_histories")) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS payment_histories ("
                    + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                    + "payment_id BIGINT NOT NULL, "
                    + "from_status VARCHAR(40), "
                    + "to_status VARCHAR(40) NOT NULL, "
                    + "note TEXT, "
                    + "changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE"
                    + ") ENGINE=InnoDB");
            return;
        }
        if (columnExists(connection, "payment_histories", "old_status")
                && !columnExists(connection, "payment_histories", "from_status")) {
            statement.executeUpdate(
                    "ALTER TABLE payment_histories CHANGE COLUMN old_status from_status VARCHAR(40) NULL");
        } else {
            ensureColumn(connection, statement, "payment_histories", "from_status",
                    "ALTER TABLE payment_histories ADD COLUMN from_status VARCHAR(40) NULL AFTER payment_id");
        }
        if (columnExists(connection, "payment_histories", "new_status")
                && !columnExists(connection, "payment_histories", "to_status")) {
            statement.executeUpdate(
                    "ALTER TABLE payment_histories CHANGE COLUMN new_status to_status VARCHAR(40) NOT NULL");
        } else {
            ensureColumn(connection, statement, "payment_histories", "to_status",
                    "ALTER TABLE payment_histories ADD COLUMN to_status VARCHAR(40) NOT NULL AFTER from_status");
        }
    }

    private static void ensureColumn(Connection connection,
                                     java.sql.Statement statement,
                                     String tableName,
                                     String columnName,
                                     String alterSql) throws SQLException {
        if (columnExists(connection, tableName, columnName)) return;
        if (!tableExists(connection, tableName)) return;
        statement.executeUpdate(alterSql);
    }

    private static boolean columnExists(Connection connection,
                                        String tableName,
                                        String columnName) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? "
                + "AND COLUMN_NAME = ?";
        try (PreparedStatement check = connection.prepareStatement(sql)) {
            check.setString(1, tableName);
            check.setString(2, columnName);
            try (ResultSet rs = check.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static boolean tableExists(Connection connection, String tableName) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
        try (PreparedStatement check = connection.prepareStatement(sql)) {
            check.setString(1, tableName);
            try (ResultSet rs = check.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConnection.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (input != null) {
                properties.load(input);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Tidak dapat membaca application.properties", e);
        }
        return properties;
    }
}
