package com.sportfield.dao;

import com.sportfield.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentDao {
    public List<String[]> findAll() throws SQLException {
        String sql = "SELECT p.id,p.reservation_id,p.amount,p.method,p.status,p.proof_path,"
                + "p.admin_note,u.name customer_name,f.name field_name,r.booking_code "
                + "FROM payments p "
                + "JOIN reservations r ON r.id=p.reservation_id "
                + "JOIN users u ON u.id=r.user_id "
                + "LEFT JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                + "LEFT JOIN field_schedules fs ON fs.id=rs.schedule_id "
                + "LEFT JOIN fields f ON f.id=fs.field_id "
                + "GROUP BY p.id ORDER BY p.id DESC";
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        rs.getString("id"), rs.getString("reservation_id"),
                        rs.getString("booking_code"), rs.getString("customer_name"),
                        rs.getString("field_name"), rs.getString("method"),
                        String.format(java.util.Locale.forLanguageTag("id-ID"), "%,.0f",
                                rs.getDouble("amount")),
                        rs.getString("status"), rs.getString("proof_path"),
                        rs.getString("admin_note")
                });
            }
        }
        return rows;
    }

    public void verify(long paymentId, boolean approve, String note) throws SQLException {
        String selectPaymentSql = "SELECT status, reservation_id FROM payments WHERE id=? FOR UPDATE";
        String updatePaymentSql = "UPDATE payments SET status=?, admin_note=?, verified_at=NOW() WHERE id=?";
        String insertHistorySql = "INSERT INTO payment_histories(payment_id, from_status, to_status, note) "
                + "VALUES (?, ?, ?, ?)";
        String updateReservationSql = "UPDATE reservations SET status=? WHERE id=?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement selectPayment = connection.prepareStatement(selectPaymentSql);
                 PreparedStatement payment = connection.prepareStatement(updatePaymentSql);
                 PreparedStatement history = connection.prepareStatement(insertHistorySql);
                 PreparedStatement reservation = connection.prepareStatement(updateReservationSql)) {
                selectPayment.setLong(1, paymentId);
                String previousStatus;
                long reservationId;
                try (ResultSet rs = selectPayment.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Data pembayaran tidak ditemukan.");
                    }
                    previousStatus = rs.getString("status");
                    reservationId = rs.getLong("reservation_id");
                }
                if (!"PENDING".equalsIgnoreCase(previousStatus)
                        && !"WAITING_VERIFICATION".equalsIgnoreCase(previousStatus)) {
                    throw new SQLException("Pembayaran ini sudah diproses (" + previousStatus + ").");
                }

                String newStatus = approve ? "PAID" : "REJECTED";
                payment.setString(1, newStatus);
                payment.setString(2, note);
                payment.setLong(3, paymentId);
                payment.executeUpdate();

                history.setLong(1, paymentId);
                history.setString(2, previousStatus);
                history.setString(3, newStatus);
                history.setString(4, note);
                history.executeUpdate();

                reservation.setString(1, approve ? "CONFIRMED" : "PENDING_PAYMENT");
                reservation.setLong(2, reservationId);
                reservation.executeUpdate();
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
