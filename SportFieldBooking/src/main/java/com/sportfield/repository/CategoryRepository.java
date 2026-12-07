package com.sportfield.repository;

import com.sportfield.model.Category;

import java.sql.*;
import java.util.*;

/** Mengelola kategori olahraga langsung dari tabel relasional sports. */
public final class CategoryRepository {

    public List<Category> list(Connection c) throws SQLException {
        List<Category> rows = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement("SELECT id, name, is_active FROM sports ORDER BY name");
                ResultSet r = p.executeQuery()) {
            while (r.next()) {
                rows.add(new Category(r.getString("name"), r.getBoolean("is_active")));
            }
        }
        return List.copyOf(rows);
    }

    public boolean active(Connection c, String name) throws SQLException {
        if (name == null || name.isBlank()) return false;
        try (PreparedStatement p = c.prepareStatement(
                "SELECT is_active FROM sports WHERE LOWER(name) = LOWER(?)")) {
            p.setString(1, name.trim());
            try (ResultSet r = p.executeQuery()) {
                return r.next() && r.getBoolean(1);
            }
        }
    }

    public Long findIdByName(Connection c, String name) throws SQLException {
        if (name == null || name.isBlank()) return null;
        try (PreparedStatement p = c.prepareStatement(
                "SELECT id FROM sports WHERE LOWER(name) = LOWER(?)")) {
            p.setString(1, name.trim());
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getLong(1) : null;
            }
        }
    }

    public long requireIdByName(Connection c, String name) throws SQLException {
        Long id = findIdByName(c, name);
        if (id == null) {
            throw new IllegalArgumentException("Kategori olahraga tidak ditemukan: " + name);
        }
        return id;
    }

    public void save(Connection c, String oldName, String name, boolean active) throws SQLException {
        if (oldName == null || oldName.isBlank()) {
            if (findIdByName(c, name) != null) {
                throw new IllegalArgumentException("Kategori sudah ada: " + name);
            }
            try (PreparedStatement p = c.prepareStatement("INSERT INTO sports(name, is_active) VALUES (?, ?)")) {
                p.setString(1, name.trim());
                p.setBoolean(2, active);
                p.executeUpdate();
            }
        } else {
            Long id = findIdByName(c, oldName);
            if (id == null) {
                throw new IllegalArgumentException("Kategori tidak ditemukan: " + oldName);
            }
            Long conflict = findIdByName(c, name);
            if (conflict != null && !conflict.equals(id)) {
                throw new IllegalArgumentException("Nama kategori sudah digunakan: " + name);
            }
            try (PreparedStatement p = c.prepareStatement("UPDATE sports SET name = ?, is_active = ? WHERE id = ?")) {
                p.setString(1, name.trim());
                p.setBoolean(2, active);
                p.setLong(3, id);
                p.executeUpdate();
            }
        }
    }
}
