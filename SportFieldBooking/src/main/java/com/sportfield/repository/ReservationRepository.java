package com.sportfield.repository;

import com.sportfield.model.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

/**
 * Mengelola reservasi, relasi slot (reservation_schedules -> field_schedules), pembayaran,
 * riwayat pembayaran, dan pengajuan pembatalan pada database relasional sportfield_booking.
 */
public final class ReservationRepository {

    public record PaymentReviewRow(
            String reservationId, String adminName, boolean approved, String note, String time) {}

    private static final String SELECT =
            """
            SELECT r.id AS res_pk, r.booking_code, r.user_id, u.name AS customer_name,
                   f.id AS field_id, f.name AS field_name,
                   r.booking_date, r.duration_hours, r.start_time, r.end_time,
                   slot_ref.min_start, slot_ref.max_end,
                   r.total_amount, r.status, r.created_at,
                   p.id AS payment_id, p.method, p.status AS payment_status, p.verified_at
            FROM reservations r
            JOIN users u ON u.id = r.user_id
            JOIN payments p ON p.reservation_id = r.id
            JOIN (
                SELECT rs.reservation_id,
                       MIN(fs.field_id) AS field_id,
                       MIN(fs.start_time) AS min_start,
                       MAX(fs.end_time) AS max_end
                FROM reservation_schedules rs
                JOIN field_schedules fs ON fs.id = rs.schedule_id
                GROUP BY rs.reservation_id
            ) slot_ref ON slot_ref.reservation_id = r.id
            JOIN fields f ON f.id = slot_ref.field_id
            """;

    public static String toDbStatus(Reservation.Status status) {
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> "PENDING_PAYMENT";
            case DIKONFIRMASI -> "CONFIRMED";
            case SELESAI -> "COMPLETED";
            case PENGAJUAN_PEMBATALAN -> "CANCELLATION_REQUESTED";
            case DIBATALKAN -> "CANCELLED";
            case KEDALUWARSA -> "EXPIRED";
        };
    }

    public static Reservation.Status fromDbStatus(String dbStatus) {
        if (dbStatus == null) return Reservation.Status.MENUNGGU_PEMBAYARAN;
        return switch (dbStatus.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING_PAYMENT", "WAITING_VERIFICATION", "MENUNGGU_PEMBAYARAN" ->
                    Reservation.Status.MENUNGGU_PEMBAYARAN;
            case "CONFIRMED", "DIKONFIRMASI" -> Reservation.Status.DIKONFIRMASI;
            case "COMPLETED", "SELESAI" -> Reservation.Status.SELESAI;
            case "CANCELLATION_REQUESTED", "PENGAJUAN_PEMBATALAN" ->
                    Reservation.Status.PENGAJUAN_PEMBATALAN;
            case "CANCELLED", "DIBATALKAN" -> Reservation.Status.DIBATALKAN;
            case "EXPIRED", "KEDALUWARSA" -> Reservation.Status.KEDALUWARSA;
            default -> Reservation.Status.MENUNGGU_PEMBAYARAN;
        };
    }

    public static String toDbMethod(PaymentMethod method) {
        if (method == null) return "CASH";
        return switch (method) {
            case TUNAI -> "CASH";
            case TRANSFER -> "BANK_TRANSFER";
            case QRIS -> "QRIS";
        };
    }

    public static PaymentMethod fromDbMethod(String dbMethod) {
        if (dbMethod == null || dbMethod.isBlank()) return PaymentMethod.TUNAI;
        return switch (dbMethod.trim().toUpperCase(Locale.ROOT)) {
            case "CASH", "TUNAI" -> PaymentMethod.TUNAI;
            case "BANK_TRANSFER", "TRANSFER" -> PaymentMethod.TRANSFER;
            case "QRIS" -> PaymentMethod.QRIS;
            default -> PaymentMethod.TUNAI;
        };
    }

    public static String toDbPaymentStatus(Payment.Status status) {
        if (status == null) return "PENDING";
        return switch (status) {
            case BELUM_DIBAYAR -> "PENDING";
            case LUNAS -> "PAID";
            case DIBATALKAN -> "REJECTED";
        };
    }

    public static Payment.Status fromDbPaymentStatus(String dbStatus) {
        if (dbStatus == null) return Payment.Status.BELUM_DIBAYAR;
        return switch (dbStatus.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING", "WAITING_VERIFICATION", "BELUM_DIBAYAR" -> Payment.Status.BELUM_DIBAYAR;
            case "PAID", "LUNAS" -> Payment.Status.LUNAS;
            case "REJECTED", "REFUNDED", "DIBATALKAN" -> Payment.Status.DIBATALKAN;
            default -> Payment.Status.BELUM_DIBAYAR;
        };
    }

    private Reservation map(ResultSet r) throws SQLException {
        Time st = r.getTime("start_time");
        if (st == null) st = r.getTime("min_start");
        Time et = r.getTime("end_time");
        if (et == null) et = r.getTime("max_end");
        LocalTime start = st.toLocalTime();
        LocalTime end = et.toLocalTime();

        int duration = r.getInt("duration_hours");
        if (duration <= 0) {
            duration = Math.max(1, (int) Duration.between(start, end).toHours());
        }
        BigDecimal totalAmount = r.getBigDecimal("total_amount");
        long total = totalAmount == null ? 0L : totalAmount.longValue();
        long hourlyRate = duration > 0 ? total / duration : total;

        Timestamp verifiedTs = r.getTimestamp("verified_at");
        Timestamp createdTs = r.getTimestamp("created_at");
        LocalDateTime paidAt = verifiedTs == null ? null : verifiedTs.toLocalDateTime();
        LocalDateTime createdAt = createdTs == null ? LocalDateTime.now() : createdTs.toLocalDateTime();

        return new Reservation(
                r.getString("booking_code"),
                Long.toString(r.getLong("user_id")),
                r.getString("customer_name"),
                Long.toString(r.getLong("field_id")),
                r.getString("field_name"),
                r.getDate("booking_date").toLocalDate(),
                start,
                end,
                hourlyRate,
                fromDbStatus(r.getString("status")),
                new Payment(
                        fromDbMethod(r.getString("method")),
                        fromDbPaymentStatus(r.getString("payment_status")),
                        paidAt),
                createdAt);
    }

    private static Long parseLongOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long resolveReservationPk(Connection c, String bookingCodeOrId) throws SQLException {
        if (bookingCodeOrId == null || bookingCodeOrId.isBlank()) return null;
        try (PreparedStatement p = c.prepareStatement(
                "SELECT id FROM reservations WHERE booking_code = ?")) {
            p.setString(1, bookingCodeOrId.trim());
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) return r.getLong(1);
            }
        }
        Long numeric = parseLongOrNull(bookingCodeOrId);
        if (numeric != null) {
            try (PreparedStatement p = c.prepareStatement("SELECT id FROM reservations WHERE id = ?")) {
                p.setLong(1, numeric);
                try (ResultSet r = p.executeQuery()) {
                    if (r.next()) return r.getLong(1);
                }
            }
        }
        return null;
    }

    public List<Reservation> findAll(Connection c, String userId) throws SQLException {
        List<Reservation> rows = new ArrayList<>();
        Long numericUserId = userId == null ? null : parseLongOrNull(userId);
        if (userId != null && numericUserId == null) return List.of();
        String sql = SELECT + (numericUserId == null ? "" : " WHERE r.user_id = ?") + " ORDER BY r.created_at, r.id";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            if (numericUserId != null) p.setLong(1, numericUserId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(map(r));
            }
        }
        return List.copyOf(rows);
    }

    public Reservation find(Connection c, String bookingCodeOrId) throws SQLException {
        Long pk = resolveReservationPk(c, bookingCodeOrId);
        if (pk == null) return null;
        try (PreparedStatement p = c.prepareStatement(SELECT + " WHERE r.id = ?")) {
            p.setLong(1, pk);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    public List<Reservation> forDate(Connection c, String fieldId, LocalDate date) throws SQLException {
        Long numericFieldId = FieldRepository.parseId(fieldId);
        if (numericFieldId == null) return List.of();
        List<Reservation> rows = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(
                SELECT + " WHERE f.id = ? AND r.booking_date = ? AND r.status NOT IN ('CANCELLED','EXPIRED')")) {
            p.setLong(1, numericFieldId);
            p.setDate(2, java.sql.Date.valueOf(date));
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(map(r));
            }
        }
        return rows;
    }

    public boolean hasFutureOutside(Connection c, SportField f) throws SQLException {
        Long numericFieldId = FieldRepository.parseId(f.id());
        if (numericFieldId == null) return false;
        String sql =
                """
                SELECT 1
                FROM reservations r
                JOIN reservation_schedules rs ON rs.reservation_id = r.id
                JOIN field_schedules fs ON fs.id = rs.schedule_id
                WHERE fs.field_id = ?
                  AND r.status NOT IN ('CANCELLED','EXPIRED')
                  AND (r.booking_date > ? OR (r.booking_date = ? AND fs.end_time > ?))
                  AND (fs.start_time < ? OR fs.end_time > ?)
                LIMIT 1
                """;
        try (PreparedStatement p = c.prepareStatement(sql)) {
            LocalDate today = LocalDate.now();
            p.setLong(1, numericFieldId);
            p.setDate(2, java.sql.Date.valueOf(today));
            p.setDate(3, java.sql.Date.valueOf(today));
            p.setTime(4, Time.valueOf(LocalTime.now()));
            p.setTime(5, Time.valueOf(f.opening()));
            p.setTime(6, Time.valueOf(f.closing()));
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    /**
     * Menyimpan reservasi secara atomik dalam transaksi aktif:
     * 1) memastikan & mengunci slot di field_schedules (SELECT ... FOR UPDATE),
     * 2) insert reservations,
     * 3) insert reservation_schedules & update field_schedules.status = 'BOOKED',
     * 4) insert payments,
     * 5) mencatat riwayat awal di payment_histories.
     */
    public void insert(Connection c, Reservation r) throws SQLException {
        Long userPk = parseLongOrNull(r.userId());
        Long fieldPk = FieldRepository.parseId(r.fieldId());
        if (userPk == null || fieldPk == null) {
            throw new IllegalArgumentException("Referensi pengguna atau lapangan tidak valid.");
        }

        int duration = r.duration();
        ScheduleRepository scheduleRepo = new ScheduleRepository();
        SportField field = new FieldRepository().find(c, r.fieldId());
        OpeningHours dayHours = field == null
                ? new OpeningHours(r.date().getDayOfWeek().getValue(), r.start(), r.end(), false)
                : scheduleRepo.forDate(c, field, r.date());
        LocalTime seedOpen = r.start().isBefore(dayHours.opening()) ? r.start() : dayHours.opening();
        LocalTime seedClose = r.end().isAfter(dayHours.closing()) ? r.end() : dayHours.closing();
        scheduleRepo.ensureSlotsExist(c, fieldPk, r.date(), seedOpen, seedClose);

        // Lock slot target di field_schedules untuk mencegah double booking bersamaan
        List<Long> scheduleIds = new ArrayList<>(duration);
        try (PreparedStatement lockSlots = c.prepareStatement(
                """
                SELECT id, start_time, status
                FROM field_schedules
                WHERE field_id = ? AND schedule_date = ? AND start_time >= ? AND start_time < ?
                ORDER BY start_time
                FOR UPDATE
                """)) {
            lockSlots.setLong(1, fieldPk);
            lockSlots.setDate(2, java.sql.Date.valueOf(r.date()));
            lockSlots.setTime(3, Time.valueOf(r.start()));
            lockSlots.setTime(4, Time.valueOf(r.end()));
            try (ResultSet rs = lockSlots.executeQuery()) {
                while (rs.next()) {
                    String slotStatus = rs.getString("status");
                    if (!r.cancelled() && !"AVAILABLE".equalsIgnoreCase(slotStatus)) {
                        throw new IllegalArgumentException(
                                "Slot baru saja dipesan. Silakan pilih jadwal lain.");
                    }
                    scheduleIds.add(rs.getLong("id"));
                }
            }
        }
        if (scheduleIds.size() != duration) {
            throw new IllegalArgumentException("Slot jadwal tidak lengkap untuk durasi yang dipilih.");
        }

        long resPk;
        try (PreparedStatement insRes = c.prepareStatement(
                """
                INSERT INTO reservations(
                    user_id, booking_code, booking_date, duration_hours,
                    start_time, end_time, total_amount, status, created_at)
                VALUES (?,?,?,?,?,?,?,?,?)
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            insRes.setLong(1, userPk);
            insRes.setString(2, r.id());
            insRes.setDate(3, java.sql.Date.valueOf(r.date()));
            insRes.setInt(4, duration);
            insRes.setTime(5, Time.valueOf(r.start()));
            insRes.setTime(6, Time.valueOf(r.end()));
            insRes.setBigDecimal(7, BigDecimal.valueOf(r.total()));
            insRes.setString(8, toDbStatus(r.status()));
            insRes.setTimestamp(9, Timestamp.valueOf(r.createdAt()));
            insRes.executeUpdate();
            try (ResultSet keys = insRes.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Gagal mendapatkan ID reservasi baru.");
                resPk = keys.getLong(1);
            }
        }

        try (PreparedStatement insLink = c.prepareStatement(
                        "INSERT INTO reservation_schedules(reservation_id, schedule_id) VALUES (?,?)");
                PreparedStatement markBooked = c.prepareStatement(
                        "UPDATE field_schedules SET status = 'BOOKED' WHERE id = ?")) {
            for (Long schedId : scheduleIds) {
                insLink.setLong(1, resPk);
                insLink.setLong(2, schedId);
                insLink.executeUpdate();
                if (!r.cancelled()) {
                    markBooked.setLong(1, schedId);
                    markBooked.executeUpdate();
                }
            }
        }

        long paymentId;
        String dbPayStatus = toDbPaymentStatus(r.payment().status());
        Timestamp paidTs = r.payment().paidAt() == null ? null : Timestamp.valueOf(r.payment().paidAt());
        try (PreparedStatement insPay = c.prepareStatement(
                """
                INSERT INTO payments(reservation_id, amount, method, status, submitted_at, verified_at)
                VALUES (?,?,?,?,?,?)
                """,
                Statement.RETURN_GENERATED_KEYS)) {
            insPay.setLong(1, resPk);
            insPay.setBigDecimal(2, BigDecimal.valueOf(r.total()));
            insPay.setString(3, toDbMethod(r.payment().method()));
            insPay.setString(4, dbPayStatus);
            insPay.setTimestamp(5, Timestamp.valueOf(r.createdAt()));
            insPay.setTimestamp(6, paidTs);
            insPay.executeUpdate();
            try (ResultSet keys = insPay.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Gagal mendapatkan ID pembayaran baru.");
                paymentId = keys.getLong(1);
            }
        }

        // Riwayat awal pembayaran (admin_id NULL agar terpisah dari riwayat verifikasi admin)
        try (PreparedStatement insHist = c.prepareStatement(
                "INSERT INTO payment_histories(payment_id, admin_id, from_status, to_status, note) VALUES (?, NULL, NULL, ?, ?)")) {
            insHist.setLong(1, paymentId);
            insHist.setString(2, dbPayStatus);
            insHist.setString(3, "Pembayaran dibuat (" + toDbMethod(r.payment().method()) + ")");
            insHist.executeUpdate();
        }
    }

    public int expireOverdue(Connection c, LocalDateTime now) throws SQLException {
        List<Reservation> overdue = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(
                        SELECT + " WHERE r.status IN ('PENDING_PAYMENT','WAITING_VERIFICATION')");
                ResultSet r = p.executeQuery()) {
            while (r.next()) {
                Reservation row = map(r);
                if (row.isPaymentExpired(now)) overdue.add(row);
            }
        }
        for (Reservation r : overdue) {
            updateStatus(c, r.id(), Reservation.Status.KEDALUWARSA);
            savePayment(c, r.id(), new Payment(r.payment().method(), Payment.Status.DIBATALKAN, null), "Pembayaran kedaluwarsa");
            recordPaymentHistory(c, r.id(), null, "PENDING", "REJECTED", "Pembayaran kedaluwarsa");
            releaseSchedules(c, r.id());
        }
        return overdue.size();
    }

    public void updateStatus(Connection c, String bookingCodeOrId, Reservation.Status status)
            throws SQLException {
        Long pk = resolveReservationPk(c, bookingCodeOrId);
        if (pk == null) return;
        try (PreparedStatement p = c.prepareStatement("UPDATE reservations SET status = ? WHERE id = ?")) {
            p.setString(1, toDbStatus(status));
            p.setLong(2, pk);
            p.executeUpdate();
        }
    }

    public void savePayment(Connection c, String bookingCodeOrId, Payment payment) throws SQLException {
        savePayment(c, bookingCodeOrId, payment, null);
    }

    public void savePayment(Connection c, String bookingCodeOrId, Payment payment, String adminNote)
            throws SQLException {
        savePaymentWithDbStatus(
                c,
                bookingCodeOrId,
                toDbMethod(payment.method()),
                toDbPaymentStatus(payment.status()),
                payment.paidAt(),
                adminNote);
    }

    public void savePaymentWithDbStatus(
            Connection c,
            String bookingCodeOrId,
            String dbMethod,
            String dbStatus,
            LocalDateTime verifiedAt,
            String adminNote)
            throws SQLException {
        Long pk = resolveReservationPk(c, bookingCodeOrId);
        if (pk == null) return;
        try (PreparedStatement p = c.prepareStatement(
                """
                UPDATE payments
                SET method = ?, status = ?, verified_at = ?, admin_note = COALESCE(?, admin_note)
                WHERE reservation_id = ?
                """)) {
            p.setString(1, dbMethod);
            p.setString(2, dbStatus);
            p.setTimestamp(3, verifiedAt == null ? null : Timestamp.valueOf(verifiedAt));
            p.setString(4, adminNote);
            p.setLong(5, pk);
            p.executeUpdate();
        }
    }

    public void releaseSchedules(Connection c, String bookingCodeOrId) throws SQLException {
        Long pk = resolveReservationPk(c, bookingCodeOrId);
        if (pk == null) return;
        try (PreparedStatement p = c.prepareStatement(
                """
                UPDATE field_schedules fs
                JOIN reservation_schedules rs ON rs.schedule_id = fs.id
                SET fs.status = 'AVAILABLE'
                WHERE rs.reservation_id = ? AND fs.status = 'BOOKED'
                """)) {
            p.setLong(1, pk);
            p.executeUpdate();
        }
    }

    public void recordPaymentHistory(
            Connection c,
            String bookingCodeOrId,
            String adminIdStr,
            String fromStatus,
            String toStatus,
            String note)
            throws SQLException {
        Long resPk = resolveReservationPk(c, bookingCodeOrId);
        if (resPk == null) return;
        Long paymentId = null;
        try (PreparedStatement find = c.prepareStatement("SELECT id FROM payments WHERE reservation_id = ?")) {
            find.setLong(1, resPk);
            try (ResultSet r = find.executeQuery()) {
                if (r.next()) paymentId = r.getLong(1);
            }
        }
        if (paymentId == null) return;
        Long adminPk = parseLongOrNull(adminIdStr);
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO payment_histories(payment_id, admin_id, from_status, to_status, note) VALUES (?,?,?,?,?)")) {
            p.setLong(1, paymentId);
            if (adminPk == null) p.setNull(2, Types.BIGINT);
            else p.setLong(2, adminPk);
            p.setString(3, fromStatus);
            p.setString(4, toStatus);
            p.setString(5, note == null ? "" : note.trim());
            p.executeUpdate();
        }
    }

    public void createCancellationRequest(Connection c, String bookingCodeOrId, String userIdStr, String reason)
            throws SQLException {
        Long resPk = resolveReservationPk(c, bookingCodeOrId);
        Long userPk = parseLongOrNull(userIdStr);
        if (resPk == null || userPk == null) {
            throw new IllegalArgumentException("Reservasi tidak ditemukan.");
        }
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO cancellation_requests(reservation_id, user_id, reason, status) VALUES (?,?,?,'REQUESTED')")) {
            p.setLong(1, resPk);
            p.setLong(2, userPk);
            p.setString(3, reason == null || reason.isBlank() ? "Diajukan oleh pelanggan" : reason.trim());
            p.executeUpdate();
        }
    }

    public void approveCancellationRequest(Connection c, String bookingCodeOrId, String adminIdStr)
            throws SQLException {
        Long resPk = resolveReservationPk(c, bookingCodeOrId);
        if (resPk == null) return;
        Long adminPk = parseLongOrNull(adminIdStr);
        try (PreparedStatement p = c.prepareStatement(
                """
                UPDATE cancellation_requests
                SET status = 'APPROVED', processed_at = NOW(), admin_id = ?
                WHERE reservation_id = ? AND status = 'REQUESTED'
                """)) {
            if (adminPk == null) p.setNull(1, Types.BIGINT);
            else p.setLong(1, adminPk);
            p.setLong(2, resPk);
            p.executeUpdate();
        }
    }

    public List<PaymentReviewRow> listPaymentReviews(Connection c) throws SQLException {
        List<PaymentReviewRow> rows = new ArrayList<>();
        String sql =
                """
                SELECT r.booking_code, COALESCE(u.name, 'Admin') AS admin_name,
                       h.to_status, COALESCE(h.note, '') AS note, h.changed_at
                FROM payment_histories h
                JOIN payments p ON p.id = h.payment_id
                JOIN reservations r ON r.id = p.reservation_id
                LEFT JOIN users u ON u.id = h.admin_id
                WHERE h.admin_id IS NOT NULL
                ORDER BY h.id DESC
                """;
        try (PreparedStatement p = c.prepareStatement(sql);
                ResultSet r = p.executeQuery()) {
            while (r.next()) {
                String toStatus = r.getString("to_status");
                boolean approved = "PAID".equalsIgnoreCase(toStatus);
                Timestamp ts = r.getTimestamp("changed_at");
                String timeText = ts == null ? "" : ts.toLocalDateTime().toString();
                rows.add(
                        new PaymentReviewRow(
                                r.getString("booking_code"),
                                r.getString("admin_name"),
                                approved,
                                r.getString("note"),
                                timeText));
            }
        }
        return List.copyOf(rows);
    }
}
