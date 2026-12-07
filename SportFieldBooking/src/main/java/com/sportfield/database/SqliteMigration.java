package com.sportfield.database;

import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Impor satu kali ke database kosong. SQLite dibuka read-only dan tidak dihapus. */
public final class SqliteMigration {
    private SqliteMigration() {}

    public static boolean migrateIfEmpty(Database target) {
        Path source = target.directory().resolve("sportfield.db");
        if (!Files.isRegularFile(source)) return false;
        return target.transaction(destination -> {
            try (Statement check = destination.createStatement();
                    ResultSet rows = check.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rows.next() && rows.getLong(1) > 0) return false;
            }
            for (String table : List.of("fields", "reservations", "payments")) {
                try (Statement check = destination.createStatement();
                        ResultSet rows = check.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    if (rows.next() && rows.getLong(1) > 0)
                        throw new IllegalStateException("Migrasi memerlukan database tujuan kosong.");
                }
            }
            Properties options = new Properties();
            options.setProperty("open_mode", "1"); // SQLITE_OPEN_READONLY
            try (Connection origin = DriverManager.getConnection("jdbc:sqlite:" + source, options)) {
                origin.setAutoCommit(false); // Snapshot pembacaan konsisten selama impor.
                for (String table : List.of("users", "fields", "reservations", "payments")) {
                    try (Statement select = origin.createStatement();
                            ResultSet rows = select.executeQuery("SELECT * FROM " + table)) {
                        ResultSetMetaData meta = rows.getMetaData();
                        List<String> columns = new ArrayList<>();
                        for (int i = 1; i <= meta.getColumnCount(); i++) columns.add(meta.getColumnName(i));
                        String extra = table.equals("fields") ? ",location,facilities,surface" : "";
                        String values = String.join(",", Collections.nCopies(columns.size(), "?"));
                        if (table.equals("fields")) values += ",'','','INDOOR'";
                        String sql = "INSERT INTO " + table + "(" + String.join(",", columns) + extra + ") VALUES (" + values + ")";
                        long count = 0;
                        try (PreparedStatement insert = destination.prepareStatement(sql)) {
                            while (rows.next()) {
                                for (int i = 1; i <= columns.size(); i++) insert.setObject(i, rows.getObject(i));
                                insert.executeUpdate();
                                count++;
                            }
                        }
                        try (Statement check = destination.createStatement();
                                ResultSet actual = check.executeQuery("SELECT COUNT(*) FROM " + table)) {
                            if (!actual.next() || actual.getLong(1) != count)
                                throw new SQLException("Jumlah baris migrasi tidak sesuai: " + table);
                        }
                    }
                }
                origin.rollback();
            }
            return true;
        });
    }
}
