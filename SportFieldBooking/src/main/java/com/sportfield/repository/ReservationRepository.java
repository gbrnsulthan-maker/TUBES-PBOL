package com.sportfield.repository;

import com.sportfield.model.*;

import java.sql.*;
import java.time.*;
import java.util.*;

public final class ReservationRepository {
    private static final String SELECT =
            """
            SELECT r.*, u.name AS customer_name, p.method, p.status AS payment_status, p.paid_at
            FROM reservations r JOIN users u ON u.id=r.user_id JOIN payments p ON p.reservation_id=r.id
            """;

    private Reservation map(ResultSet r) throws SQLException {
        String paidAt = r.getString("paid_at");
        return new Reservation(
                r.getString("id"),
                r.getString("user_id"),
                r.getString("customer_name"),
                r.getString("field_id"),
                r.getString("field_name"),
                LocalDate.parse(r.getString("date")),
                LocalTime.parse(r.getString("start_time")),
                LocalTime.parse(r.getString("end_time")),
                r.getLong("hourly_rate"),
                Reservation.Status.valueOf(r.getString("status")),
                new Payment(
                        PaymentMethod.valueOf(r.getString("method")),
                        Payment.Status.valueOf(r.getString("payment_status")),
                        paidAt == null ? null : LocalDateTime.parse(paidAt)),
                LocalDateTime.parse(r.getString("created_at")));
    }

    public List<Reservation> findAll(Connection c, String userId) throws SQLException {
        List<Reservation> rows = new ArrayList<>();
        try (PreparedStatement p =
                c.prepareStatement(
                        SELECT
                                + (userId == null ? "" : " WHERE r.user_id=?")
                                + " ORDER BY r.created_at")) {
            if (userId != null) p.setString(1, userId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(map(r));
            }
        }
        return List.copyOf(rows);
    }

    public Reservation find(Connection c, String id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(SELECT + " WHERE r.id=?")) {
            p.setString(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    public List<Reservation> forDate(Connection c, String fieldId, LocalDate date)
            throws SQLException {
        List<Reservation> rows = new ArrayList<>();
        try (PreparedStatement p =
                c.prepareStatement(
                        SELECT
                                + " WHERE r.field_id=? AND r.date=? AND r.status NOT IN"
                                + " ('DIBATALKAN','KEDALUWARSA')")) {
            p.setString(1, fieldId);
            p.setString(2, date.toString());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(map(r));
            }
        }
        return rows;
    }

    public boolean hasFutureOutside(Connection c, SportField f) throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement(
                        """
                        SELECT 1 FROM reservations WHERE field_id=? AND status NOT IN ('DIBATALKAN','KEDALUWARSA')
                        AND (date > ? OR (date = ? AND end_time > ?)) AND (start_time < ? OR end_time > ?) LIMIT 1
                        """)) {
            p.setString(1, f.id());
            p.setString(2, LocalDate.now().toString());
            p.setString(3, LocalDate.now().toString());
            p.setString(4, LocalTime.now().toString());
            p.setString(5, f.opening().toString());
            p.setString(6, f.closing().toString());
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    public void insert(Connection c, Reservation r) throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement("INSERT INTO reservations VALUES (?,?,?,?,?,?,?,?,?,?)")) {
            p.setString(1, r.id());
            p.setString(2, r.userId());
            p.setString(3, r.fieldId());
            p.setString(4, r.fieldName());
            p.setString(5, r.date().toString());
            p.setString(6, r.start().toString());
            p.setString(7, r.end().toString());
            p.setLong(8, r.hourlyRate());
            p.setString(9, r.status().name());
            p.setString(10, r.createdAt().toString());
            p.executeUpdate();
        }
        savePayment(c, r.id(), r.payment());
    }

    public int expireOverdue(Connection c, LocalDateTime now) throws SQLException {
        List<Reservation> pending = new ArrayList<>();
        try (PreparedStatement p =
                        c.prepareStatement(SELECT + " WHERE r.status='MENUNGGU_PEMBAYARAN'");
                ResultSet r = p.executeQuery()) {
            while (r.next()) {
                Reservation row = map(r);
                if (row.isPaymentExpired(now)) pending.add(row);
            }
        }
        for (Reservation r : pending) {
            updateStatus(c, r.id(), Reservation.Status.KEDALUWARSA);
            savePayment(c, r.id(), new Payment(r.payment().method(), Payment.Status.DIBATALKAN, null));
        }
        return pending.size();
    }

    public void updateStatus(Connection c, String id, Reservation.Status status)
            throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement("UPDATE reservations SET status=? WHERE id=?")) {
            p.setString(1, status.name());
            p.setString(2, id);
            p.executeUpdate();
        }
    }

    public void savePayment(Connection c, String id, Payment payment) throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement(
                        """
                        INSERT INTO payments VALUES (?,?,?,?) ON CONFLICT(reservation_id)
                        DO UPDATE SET method=excluded.method,status=excluded.status,paid_at=excluded.paid_at
                        """)) {
            p.setString(1, id);
            p.setString(2, payment.method().name());
            p.setString(3, payment.status().name());
            p.setString(4, payment.paidAt() == null ? null : payment.paidAt().toString());
            p.executeUpdate();
        }
    }
}
