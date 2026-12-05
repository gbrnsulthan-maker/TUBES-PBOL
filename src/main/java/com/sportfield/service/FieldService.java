package com.sportfield.service;

import com.sportfield.dao.FieldDao;
import com.sportfield.model.Field;
import com.sportfield.model.FieldSearchCriteria;

import java.sql.SQLException;
import java.util.List;

public class FieldService {
    private final FieldDao fieldDao = new FieldDao();

    public List<Field> searchFields(FieldSearchCriteria criteria) throws SQLException {
        if (criteria == null) criteria = new FieldSearchCriteria();
        if (criteria.getMinPrice() != null && criteria.getMaxPrice() != null
                && criteria.getMinPrice() > criteria.getMaxPrice()) {
            throw new IllegalArgumentException("Harga minimum tidak boleh lebih besar dari harga maksimum.");
        }
        if (criteria.getBookingDate() != null
                && criteria.getBookingDate().isBefore(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("Tanggal bermain tidak boleh sudah lewat.");
        }
        if ((criteria.getStartTime() == null) != (criteria.getDurationHours() == null)) {
            throw new IllegalArgumentException("Pilih jam mulai dan durasi secara bersamaan.");
        }
        if (criteria.getDurationHours() != null
                && (criteria.getDurationHours() < 1 || criteria.getDurationHours() > 4)) {
            throw new IllegalArgumentException("Durasi harus antara 1 sampai 4 jam.");
        }
        return fieldDao.searchFields(criteria);
    }

    public List<String> getSports() throws SQLException {
        return fieldDao.findSports();
    }

    public List<String> getLocations() throws SQLException {
        return fieldDao.findLocations();
    }

    public Field findById(long id) throws SQLException {
        return fieldDao.findById(id);
    }

    public java.util.List<Field> findAllActiveFields() throws SQLException {
        return fieldDao.findAllActiveFields();
    }

    public java.util.List<Field> searchFields(String keyword) throws SQLException {
        return fieldDao.searchFields(keyword);
    }

    public long createField(String name, String sport, double price, String location,
                            String description, String surface, String facilities,
                            String photoPath, String status) throws SQLException {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama lapangan wajib diisi.");
        if (sport == null || sport.isBlank()) throw new IllegalArgumentException("Kategori olahraga wajib dipilih.");
        if (price <= 0) throw new IllegalArgumentException("Harga harus lebih besar dari nol.");
        return fieldDao.createField(name.trim(), sport.trim(), price,
                location == null ? "" : location.trim(),
                description == null ? "" : description.trim(),
                surface == null ? "INDOOR" : surface,
                facilities == null ? "" : facilities,
                photoPath == null ? "" : photoPath,
                "Tidak Tersedia".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE");
    }

    public void updateField(long id, String name, String sport, double price,
                            String location, String description, String surface,
                            String facilities, String photoPath, String status) throws SQLException {
        fieldDao.updateField(id, name, sport, price,
                location, description, surface, facilities, photoPath,
                "Tidak Tersedia".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE");
    }

    public void setFieldStatus(long id, boolean active) throws SQLException {
        fieldDao.setFieldStatus(id, active ? "ACTIVE" : "INACTIVE");
    }

    public java.util.List<String[]> getAllSportsWithStatus() throws SQLException {
        return fieldDao.findAllSportsWithStatus();
    }

    public java.util.List<Field> findAllFields() throws SQLException {
        return fieldDao.findAllFields();
    }

    public void createSport(String name) throws SQLException {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama kategori wajib diisi.");
        fieldDao.createSport(name.trim());
    }

    public void updateSport(long id, String name, boolean active) throws SQLException {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama kategori wajib diisi.");
        fieldDao.updateSport(id, name.trim(), active);
    }
}
