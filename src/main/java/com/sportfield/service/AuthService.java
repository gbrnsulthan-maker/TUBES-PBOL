package com.sportfield.service;

import com.sportfield.dao.UserDao;
import com.sportfield.model.User;

import java.sql.SQLException;

public class AuthService {
    private final UserDao userDao = new UserDao();

    public java.util.List<String[]> findAllUsers() throws SQLException {
        return userDao.findAllUsers();
    }

    public void setUserActive(long id, boolean active) throws SQLException {
        userDao.setUserActive(id, active);
    }

    public User login(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Email dan password wajib diisi.");
        }
        return userDao.authenticate(email, password);
    }

    public void register(String name, String email, String phone, String password, String confirm)
            throws SQLException {
        if (name == null || name.isBlank() || email == null || email.isBlank()
                || phone == null || phone.isBlank() || password == null || confirm == null) {
            throw new IllegalArgumentException("Semua field wajib diisi.");
        }
        if (!name.matches("[\\p{L} .'-]{2,}")) {
            throw new IllegalArgumentException("Nama harus diisi dengan minimal 2 karakter.");
        }
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new IllegalArgumentException("Format email tidak valid.");
        }
        if (!phone.matches("^(\\+62|62|0)8[0-9]{8,11}$")) {
            throw new IllegalArgumentException("Nomor HP tidak valid.");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Password minimal 6 karakter.");
        }
        if (!password.equals(confirm)) {
            throw new IllegalArgumentException("Password dan konfirmasi tidak cocok.");
        }
        if (userDao.emailExists(email)) {
            throw new IllegalArgumentException("Email sudah terdaftar.");
        }
        userDao.registerCustomer(name.trim(), email, phone, password);
    }
}
