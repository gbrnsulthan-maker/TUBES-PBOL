package com.sportfield;

import com.sportfield.database.*;
import com.sportfield.model.*;
import com.sportfield.service.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Arrays;

public final class MysqlMigrationTest {
    static void run() throws Exception {
        Path folder = Files.createTempDirectory("sportfield-migration-");
        Database db = TestDatabases.create(folder); db.initialize();
        Path source = folder.resolve("sportfield.db");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + source); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE users(id TEXT,name TEXT,email TEXT,phone TEXT,password_hash TEXT,role TEXT)");
            s.execute("CREATE TABLE fields(id TEXT,name TEXT,type TEXT,hourly_rate INTEGER,opening TEXT,closing TEXT,active INTEGER,description TEXT,photo_path TEXT)");
            s.execute("CREATE TABLE reservations(id TEXT,user_id TEXT,field_id TEXT,field_name TEXT,date TEXT,start_time TEXT,end_time TEXT,hourly_rate INTEGER,status TEXT,created_at TEXT)");
            s.execute("CREATE TABLE payments(reservation_id TEXT,method TEXT,status TEXT,paid_at TEXT)");
            try (var p = c.prepareStatement("INSERT INTO users VALUES ('legacy','Legacy','legacy@example.com','081234567890',?,'CUSTOMER')")) {
                p.setString(1, PasswordHasher.hash("secret123")); p.executeUpdate();
            }
            s.execute("INSERT INTO fields VALUES ('legacy-field','Legacy Court','FUTSAL',120000,'08:00','22:00',1,'Old description','classpath:/images/futsal.jpg')");
            s.execute("INSERT INTO reservations VALUES ('legacy-res','legacy','legacy-field','Legacy Court','2026-01-01','09:00','10:00',120000,'DIKONFIRMASI','2025-12-31T09:00')");
            s.execute("INSERT INTO payments VALUES ('legacy-res','TRANSFER','LUNAS','2025-12-31T09:01')");
        }
        byte[] before = Files.readAllBytes(source);
        if (!SqliteMigration.migrateIfEmpty(db)) throw new AssertionError("Migration skipped");
        User user = new AuthService(db).login("legacy@example.com", "secret123");
        Reservation reservation = new BookingService(db).list(user).get(0);
        if (!reservation.id().equals("legacy-res") || reservation.total()!=120000 || reservation.payment().status()!=Payment.Status.LUNAS)
            throw new AssertionError("Reservation/payment changed during migration");
        if (!new FieldService(db).list().get(0).photoPath().equals("classpath:/images/futsal.jpg")) throw new AssertionError("Photo path lost");
        if (SqliteMigration.migrateIfEmpty(db)) throw new AssertionError("Migration duplicated existing data");
        if (!Arrays.equals(before,Files.readAllBytes(source))) throw new AssertionError("SQLite source modified");
        System.out.println("PASS: SQLite to MySQL migration, password, IDs, amount, paid status, photo, idempotency, unchanged source");
    }
}
