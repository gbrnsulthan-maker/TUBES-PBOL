package com.sportfield.dao;

import com.sportfield.config.DatabaseConnection;
import com.sportfield.model.Field;
import com.sportfield.model.FieldSearchCriteria;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class FieldDao {
    public List<Field> findAllFields() throws SQLException {
        String sql = "SELECT f.id,f.name,s.name sport_type,f.price_per_hour,f.location,"
                + "f.description,f.surface_type,f.status,f.photo_path,"
                + "COALESCE(f.facilities,'') facilities,"
                + "COALESCE((SELECT DATE_FORMAT(MIN(fs.start_time), '%H:%i') "
                + "FROM field_schedules fs WHERE fs.field_id=f.id "
                + "AND fs.schedule_date>=CURDATE() AND fs.status IN ('AVAILABLE','BOOKED')), '') opening_time,"
                + "COALESCE((SELECT DATE_FORMAT(MAX(fs.end_time), '%H:%i') "
                + "FROM field_schedules fs WHERE fs.field_id=f.id "
                + "AND fs.schedule_date>=CURDATE() AND fs.status IN ('AVAILABLE','BOOKED')), '') closing_time "
                + "FROM fields f JOIN sports s ON s.id=f.sport_id ORDER BY f.name";
        List<Field> fields = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                Field field = new Field();
                field.setId(rs.getLong("id"));
                field.setName(rs.getString("name"));
                field.setSportType(rs.getString("sport_type"));
                field.setPricePerHour(rs.getDouble("price_per_hour"));
                field.setLocation(rs.getString("location"));
                field.setDescription(rs.getString("description"));
                field.setSurfaceType(rs.getString("surface_type"));
                field.setActive("ACTIVE".equalsIgnoreCase(rs.getString("status")));
                field.setStatus(rs.getString("status"));
                field.setPhotoPath(rs.getString("photo_path"));
                field.setFacilities(rs.getString("facilities"));
                field.setOpeningTime(rs.getString("opening_time"));
                field.setClosingTime(rs.getString("closing_time"));
                fields.add(field);
            }
        }
        return fields;
    }
    public long createField(String name, String sport, double price, String location,
                            String description, String surface, String facilities,
                            String photoPath, String status) throws SQLException {
        String insertSport = "INSERT INTO sports(name, is_active) VALUES (?, TRUE) "
                + "ON DUPLICATE KEY UPDATE is_active=TRUE";
        String sportIdSql = "SELECT id FROM sports WHERE LOWER(name)=LOWER(?)";
        String insertField = "INSERT INTO fields(name,sport_id,description,location,"
                + "surface_type,price_per_hour,status,photo_path,facilities) "
                + "VALUES(?,?,?,?,?,?,?,?,?)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement sportStatement = connection.prepareStatement(insertSport);
                 PreparedStatement sportId = connection.prepareStatement(sportIdSql);
                 PreparedStatement field = connection.prepareStatement(
                         insertField, PreparedStatement.RETURN_GENERATED_KEYS)) {
                sportStatement.setString(1, sport);
                sportStatement.executeUpdate();
                sportId.setString(1, sport);
                long id;
                try (ResultSet rs = sportId.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Kategori olahraga gagal dibuat.");
                    id = rs.getLong("id");
                }
                field.setString(1, name);
                field.setLong(2, id);
                field.setString(3, description);
                field.setString(4, location);
                field.setString(5, surface);
                field.setDouble(6, price);
                field.setString(7, status);
                field.setString(8, photoPath);
                field.setString(9, facilities);
                field.executeUpdate();
                try (ResultSet keys = field.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("ID lapangan tidak diperoleh.");
                    connection.commit();
                    return keys.getLong(1);
                }
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void updateField(long id, String name, String sport, double price,
                            String location, String description, String surface,
                            String facilities, String photoPath, String status)
            throws SQLException {
        String insertSport = "INSERT INTO sports(name,is_active) VALUES(?,TRUE) "
                + "ON DUPLICATE KEY UPDATE is_active=TRUE";
        String sportIdSql = "SELECT id FROM sports WHERE LOWER(name)=LOWER(?)";
        String sql = "UPDATE fields SET name=?,sport_id=?,description=?,location=?,"
                + "surface_type=?,price_per_hour=?,status=?,photo_path=?,facilities=? WHERE id=?";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement sportStatement = connection.prepareStatement(insertSport);
                 PreparedStatement sportId = connection.prepareStatement(sportIdSql);
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                sportStatement.setString(1, sport);
                sportStatement.executeUpdate();
                sportId.setString(1, sport);
                long sportIdValue;
                try (ResultSet rs = sportId.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Kategori olahraga tidak ditemukan.");
                    sportIdValue = rs.getLong(1);
                }
                statement.setString(1, name);
                statement.setLong(2, sportIdValue);
                statement.setString(3, description);
                statement.setString(4, location);
                statement.setString(5, surface);
                statement.setDouble(6, price);
                statement.setString(7, status);
                statement.setString(8, photoPath);
                statement.setString(9, facilities);
                statement.setLong(10, id);
                statement.executeUpdate();
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void setFieldStatus(long id, String status) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("UPDATE fields SET status=? WHERE id=?")) {
            statement.setString(1, status);
            statement.setLong(2, id);
            statement.executeUpdate();
        }
    }
    public List<Field> findAllActiveFields() throws SQLException {
        FieldSearchCriteria criteria = new FieldSearchCriteria();
        criteria.setSportCategory("Semua Olahraga");
        criteria.setSortBy("Nama A-Z");
        return searchFields(criteria);
    }

    public List<Field> searchFields(String keyword) throws SQLException {
        FieldSearchCriteria criteria = new FieldSearchCriteria();
        criteria.setKeyword(keyword);
        criteria.setSportCategory("Semua Olahraga");
        criteria.setSortBy("Nama A-Z");
        return searchFields(criteria);
    }

    public Field findById(long id) throws SQLException {
        String sql = "SELECT f.id, f.name, s.name AS sport_type, f.price_per_hour, "
                + "f.location, f.description, f.surface_type, f.status, f.photo_path, "
                + "COALESCE(f.facilities, '') AS facilities, "
                + "COALESCE((SELECT DATE_FORMAT(MIN(fs.start_time), '%H:%i') "
                + "FROM field_schedules fs WHERE fs.field_id=f.id "
                + "AND fs.schedule_date>=CURDATE() AND fs.status IN ('AVAILABLE','BOOKED')), '') AS opening_time, "
                + "COALESCE((SELECT DATE_FORMAT(MAX(fs.end_time), '%H:%i') "
                + "FROM field_schedules fs WHERE fs.field_id=f.id "
                + "AND fs.schedule_date>=CURDATE() AND fs.status IN ('AVAILABLE','BOOKED')), '') AS closing_time "
                + "FROM fields f JOIN sports s ON s.id = f.sport_id "
                + "WHERE f.id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) return null;
                Field field = new Field();
                field.setId(rs.getLong("id"));
                field.setName(rs.getString("name"));
                field.setSportType(rs.getString("sport_type"));
                field.setPricePerHour(rs.getDouble("price_per_hour"));
                field.setLocation(rs.getString("location"));
                field.setDescription(rs.getString("description"));
                field.setSurfaceType(rs.getString("surface_type"));
                field.setFacilities(rs.getString("facilities"));
                field.setActive("ACTIVE".equalsIgnoreCase(rs.getString("status")));
                field.setStatus(rs.getString("status"));
                field.setPhotoPath(rs.getString("photo_path"));
                field.setOpeningTime(rs.getString("opening_time"));
                field.setClosingTime(rs.getString("closing_time"));
                return field;
            }
        }
    }
    public List<Field> searchFields(FieldSearchCriteria criteria) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT f.id, f.name, s.name AS sport_type, f.price_per_hour, " +
                "f.location, f.description, f.surface_type, f.status, f.photo_path, " +
                "COALESCE(f.facilities, '') AS facilities " +
                "FROM fields f " +
                "JOIN sports s ON s.id = f.sport_id " +
                "WHERE f.status = 'ACTIVE' AND s.is_active = TRUE ");

        List<Object> parameters = new ArrayList<>();
        if (criteria != null && criteria.getKeyword() != null && !criteria.getKeyword().isBlank()) {
            sql.append("AND (LOWER(f.name) LIKE ? OR LOWER(s.name) LIKE ? ")
               .append("OR LOWER(f.location) LIKE ? OR LOWER(f.description) LIKE ?) ");
            String keyword = "%" + criteria.getKeyword().trim().toLowerCase() + "%";
            parameters.add(keyword);
            parameters.add(keyword);
            parameters.add(keyword);
            parameters.add(keyword);
        }
        if (criteria != null && criteria.getSportCategory() != null
                && !criteria.getSportCategory().isBlank()
                && !"Semua Olahraga".equalsIgnoreCase(criteria.getSportCategory())) {
            sql.append("AND LOWER(s.name) = ? ");
            parameters.add(criteria.getSportCategory().trim().toLowerCase());
        }
        if (criteria != null && criteria.getLocation() != null
                && !criteria.getLocation().isBlank()
                && !"Semua Lokasi".equalsIgnoreCase(criteria.getLocation())) {
            sql.append("AND LOWER(f.location) LIKE ? ");
            parameters.add("%" + criteria.getLocation().trim().toLowerCase() + "%");
        }
        if (criteria != null && criteria.getMinPrice() != null) {
            sql.append("AND f.price_per_hour >= ? ");
            parameters.add(criteria.getMinPrice());
        }
        if (criteria != null && criteria.getMaxPrice() != null) {
            sql.append("AND f.price_per_hour <= ? ");
            parameters.add(criteria.getMaxPrice());
        }
        if (criteria != null && criteria.getBookingDate() != null
                && criteria.getStartTime() != null && criteria.getDurationHours() != null) {
            LocalTime endTime = criteria.getStartTime().plusHours(criteria.getDurationHours());
            sql.append("AND EXISTS (SELECT 1 FROM field_schedules fs ")
               .append("WHERE fs.field_id = f.id AND fs.schedule_date = ? ")
               .append("AND fs.status = 'AVAILABLE' AND fs.start_time <= ? AND fs.end_time >= ?) ");
            parameters.add(java.sql.Date.valueOf(criteria.getBookingDate()));
            parameters.add(java.sql.Time.valueOf(criteria.getStartTime()));
            parameters.add(java.sql.Time.valueOf(endTime));
            sql.append("AND NOT EXISTS (SELECT 1 FROM field_schedules fs2 ")
               .append("WHERE fs2.field_id = f.id AND fs2.schedule_date = ? ")
               .append("AND fs2.status IN ('BOOKED','BLOCKED','CLOSED') ")
               .append("AND fs2.start_time < ? AND fs2.end_time > ?) ");
            parameters.add(java.sql.Date.valueOf(criteria.getBookingDate()));
            parameters.add(java.sql.Time.valueOf(endTime));
            parameters.add(java.sql.Time.valueOf(criteria.getStartTime()));
        }

        String sortBy = criteria == null ? "RECOMMENDED" : criteria.getSortBy();
        sql.append(switch (sortBy == null ? "RECOMMENDED" : sortBy) {
            case "Harga Terendah" -> "ORDER BY f.price_per_hour ASC, f.name ASC";
            case "Harga Tertinggi" -> "ORDER BY f.price_per_hour DESC, f.name ASC";
            case "Nama A-Z" -> "ORDER BY f.name ASC";
            default -> "ORDER BY f.status DESC, f.name ASC";
        });

        List<Field> fields = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Field field = new Field();
                    field.setId(rs.getLong("id"));
                    field.setName(rs.getString("name"));
                    field.setSportType(rs.getString("sport_type"));
                    field.setPricePerHour(rs.getDouble("price_per_hour"));
                    field.setLocation(rs.getString("location"));
                    field.setDescription(rs.getString("description"));
                    field.setSurfaceType(rs.getString("surface_type"));
                    field.setFacilities(rs.getString("facilities"));
                    field.setActive("ACTIVE".equalsIgnoreCase(rs.getString("status")));
                    field.setStatus(rs.getString("status"));
                    field.setPhotoPath(rs.getString("photo_path"));
                    fields.add(field);
                }
            }
        }
        return fields;
    }

    public List<String> findSports() throws SQLException {
        return findOptions("SELECT name FROM sports WHERE is_active = TRUE ORDER BY name");
    }

    public List<String[]> findAllSportsWithStatus() throws SQLException {
        List<String[]> result = new ArrayList<>();
        String sql = "SELECT id,name,is_active FROM sports ORDER BY name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add(new String[]{
                        rs.getString("id"),
                        rs.getString("name"),
                        rs.getBoolean("is_active") ? "Aktif" : "Tidak Aktif"
                });
            }
        }
        return result;
    }

    public void createSport(String name) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO sports(name,is_active) VALUES(?,TRUE)")) {
            statement.setString(1, name);
            statement.executeUpdate();
        }
    }

    public void updateSport(long id, String name, boolean active) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE sports SET name=?,is_active=? WHERE id=?")) {
            statement.setString(1, name);
            statement.setBoolean(2, active);
            statement.setLong(3, id);
            statement.executeUpdate();
        }
    }

    public List<String> findLocations() throws SQLException {
        return findOptions("SELECT DISTINCT location FROM fields "
                + "WHERE status = 'ACTIVE' AND location IS NOT NULL AND location <> '' "
                + "ORDER BY location");
    }

    private List<String> findOptions(String sql) throws SQLException {
        List<String> values = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) values.add(rs.getString(1));
        }
        return values;
    }
}
