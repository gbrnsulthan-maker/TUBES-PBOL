package com.sportfield.repository;

import com.sportfield.model.SportField;

import java.sql.*;
import java.time.LocalTime;
import java.util.*;

public final class FieldRepository {
    private SportField map(ResultSet r) throws SQLException {
        return new SportField(
                r.getString("id"),
                r.getString("name"),
                SportField.SportType.valueOf(r.getString("type")),
                r.getLong("hourly_rate"),
                LocalTime.parse(r.getString("opening")),
                LocalTime.parse(r.getString("closing")),
                r.getBoolean("active"),
                r.getString("description"),
                r.getString("photo_path"));
    }

    public List<SportField> findAll(Connection c) throws SQLException {
        List<SportField> result = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM fields ORDER BY name");
                ResultSet r = p.executeQuery()) {
            while (r.next()) result.add(map(r));
        }
        return List.copyOf(result);
    }

    public SportField find(Connection c, String id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM fields WHERE id=?")) {
            p.setString(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    public void save(Connection c, SportField f) throws SQLException {
        try (PreparedStatement p =
                c.prepareStatement(
                        """
                        INSERT INTO fields VALUES (?,?,?,?,?,?,?,?,?)
                        ON CONFLICT(id) DO UPDATE SET name=excluded.name,type=excluded.type,hourly_rate=excluded.hourly_rate,
                            opening=excluded.opening,closing=excluded.closing,active=excluded.active,
                            description=excluded.description,photo_path=excluded.photo_path
                        """)) {
            p.setString(1, f.id());
            p.setString(2, f.name());
            p.setString(3, f.type().name());
            p.setLong(4, f.hourlyRate());
            p.setString(5, f.opening().toString());
            p.setString(6, f.closing().toString());
            p.setBoolean(7, f.active());
            p.setString(8, f.description());
            p.setString(9, f.photoPath());
            p.executeUpdate();
        }
    }
}
