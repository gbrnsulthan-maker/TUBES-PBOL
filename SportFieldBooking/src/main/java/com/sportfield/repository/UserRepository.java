package com.sportfield.repository;

import com.sportfield.model.User;

import java.sql.*;
import java.util.*;

public final class UserRepository {
    public record Credentials(User user, String passwordHash) {}

    private Credentials mapCredentials(ResultSet r) throws SQLException {
        return new Credentials(
                new User(
                        r.getString("id"),
                        r.getString("name"),
                        r.getString("email"),
                        r.getString("phone"),
                        User.Role.valueOf(r.getString("role")), r.getBoolean("active")),
                r.getString("password_hash"));
    }

    public Credentials findByEmail(Connection c, String email) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM users WHERE email = ?")) {
            p.setString(1, email);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? mapCredentials(r) : null;
            }
        }
    }

    public Credentials findById(Connection c, String id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM users WHERE id = ?")) {
            p.setString(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? mapCredentials(r) : null;
            }
        }
    }

    public List<User> findCustomers(Connection c, String query) throws SQLException {
        String like = "%" + (query == null ? "" : query.trim().toLowerCase(Locale.ROOT)) + "%";
        List<User> rows = new ArrayList<>();
        try (PreparedStatement p =
                c.prepareStatement(
                        "SELECT * FROM users WHERE role = 'CUSTOMER' AND (LOWER(name) LIKE ? OR"
                                + " LOWER(email) LIKE ? OR LOWER(phone) LIKE ?) ORDER BY name")) {
            p.setString(1, like);
            p.setString(2, like);
            p.setString(3, like);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) rows.add(mapCredentials(r).user());
            }
        }
        return List.copyOf(rows);
    }

    public void insert(Connection c, User user, String hash) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO users(id,name,email,phone,password_hash,role) VALUES (?,?,?,?,?,?)")) {
            p.setString(1, user.id());
            p.setString(2, user.name());
            p.setString(3, user.email());
            p.setString(4, user.phone());
            p.setString(5, hash);
            p.setString(6, user.role().name());
            p.executeUpdate();
        }
    }

    public void updateProfile(Connection c, String id, String name, String phone)
            throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement("UPDATE users SET name = ?, phone = ? WHERE id = ?")) {
            p.setString(1, name);
            p.setString(2, phone);
            p.setString(3, id);
            p.executeUpdate();
        }
    }

    public void updatePassword(Connection c, String id, String hash) throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            p.setString(1, hash);
            p.setString(2, id);
            p.executeUpdate();
        }
    }

 public List<User> findAll(Connection c) throws SQLException {
  List<User> rows=new ArrayList<>();try(var p=c.prepareStatement("SELECT * FROM users ORDER BY name");var r=p.executeQuery()){
   while(r.next())rows.add(mapCredentials(r).user());}return List.copyOf(rows);
 }
 public void setActive(Connection c,String id,boolean active) throws SQLException {
  try(var p=c.prepareStatement("UPDATE users SET active=? WHERE id=? AND role='CUSTOMER'")){p.setBoolean(1,active);p.setString(2,id);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Hanya akun customer yang dapat diubah.");}
 }

}
