package com.sportfield.repository;

import com.sportfield.model.*;

import java.sql.*;
import java.time.*;
import java.util.*;

/**
 * Menyelaraskan tampilan jadwal mingguan (OpeningHours) dengan tabel relasional field_schedules
 * (per tanggal & jam) sambil selalu melindungi slot berstatus BOOKED.
 */
public final class ScheduleRepository {
    private static final int SYNC_HORIZON_DAYS = 30;

    public List<OpeningHours> list(Connection c, SportField field) throws SQLException {
        Long fieldId = FieldRepository.parseId(field.id());
        if (fieldId == null) {
            return defaultWeek(field);
        }
        Map<Integer, OpeningHours> derived = loadWeekForField(c, fieldId, field);
        List<OpeningHours> result = new ArrayList<>(7);
        for (int day = 1; day <= 7; day++) {
            result.add(derived.getOrDefault(day, new OpeningHours(day, field.opening(), field.closing(), false)));
        }
        return List.copyOf(result);
    }

    public Map<String, List<OpeningHours>> listAll(Connection c, List<SportField> allFields) throws SQLException {
        Map<Long, SportField> byId = new HashMap<>();
        for (SportField f : allFields) {
            Long id = FieldRepository.parseId(f.id());
            if (id != null) byId.put(id, f);
        }
        // Key: fieldId -> weekday (1..7) -> aggregated stats
        Map<Long, Map<Integer, DayStats>> statsMap = new HashMap<>();
        String sql =
                """
                SELECT field_id,
                       (WEEKDAY(schedule_date) + 1) AS weekday,
                       MIN(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN start_time END) AS open_start,
                       MAX(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN end_time END) AS open_end,
                       MIN(start_time) AS any_start,
                       MAX(end_time) AS any_end,
                       SUM(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN 1 ELSE 0 END) AS active_slots,
                       COUNT(*) AS total_slots
                FROM field_schedules
                WHERE schedule_date >= CURDATE()
                GROUP BY field_id, (WEEKDAY(schedule_date) + 1)
                """;
        try (PreparedStatement p = c.prepareStatement(sql);
                ResultSet r = p.executeQuery()) {
            while (r.next()) {
                long fid = r.getLong("field_id");
                int weekday = r.getInt("weekday");
                statsMap.computeIfAbsent(fid, k -> new HashMap<>())
                        .put(
                                weekday,
                                new DayStats(
                                        r.getTime("open_start"),
                                        r.getTime("open_end"),
                                        r.getTime("any_start"),
                                        r.getTime("any_end"),
                                        r.getInt("active_slots"),
                                        r.getInt("total_slots")));
            }
        }
        Map<String, List<OpeningHours>> result = new HashMap<>();
        for (SportField f : allFields) {
            Long fid = FieldRepository.parseId(f.id());
            Map<Integer, DayStats> perDay = fid == null ? Map.of() : statsMap.getOrDefault(fid, Map.of());
            List<OpeningHours> week = new ArrayList<>(7);
            for (int day = 1; day <= 7; day++) {
                DayStats st = perDay.get(day);
                week.add(toOpeningHours(day, f, st));
            }
            result.put(f.id(), List.copyOf(week));
        }
        return result;
    }

    public OpeningHours forDate(Connection c, SportField field, LocalDate date) throws SQLException {
        Long fieldId = FieldRepository.parseId(field.id());
        int weekday = date.getDayOfWeek().getValue();
        if (fieldId == null) {
            return new OpeningHours(weekday, field.opening(), field.closing(), false);
        }
        // Cek apakah tanggal spesifik sudah memiliki slot di field_schedules
        String sql =
                """
                SELECT MIN(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN start_time END) AS open_start,
                       MAX(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN end_time END) AS open_end,
                       MIN(start_time) AS any_start,
                       MAX(end_time) AS any_end,
                       SUM(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN 1 ELSE 0 END) AS active_slots,
                       COUNT(*) AS total_slots
                FROM field_schedules
                WHERE field_id = ? AND schedule_date = ?
                """;
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, fieldId);
            p.setDate(2, java.sql.Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) {
                if (r.next() && r.getInt("total_slots") > 0) {
                    DayStats st = new DayStats(
                            r.getTime("open_start"),
                            r.getTime("open_end"),
                            r.getTime("any_start"),
                            r.getTime("any_end"),
                            r.getInt("active_slots"),
                            r.getInt("total_slots"));
                    return toOpeningHours(weekday, field, st);
                }
            }
        }
        // Fallback ke pola weekday pada field_schedules atau default jam lapangan
        return list(c, field).get(weekday - 1);
    }

    /** Membaca peta status slot (jam mulai -> status ENUM) untuk tanggal tertentu pada field_schedules. */
    public Map<LocalTime, String> slotStatusesForDate(Connection c, String fieldIdStr, LocalDate date)
            throws SQLException {
        Long fieldId = FieldRepository.parseId(fieldIdStr);
        if (fieldId == null) return Map.of();
        Map<LocalTime, String> map = new HashMap<>();
        try (PreparedStatement p = c.prepareStatement(
                "SELECT start_time, status FROM field_schedules WHERE field_id = ? AND schedule_date = ?")) {
            p.setLong(1, fieldId);
            p.setDate(2, java.sql.Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    Time t = r.getTime("start_time");
                    if (t != null) {
                        LocalTime lt = t.toLocalTime();
                        map.put(LocalTime.of(lt.getHour(), 0), r.getString("status"));
                    }
                }
            }
        }
        return map;
    }

    /**
     * Sinkronkan perubahan jadwal mingguan dari ManageSchedulePanel ke tabel field_schedules
     * untuk 30 hari ke depan (dan tanggal mendatang yang sudah ada), sambil selalu melindungi slot BOOKED.
     */
    public void save(Connection c, String fieldIdStr, OpeningHours hours) throws SQLException {
        Long fieldId = FieldRepository.parseId(fieldIdStr);
        if (fieldId == null) throw new IllegalArgumentException("Lapangan tidak ditemukan.");

        LocalDate today = LocalDate.now();
        Set<LocalDate> targetDates = new LinkedHashSet<>();
        for (int offset = 0; offset <= SYNC_HORIZON_DAYS; offset++) {
            LocalDate d = today.plusDays(offset);
            if (d.getDayOfWeek().getValue() == hours.weekday()) {
                targetDates.add(d);
            }
        }
        // Sertakan juga tanggal mendatang lain yang sudah memiliki baris di field_schedules
        try (PreparedStatement p = c.prepareStatement(
                "SELECT DISTINCT schedule_date FROM field_schedules "
                        + "WHERE field_id = ? AND schedule_date >= ? AND (WEEKDAY(schedule_date) + 1) = ?")) {
            p.setLong(1, fieldId);
            p.setDate(2, java.sql.Date.valueOf(today));
            p.setInt(3, hours.weekday());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    targetDates.add(r.getDate(1).toLocalDate());
                }
            }
        }

        try (PreparedStatement closeAll = c.prepareStatement(
                        "UPDATE field_schedules SET status = 'CLOSED' "
                                + "WHERE field_id = ? AND schedule_date = ? AND status <> 'BOOKED'");
                PreparedStatement closeOutside = c.prepareStatement(
                        "UPDATE field_schedules SET status = 'CLOSED' "
                                + "WHERE field_id = ? AND schedule_date = ? "
                                + "AND (start_time < ? OR end_time > ?) AND status <> 'BOOKED'");
                PreparedStatement upsertSlot = c.prepareStatement(
                        "INSERT INTO field_schedules(field_id, schedule_date, start_time, end_time, status) "
                                + "VALUES (?,?,?,?,?) "
                                + "ON DUPLICATE KEY UPDATE status = IF(status = 'BOOKED', 'BOOKED', VALUES(status))")) {
            for (LocalDate date : targetDates) {
                if (hours.closed()) {
                    closeAll.setLong(1, fieldId);
                    closeAll.setDate(2, java.sql.Date.valueOf(date));
                    closeAll.executeUpdate();
                    // Pastikan minimal ada slot CLOSED agar hari libur terbaca konsisten di field_schedules
                    for (int h = hours.opening().getHour(); h < hours.closing().getHour(); h++) {
                        upsertSlot.setLong(1, fieldId);
                        upsertSlot.setDate(2, java.sql.Date.valueOf(date));
                        upsertSlot.setTime(3, Time.valueOf(LocalTime.of(h, 0)));
                        upsertSlot.setTime(4, Time.valueOf(LocalTime.of(h + 1, 0)));
                        upsertSlot.setString(5, "CLOSED");
                        upsertSlot.executeUpdate();
                    }
                } else {
                    closeOutside.setLong(1, fieldId);
                    closeOutside.setDate(2, java.sql.Date.valueOf(date));
                    closeOutside.setTime(3, Time.valueOf(hours.opening()));
                    closeOutside.setTime(4, Time.valueOf(hours.closing()));
                    closeOutside.executeUpdate();

                    for (int h = hours.opening().getHour(); h < hours.closing().getHour(); h++) {
                        upsertSlot.setLong(1, fieldId);
                        upsertSlot.setDate(2, java.sql.Date.valueOf(date));
                        upsertSlot.setTime(3, Time.valueOf(LocalTime.of(h, 0)));
                        upsertSlot.setTime(4, Time.valueOf(LocalTime.of(h + 1, 0)));
                        upsertSlot.setString(5, "AVAILABLE");
                        upsertSlot.executeUpdate();
                    }
                }
            }
        }
    }

    /**
     * Sinkronkan jam buka/tutup default lapangan ke slot field_schedules mendatang (melindungi BOOKED)
     * saat admin mengedit jam default di data lapangan.
     */
    public void syncDefaultHours(Connection c, String fieldIdStr, LocalTime opening, LocalTime closing)
            throws SQLException {
        Long fieldId = FieldRepository.parseId(fieldIdStr);
        if (fieldId == null) return;
        boolean hasExistingSlots;
        try (PreparedStatement p = c.prepareStatement(
                "SELECT 1 FROM field_schedules WHERE field_id = ? AND schedule_date >= CURDATE() LIMIT 1")) {
            p.setLong(1, fieldId);
            try (ResultSet r = p.executeQuery()) {
                hasExistingSlots = r.next();
            }
        }
        if (!hasExistingSlots) return;
        for (int weekday = 1; weekday <= 7; weekday++) {
            save(c, fieldIdStr, new OpeningHours(weekday, opening, closing, false));
        }
    }

    /**
     * Memastikan baris slot per jam tersedia di field_schedules untuk seluruh rentang operasional
     * pada tanggal tersebut (tidak pernah mengubah status slot yang sudah ada seperti BOOKED/BLOCKED/CLOSED).
     */
    public void ensureSlotsExist(Connection c, long fieldId, LocalDate date, LocalTime open, LocalTime close)
            throws SQLException {
        try (PreparedStatement ins = c.prepareStatement(
                "INSERT IGNORE INTO field_schedules(field_id, schedule_date, start_time, end_time, status) "
                        + "VALUES (?,?,?,?,'AVAILABLE')")) {
            for (int h = open.getHour(); h < close.getHour(); h++) {
                LocalTime slotStart = LocalTime.of(h, 0);
                LocalTime slotEnd = LocalTime.of(h + 1, 0);
                ins.setLong(1, fieldId);
                ins.setDate(2, java.sql.Date.valueOf(date));
                ins.setTime(3, Time.valueOf(slotStart));
                ins.setTime(4, Time.valueOf(slotEnd));
                ins.executeUpdate();
            }
        }
    }

    private Map<Integer, OpeningHours> loadWeekForField(Connection c, long fieldId, SportField field)
            throws SQLException {
        Map<Integer, OpeningHours> map = new HashMap<>();
        String sql =
                """
                SELECT (WEEKDAY(schedule_date) + 1) AS weekday,
                       MIN(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN start_time END) AS open_start,
                       MAX(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN end_time END) AS open_end,
                       MIN(start_time) AS any_start,
                       MAX(end_time) AS any_end,
                       SUM(CASE WHEN status IN ('AVAILABLE','BOOKED') THEN 1 ELSE 0 END) AS active_slots,
                       COUNT(*) AS total_slots
                FROM field_schedules
                WHERE field_id = ? AND schedule_date >= CURDATE()
                GROUP BY (WEEKDAY(schedule_date) + 1)
                """;
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, fieldId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    int day = r.getInt("weekday");
                    DayStats st = new DayStats(
                            r.getTime("open_start"),
                            r.getTime("open_end"),
                            r.getTime("any_start"),
                            r.getTime("any_end"),
                            r.getInt("active_slots"),
                            r.getInt("total_slots"));
                    map.put(day, toOpeningHours(day, field, st));
                }
            }
        }
        return map;
    }

    private record DayStats(
            Time openStart, Time openEnd, Time anyStart, Time anyEnd, int activeSlots, int totalSlots) {}

    private static OpeningHours toOpeningHours(int weekday, SportField field, DayStats st) {
        if (st == null || st.totalSlots() == 0) {
            return new OpeningHours(weekday, field.opening(), field.closing(), false);
        }
        boolean closed = st.activeSlots() == 0;
        Time startT = closed ? st.anyStart() : st.openStart();
        Time endT = closed ? st.anyEnd() : st.openEnd();
        LocalTime open = startT == null ? field.opening() : LocalTime.of(startT.toLocalTime().getHour(), 0);
        LocalTime close = endT == null ? field.closing() : LocalTime.of(endT.toLocalTime().getHour(), 0);
        if (!open.isBefore(close)) {
            open = field.opening();
            close = field.closing();
        }
        return new OpeningHours(weekday, open, close, closed);
    }

    private static List<OpeningHours> defaultWeek(SportField field) {
        List<OpeningHours> result = new ArrayList<>(7);
        for (int day = 1; day <= 7; day++) {
            result.add(new OpeningHours(day, field.opening(), field.closing(), false));
        }
        return List.copyOf(result);
    }
}
