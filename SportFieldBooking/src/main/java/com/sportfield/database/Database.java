package com.sportfield.database;

import java.nio.file.*;
import java.sql.*;

public final class Database {
    private final Path directory;

    public Database(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    public Path directory() {
        return directory;
    }

    public Connection connect() throws SQLException {
        Connection c =
                DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("sportfield.db"));
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) {
            c.close();
            throw e;
        }
        return c;
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    public <T> T read(SqlWork<T> work) {
        try (Connection c = connect()) {
            return work.execute(c);
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    /** Acquire a write lock before checking availability, including across app instances. */
    public <T> T transaction(SqlWork<T> work) {
        try (Connection c = connect();
                Statement s = c.createStatement()) {
            s.execute("BEGIN IMMEDIATE");
            try {
                T result = work.execute(c);
                s.execute("COMMIT");
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    s.execute("ROLLBACK");
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private IllegalStateException failure(SQLException e) {
        return new IllegalStateException("Operasi database gagal: " + e.getMessage(), e);
    }

    public void initialize() {
        try {
            Files.createDirectories(directory);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Folder data tidak dapat dibuat.", e);
        }
        transaction(c -> {
            try (Statement s = c.createStatement()) {
                s.executeUpdate(
                        """
                        CREATE TABLE IF NOT EXISTS users (
                            id TEXT PRIMARY KEY, name TEXT NOT NULL,
                            email TEXT NOT NULL COLLATE NOCASE UNIQUE,
                            phone TEXT NOT NULL, password_hash TEXT NOT NULL,
                            role TEXT NOT NULL CHECK(role IN ('ADMIN','CUSTOMER')))
                        """);
                s.executeUpdate(
                        """
                        CREATE TABLE IF NOT EXISTS fields (
                            id TEXT PRIMARY KEY, name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                            type TEXT NOT NULL CHECK(type IN ('BADMINTON','FUTSAL','BASKETBALL','TENNIS')),
                            hourly_rate INTEGER NOT NULL CHECK(hourly_rate BETWEEN 1 AND 1000000000),
                            opening TEXT NOT NULL, closing TEXT NOT NULL CHECK(opening < closing),
                            active INTEGER NOT NULL CHECK(active IN (0,1)),
                            description TEXT NOT NULL, photo_path TEXT NOT NULL)
                        """);
                s.executeUpdate(
                        """
                        CREATE TABLE IF NOT EXISTS reservations (
                            id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES users(id),
                            field_id TEXT NOT NULL REFERENCES fields(id), field_name TEXT NOT NULL,
                            date TEXT NOT NULL, start_time TEXT NOT NULL, end_time TEXT NOT NULL,
                            hourly_rate INTEGER NOT NULL CHECK(hourly_rate > 0),
                            status TEXT NOT NULL CHECK(status IN ('MENUNGGU_PEMBAYARAN','DIKONFIRMASI','SELESAI','DIBATALKAN','KEDALUWARSA')),
                            created_at TEXT NOT NULL, CHECK(start_time < end_time))
                        """);
                s.executeUpdate(
                        """
                        CREATE TABLE IF NOT EXISTS payments (
                            reservation_id TEXT PRIMARY KEY REFERENCES reservations(id),
                            method TEXT NOT NULL CHECK(method IN ('TUNAI','TRANSFER')),
                            status TEXT NOT NULL CHECK(status IN ('BELUM_DIBAYAR','LUNAS','DIBATALKAN')),
                            paid_at TEXT, CHECK((status = 'LUNAS' AND paid_at IS NOT NULL)
                                OR (status != 'LUNAS' AND paid_at IS NULL)))
                        """);
                s.executeUpdate(
                        "CREATE INDEX IF NOT EXISTS reservation_slots ON"
                            + " reservations(field_id,date,start_time,end_time)");
                s.executeUpdate(
                        "CREATE INDEX IF NOT EXISTS reservation_owner ON reservations(user_id)");
            }
            migrateReservationsStatusIfNeeded(c);
            return null;
        });
    }

    private void migrateReservationsStatusIfNeeded(Connection c) throws SQLException {
        String ddl = null;
        try (Statement s = c.createStatement();
                ResultSet rs =
                        s.executeQuery(
                                "SELECT sql FROM sqlite_master WHERE type='table' AND"
                                        + " name='reservations'")) {
            if (rs.next()) ddl = rs.getString(1);
        }
        if (ddl == null || ddl.contains("KEDALUWARSA")) return;
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = OFF");
            s.executeUpdate(
                    """
                    CREATE TABLE reservations_new (
                        id TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES users(id),
                        field_id TEXT NOT NULL REFERENCES fields(id), field_name TEXT NOT NULL,
                        date TEXT NOT NULL, start_time TEXT NOT NULL, end_time TEXT NOT NULL,
                        hourly_rate INTEGER NOT NULL CHECK(hourly_rate > 0),
                        status TEXT NOT NULL CHECK(status IN ('MENUNGGU_PEMBAYARAN','DIKONFIRMASI','SELESAI','DIBATALKAN','KEDALUWARSA')),
                        created_at TEXT NOT NULL, CHECK(start_time < end_time))
                    """);
            s.executeUpdate("INSERT INTO reservations_new SELECT * FROM reservations");
            s.executeUpdate("DROP TABLE reservations");
            s.executeUpdate("ALTER TABLE reservations_new RENAME TO reservations");
            s.executeUpdate(
                    "CREATE INDEX IF NOT EXISTS reservation_slots ON"
                            + " reservations(field_id,date,start_time,end_time)");
            s.executeUpdate(
                    "CREATE INDEX IF NOT EXISTS reservation_owner ON reservations(user_id)");
        } finally {
            try (Statement s = c.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
            }
        }
    }
}
