package com.sportfield;

import com.sportfield.database.Database;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Database terpisah per test/JVM; hanya schema dengan nama acak milik test yang dihapus. */
final class TestDatabases {
    static Database create(Path directory) throws Exception {
        String schema = "sportfield_booking_test_" + UUID.randomUUID().toString().replace("-", "");
        String server = System.getProperty("sportfield.test.server", "jdbc:mysql://127.0.0.1:3306/");
        String user = System.getProperty("sportfield.test.user", "root");
        String password = System.getProperty("sportfield.test.password", "");
        try (Connection c = DriverManager.getConnection(server, user, password); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE " + schema + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!schema.matches("sportfield_booking_test_[0-9a-f]{32}")) return;
            try (Connection c = DriverManager.getConnection(server, user, password); Statement s = c.createStatement()) {
                s.executeUpdate("DROP DATABASE " + schema);
            } catch (SQLException e) { System.err.println("Test schema cleanup failed: " + schema); }
        }));
        Files.createDirectories(directory);
        Properties config = new Properties();
        config.setProperty("db.url", server + schema + "?connectionTimeZone=LOCAL");
        config.setProperty("db.username", user); config.setProperty("db.password", password);
        try (var out = Files.newOutputStream(directory.resolve("mysql.properties"))) { config.store(out, "Isolated test database"); }
        return new Database(directory);
    }
}
