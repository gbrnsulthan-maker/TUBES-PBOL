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
                r.getString("photo_path"), r.getString("location"), r.getString("facilities"), r.getString("surface"));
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
                        INSERT INTO fields VALUES (?,?,?,?,?,?,?,?,?,?,?,?)
                        ON DUPLICATE KEY UPDATE name=VALUES(name),type=VALUES(type),hourly_rate=VALUES(hourly_rate),
                            opening=VALUES(opening),closing=VALUES(closing),active=VALUES(active),
                            description=VALUES(description),photo_path=VALUES(photo_path),
                            location=VALUES(location),facilities=VALUES(facilities),surface=VALUES(surface)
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
            p.setString(10, f.location()); p.setString(11, f.facilities()); p.setString(12, f.surface());
            p.executeUpdate();
        }
    }
}
