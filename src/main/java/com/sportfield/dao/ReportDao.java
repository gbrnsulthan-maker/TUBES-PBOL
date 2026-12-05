package com.sportfield.dao;

import com.sportfield.config.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportDao {
    public int countActiveFields() throws SQLException {
        return count("SELECT COUNT(*) FROM fields WHERE status='ACTIVE'");
    }

    public int countReservationsToday() throws SQLException {
        return count("SELECT COUNT(*) FROM reservations WHERE booking_date=CURDATE()");
    }

    public int countWaitingPayments() throws SQLException {
        return count("SELECT COUNT(*) FROM payments WHERE status IN ('PENDING','WAITING_VERIFICATION')");
    }

    public double totalPaidRevenue(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT COALESCE(SUM(p.amount),0) FROM payments p "
                + "JOIN reservations r ON r.id=p.reservation_id "
                + "WHERE p.status='PAID' AND r.booking_date BETWEEN ? AND ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(from));
            statement.setDate(2, Date.valueOf(to));
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    public List<String[]> recentReservations(int limit) throws SQLException {
        String sql = "SELECT r.booking_code,u.name,f.name,r.booking_date,r.status "
                + "FROM reservations r "
                + "JOIN users u ON u.id=r.user_id "
                + "LEFT JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                + "LEFT JOIN field_schedules fs ON fs.id=rs.schedule_id "
                + "LEFT JOIN fields f ON f.id=fs.field_id "
                + "GROUP BY r.id ORDER BY r.created_at DESC LIMIT ?";
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            rs.getString(1), rs.getString(2),
                            rs.getString(3), rs.getString(4), rs.getString(5)
                    });
                }
            }
        }
        return rows;
    }

    public List<String[]> reportTransactions(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT r.booking_code,u.name,f.name,r.booking_date,"
                + "COALESCE(CONCAT(TIME_FORMAT(r.start_time,'%H:%i'),'-',TIME_FORMAT(r.end_time,'%H:%i')),'-'),"
                + "p.amount,p.status "
                + "FROM payments p JOIN reservations r ON r.id=p.reservation_id "
                + "JOIN users u ON u.id=r.user_id "
                + "LEFT JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                + "LEFT JOIN field_schedules fs ON fs.id=rs.schedule_id "
                + "LEFT JOIN fields f ON f.id=fs.field_id "
                + "WHERE r.booking_date BETWEEN ? AND ? "
                + "GROUP BY p.id ORDER BY r.booking_date DESC";
        List<String[]> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(from));
            statement.setDate(2, Date.valueOf(to));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            rs.getString(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5),
                            String.format(java.util.Locale.forLanguageTag("id-ID"),
                                    "%,.0f", rs.getDouble(6)),
                            rs.getString(7)
                    });
                }
            }
        }
        return rows;
    }

    private int count(String sql) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
