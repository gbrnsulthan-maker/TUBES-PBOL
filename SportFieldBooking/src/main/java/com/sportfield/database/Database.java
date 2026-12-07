package com.sportfield.database;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

/** MySQL JDBC untuk database relasional sportfield_booking. Folder lokal hanya menyimpan konfigurasi dan foto. */
public final class Database {
    private static final String DEFAULT_URL =
            "jdbc:mysql://127.0.0.1:3306/sportfield_booking?connectionTimeZone=LOCAL&connectTimeout=5000&socketTimeout=15000";

    private final Path directory;
    private final String url, username, password;

    public Database(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
        Properties p = new Properties();
        Path config = this.directory.resolve("mysql.properties");
        if (Files.exists(config)) {
            try (var in = Files.newInputStream(config)) {
                p.load(in);
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Konfigurasi MySQL tidak dapat dibaca.", e);
            }
        }
        url = System.getProperty("sportfield.jdbc.url", p.getProperty("db.url", DEFAULT_URL));
        username = System.getProperty("sportfield.jdbc.user", p.getProperty("db.username", "root"));
        password = System.getProperty("sportfield.jdbc.password", p.getProperty("db.password", ""));
    }

    public Path directory() {
        return directory;
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection c) throws SQLException;
    }

    public <T> T read(SqlWork<T> work) {
        try (Connection c = connect()) {
            return work.execute(c);
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    /**
     * Transaksi InnoDB standar dengan isolasi READ COMMITTED. Pencegahan bentrok slot menggunakan
     * SELECT ... FOR UPDATE pada tabel fields dan field_schedules di dalam transaksi yang sama.
     */
    public <T> T transaction(SqlWork<T> work) {
        try (Connection c = connect()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                T result = work.execute(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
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
        return new IllegalStateException(
                "Operasi MySQL gagal. Periksa server dan data/mysql.properties. " + e.getMessage(), e);
    }

    public void initialize() {
        try {
            Files.createDirectories(directory);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Folder data tidak dapat dibuat.", e);
        }
        read(c -> {
            try (var in = Database.class.getResourceAsStream("/database/schema.sql")) {
                if (in == null) throw new IllegalStateException("Schema MySQL tidak ditemukan.");
                String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                try (Statement s = c.createStatement()) {
                    for (String ddl : sql.split(";")) {
                        if (!ddl.isBlank()) s.executeUpdate(ddl);
                    }
                }
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            applyIdempotentMigrations(c);
            return null;
        });
    }

    private void applyIdempotentMigrations(Connection c) throws SQLException {
        // 1. Kolom minor idempotent tanpa merusak relasi FK existing
        addColumnIfMissing(c, "fields", "photo_path", "VARCHAR(500) NULL AFTER status");
        addColumnIfMissing(c, "fields", "facilities", "TEXT NULL AFTER photo_path");
        addColumnIfMissing(c, "fields", "opening_time", "TIME NOT NULL DEFAULT '08:00:00'");
        addColumnIfMissing(c, "fields", "closing_time", "TIME NOT NULL DEFAULT '22:00:00'");

        addColumnIfMissing(c, "reservations", "duration_hours", "INT NOT NULL DEFAULT 1 AFTER booking_date");
        addColumnIfMissing(c, "reservations", "start_time", "TIME NULL AFTER duration_hours");
        addColumnIfMissing(c, "reservations", "end_time", "TIME NULL AFTER start_time");

        addColumnIfMissing(c, "payment_histories", "admin_id", "BIGINT NULL AFTER payment_id");
        addColumnIfMissing(c, "cancellation_requests", "admin_id", "BIGINT NULL AFTER user_id");

        // 2. Pastikan enum status reservations mendukung EXPIRED secara idempotent
        ensureReservationStatusEnum(c);

        // 3. Rapikan kapitalisasi 4 kategori awal di tabel sports secara aman (tanpa melanggar UNIQUE)
        normalizeDefaultSportNames(c);
    }

    private static boolean hasColumn(Connection c, String table, String column) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "SELECT 1 FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?")) {
            p.setString(1, table);
            p.setString(2, column);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    private static void addColumnIfMissing(Connection c, String table, String column, String definition)
            throws SQLException {
        if (!hasColumn(c, table, column)) {
            try (Statement s = c.createStatement()) {
                s.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        }
    }

    private static void ensureReservationStatusEnum(Connection c) throws SQLException {
        String colType = null;
        try (PreparedStatement p = c.prepareStatement(
                "SELECT COLUMN_TYPE FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reservations' AND COLUMN_NAME = 'status'")) {
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) colType = r.getString(1);
            }
        }
        if (colType != null && !colType.contains("'EXPIRED'")) {
            try (Statement s = c.createStatement()) {
                s.executeUpdate(
                        "ALTER TABLE reservations MODIFY COLUMN status ENUM("
                                + "'PENDING_PAYMENT','WAITING_VERIFICATION','CONFIRMED',"
                                + "'COMPLETED','CANCELLATION_REQUESTED','CANCELLED','EXPIRED'"
                                + ") NOT NULL DEFAULT 'PENDING_PAYMENT'");
            }
        }
    }

    private static void normalizeDefaultSportNames(Connection c) throws SQLException {
        String[][] pairs = {
            {"FUTSAL", "Futsal"},
            {"BADMINTON", "Badminton"},
            {"BASKETBALL", "Basketball"},
            {"TENNIS", "Tennis"}
        };
        try (PreparedStatement p = c.prepareStatement(
                "UPDATE sports SET name = ? WHERE BINARY name = ?")) {
            for (String[] pair : pairs) {
                p.setString(1, pair[1]);
                p.setString(2, pair[0]);
                p.executeUpdate();
            }
        }
    }
}
