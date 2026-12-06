package com.sportfield.dao;

import com.sportfield.config.DatabaseConnection;
import com.sportfield.model.Admin;
import com.sportfield.model.Customer;
import com.sportfield.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDao {
    public java.util.List<String[]> findAllUsers() throws SQLException {
        java.util.List<String[]> users = new java.util.ArrayList<>();
        String sql = "SELECT u.id,u.name,u.email,u.phone,u.role,u.is_active,"
                + "COUNT(r.id) reservation_count FROM users u "
                + "LEFT JOIN reservations r ON r.user_id=u.id "
                + "GROUP BY u.id ORDER BY u.name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                users.add(new String[]{
                        rs.getString("id"), rs.getString("name"), rs.getString("email"),
                        rs.getString("phone"), rs.getString("role"),
                        rs.getBoolean("is_active") ? "Aktif" : "Tidak Aktif",
                        rs.getString("reservation_count")
                });
            }
        }
        return users;
    }

    public void setUserActive(long id, boolean active) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("UPDATE users SET is_active=? WHERE id=?")) {
            statement.setBoolean(1, active);
            statement.setLong(2, id);
            statement.executeUpdate();
        }
    }
    public User authenticate(String email, String password) throws SQLException {
        String sql = "SELECT id, name, email, phone, password_hash, role, is_active " +
                     "FROM users WHERE email = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                if (!rs.getBoolean("is_active")
                        || !BCrypt.checkpw(password, rs.getString("password_hash"))) {
                    return null;
                }
                String role = rs.getString("role");
                if ("ADMIN".equals(role)) {
                    return new Admin(rs.getLong("id"), rs.getString("name"),
                            rs.getString("email"), rs.getString("phone"), true);
                }
                return new Customer(rs.getLong("id"), rs.getString("name"),
                        rs.getString("email"), rs.getString("phone"), true);
            }
        }
    }

    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void registerCustomer(String name, String email, String phone, String password)
            throws SQLException {
        String sql = "INSERT INTO users(name, email, phone, password_hash, role, is_active) " +
                     "VALUES (?, ?, ?, ?, 'CUSTOMER', TRUE)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, email.trim().toLowerCase());
            statement.setString(3, phone);
            statement.setString(4, BCrypt.hashpw(password, BCrypt.gensalt(12)));
            statement.executeUpdate();
        }
    }
}
