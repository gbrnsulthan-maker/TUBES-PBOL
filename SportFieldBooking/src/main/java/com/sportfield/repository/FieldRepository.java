package com.sportfield.repository;

import com.sportfield.model.SportField;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalTime;
import java.util.*;

/** Mengelola lapangan pada tabel relasional fields JOIN sports dan ringkasan jam dari field_schedules. */
public final class FieldRepository {
    private static final LocalTime DEFAULT_OPENING = LocalTime.of(8, 0);
    private static final LocalTime DEFAULT_CLOSING = LocalTime.of(22, 0);

    private static final String SELECT =
            """
            SELECT f.id, f.name, s.name AS sport_name, f.description, f.location,
                   f.surface_type, f.price_per_hour, f.status, f.photo_path, f.facilities,
                   f.opening_time, f.closing_time,
                   sched.min_start, sched.max_end
            FROM fields f
            JOIN sports s ON s.id = f.sport_id
            LEFT JOIN (
                SELECT field_id, MIN(start_time) AS min_start, MAX(end_time) AS max_end
                FROM field_schedules
                WHERE status IN ('AVAILABLE', 'BOOKED') AND schedule_date >= CURDATE()
                GROUP BY field_id
            ) sched ON sched.field_id = f.id
            """;

    private SportField map(ResultSet r) throws SQLException {
        BigDecimal price = r.getBigDecimal("price_per_hour");
        long rate = price == null ? 0L : price.longValue();

        Time minStart = r.getTime("min_start");
        Time maxEnd = r.getTime("max_end");
        Time colOpen = r.getTime("opening_time");
        Time colClose = r.getTime("closing_time");

        LocalTime opening = toHour(minStart != null ? minStart : colOpen, DEFAULT_OPENING);
        LocalTime closing = toHour(maxEnd != null ? maxEnd : colClose, DEFAULT_CLOSING);
        if (!opening.isBefore(closing)) {
            opening = toHour(colOpen, DEFAULT_OPENING);
            closing = toHour(colClose, DEFAULT_CLOSING);
        }
        if (!opening.isBefore(closing)) {
            opening = DEFAULT_OPENING;
            closing = DEFAULT_CLOSING;
        }

        String status = r.getString("status");
        boolean active = "ACTIVE".equalsIgnoreCase(status);

        return new SportField(
                Long.toString(r.getLong("id")),
                r.getString("name"),
                SportField.SportType.valueOf(r.getString("sport_name")),
                rate,
                opening,
                closing,
                active,
                nullToEmpty(r.getString("description")),
                nullToEmpty(r.getString("photo_path")),
                nullToEmpty(r.getString("location")),
                nullToEmpty(r.getString("facilities")),
                nullToEmpty(r.getString("surface_type")));
    }

    private static LocalTime toHour(Time t, LocalTime fallback) {
        if (t == null) return fallback;
        LocalTime lt = t.toLocalTime();
        return LocalTime.of(lt.getHour(), 0);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static Long parseId(String id) {
        if (id == null || id.isBlank()) return null;
        try {
            long val = Long.parseLong(id.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public List<SportField> findAll(Connection c) throws SQLException {
        List<SportField> result = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(SELECT + " ORDER BY f.name");
                ResultSet r = p.executeQuery()) {
            while (r.next()) result.add(map(r));
        }
        return List.copyOf(result);
    }

    public SportField find(Connection c, String id) throws SQLException {
        Long numericId = parseId(id);
        if (numericId == null) return null;
        try (PreparedStatement p = c.prepareStatement(SELECT + " WHERE f.id = ?")) {
            p.setLong(1, numericId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    public void lockForUpdate(Connection c, String id) throws SQLException {
        Long numericId = parseId(id);
        if (numericId == null) return;
        try (PreparedStatement p = c.prepareStatement("SELECT id FROM fields WHERE id = ? FOR UPDATE")) {
            p.setLong(1, numericId);
            try (ResultSet ignored = p.executeQuery()) {
                ignored.next();
            }
        }
    }

    public SportField save(Connection c, SportField f) throws SQLException {
        CategoryRepository catRepo = new CategoryRepository();
        long sportId = catRepo.requireIdByName(c, f.type().name());
        Long existingId = parseId(f.id());
        String status = f.active() ? "ACTIVE" : "INACTIVE";
        String surface = "OUTDOOR".equalsIgnoreCase(f.surface()) ? "OUTDOOR" : "INDOOR";

        if (existingId != null && existsById(c, existingId)) {
            try (PreparedStatement p = c.prepareStatement(
                    """
                    UPDATE fields
                    SET name = ?, sport_id = ?, description = ?, location = ?, surface_type = ?,
                        price_per_hour = ?, status = ?, photo_path = ?, facilities = ?,
                        opening_time = ?, closing_time = ?
                    WHERE id = ?
                    """)) {
                p.setString(1, f.name());
                p.setLong(2, sportId);
                p.setString(3, emptyToNull(f.description()));
                p.setString(4, emptyToNull(f.location()));
                p.setString(5, surface);
                p.setBigDecimal(6, BigDecimal.valueOf(f.hourlyRate()));
                p.setString(7, status);
                p.setString(8, emptyToNull(f.photoPath()));
                p.setString(9, emptyToNull(f.facilities()));
                p.setTime(10, Time.valueOf(f.opening()));
                p.setTime(11, Time.valueOf(f.closing()));
                p.setLong(12, existingId);
                p.executeUpdate();
            }
            return find(c, Long.toString(existingId));
        }

        try (PreparedStatement p = c.prepareStatement(
                """
                INSERT INTO fields(
                    name, sport_id, description, location, surface_type,
                    price_per_hour, status, photo_path, facilities, opening_time, closing_time)
                VALUES (?,?,?,?,?,?,?,?,?,?,?)
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, f.name());
            p.setLong(2, sportId);
            p.setString(3, emptyToNull(f.description()));
            p.setString(4, emptyToNull(f.location()));
            p.setString(5, surface);
            p.setBigDecimal(6, BigDecimal.valueOf(f.hourlyRate()));
            p.setString(7, status);
            p.setString(8, emptyToNull(f.photoPath()));
            p.setString(9, emptyToNull(f.facilities()));
            p.setTime(10, Time.valueOf(f.opening()));
            p.setTime(11, Time.valueOf(f.closing()));
            p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Gagal mendapatkan ID lapangan baru.");
                return find(c, Long.toString(keys.getLong(1)));
            }
        }
    }

    private static boolean existsById(Connection c, long id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT 1 FROM fields WHERE id = ?")) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }
}
