package com.sportfield.repository;

import com.sportfield.model.User;

import java.sql.*;
import java.util.*;

/** Mengelola pengguna pada tabel relasional users (BIGINT AUTO_INCREMENT, kolom is_active). */
public final class UserRepository {
    public record Credentials(User user, String passwordHash) {}

    private Credentials mapCredentials(ResultSet r) throws SQLException {
        String phone = r.getString("phone");
        return new Credentials(
                new User(
                        Long.toString(r.getLong("id")),
                        r.getString("name"),
                        r.getString("email"),
                        phone == null ? "" : phone,
                        User.Role.valueOf(r.getString("role")),
                        r.getBoolean("is_active")),
                r.getString("password_hash"));
    }

    private static Long parseId(String id) {
        if (id == null || id.isBlank()) return null;
        try {
            return Long.parseLong(id.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Credentials findByEmail(Connection c, String email) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "SELECT id, name, email, phone, password_hash, role, is_active FROM users WHERE LOWER(email) = LOWER(?)")) {
            p.setString(1, email);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? mapCredentials(r) : null;
            }
        }
    }

    public Credentials findById(Connection c, String id) throws SQLException {
        Long numericId = parseId(id);
        if (numericId == null) return null;
        try (PreparedStatement p = c.prepareStatement(
                "SELECT id, name, email, phone, password_hash, role, is_active FROM users WHERE id = ?")) {
            p.setLong(1, numericId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? mapCredentials(r) : null;
            }
        }
    }

    public List<User> findCustomers(Connection c, String query) throws SQLException {
        String like = "%" + (query == null ? "" : query.trim().toLowerCase(Locale.ROOT)) + "%";
        List<User> rows = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(
                "SELECT id, name, email, phone, password_hash, role, is_active FROM users "
                        + "WHERE role = 'CUSTOMER' AND (LOWER(name) LIKE ? OR LOWER(email) LIKE ? OR LOWER(phone) LIKE ?) "
                        + "ORDER BY name")) {
            p.setString(1, like);
            p.setString(2, like);
            p.setString(3, like);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(mapCredentials(r).user());
            }
        }
        return List.copyOf(rows);
    }

    public User insert(Connection c, User user, String hash) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO users(name, email, phone, password_hash, role, is_active) VALUES (?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, user.name());
            p.setString(2, user.email());
            p.setString(3, user.phone() == null ? "" : user.phone());
            p.setString(4, hash);
            p.setString(5, user.role().name());
            p.setBoolean(6, user.active());
            p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Gagal mendapatkan ID pengguna baru.");
                String generatedId = Long.toString(keys.getLong(1));
                return new User(generatedId, user.name(), user.email(), user.phone(), user.role(), user.active());
            }
        }
    }

    public void updateProfile(Connection c, String id, String name, String phone) throws SQLException {
        Long numericId = parseId(id);
        if (numericId == null) throw new IllegalArgumentException("ID pengguna tidak valid.");
        try (PreparedStatement p = c.prepareStatement("UPDATE users SET name = ?, phone = ? WHERE id = ?")) {
            p.setString(1, name);
            p.setString(2, phone);
            p.setLong(3, numericId);
            p.executeUpdate();
        }
    }

    public void updatePassword(Connection c, String id, String hash) throws SQLException {
        Long numericId = parseId(id);
        if (numericId == null) throw new IllegalArgumentException("ID pengguna tidak valid.");
        try (PreparedStatement p = c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            p.setString(1, hash);
            p.setLong(2, numericId);
            p.executeUpdate();
        }
    }

    public List<User> findAll(Connection c) throws SQLException {
        List<User> rows = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(
                "SELECT id, name, email, phone, password_hash, role, is_active FROM users ORDER BY name");
                ResultSet r = p.executeQuery()) {
            while (r.next()) rows.add(mapCredentials(r).user());
        }
        return List.copyOf(rows);
    }

    public void setActive(Connection c, String id, boolean active) throws SQLException {
        Long numericId = parseId(id);
        if (numericId == null) throw new IllegalArgumentException("Hanya akun customer yang dapat diubah.");
        try (PreparedStatement p = c.prepareStatement(
                "UPDATE users SET is_active = ? WHERE id = ? AND role = 'CUSTOMER'")) {
            p.setBoolean(1, active);
            p.setLong(2, numericId);
            if (p.executeUpdate() != 1) {
                throw new IllegalArgumentException("Hanya akun customer yang dapat diubah.");
            }
        }
    }
}
