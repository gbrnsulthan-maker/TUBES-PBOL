package com.sportfield.service;

import com.sportfield.database.Database;
import com.sportfield.model.User;
import com.sportfield.repository.UserRepository;

import java.util.*;

public final class AuthService {
    private final Database db;
    private final UserRepository users = new UserRepository();

    public AuthService(Database db) {
        this.db = db;
    }

    public User login(String email, String password) {
        var credentials = db.read(c -> users.findByEmail(c, email.trim()));
        if (credentials == null || !credentials.user().active() || !PasswordHasher.verify(password, credentials.passwordHash()))
            throw new IllegalArgumentException("Email atau password salah.");
        return credentials.user();
    }

    public User register(String name, String email, String phone, String password, String confirm) {
        name = validateName(name);
        email = email.trim().toLowerCase(Locale.ROOT);
        phone = validatePhone(phone);
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$"))
            throw new IllegalArgumentException("Format email tidak valid.");
        validateNewPassword(password, confirm);
        User user = new User(UUID.randomUUID().toString(), name, email, phone, User.Role.CUSTOMER);
        String hash = PasswordHasher.hash(password);
        return db.transaction(c -> {
            if (users.findByEmail(c, user.email()) != null)
                throw new IllegalArgumentException("Email sudah terdaftar.");
            users.insert(c, user, hash);
            return user;
        });
    }

    public User updateProfile(User currentUser, String name, String phone) {
        if (currentUser == null) throw new IllegalArgumentException("Silakan login terlebih dahulu.");
        String cleanName = validateName(name);
        String cleanPhone = currentUser.isAdmin() && phone.trim().isEmpty() ? "" : validatePhone(phone);
        return db.transaction(c -> {
            var existing = users.findById(c, currentUser.id());
            if (existing == null || !existing.user().active()) throw new IllegalArgumentException("Akun tidak aktif atau tidak ditemukan.");
            users.updateProfile(c, currentUser.id(), cleanName, cleanPhone);
            return users.findById(c, currentUser.id()).user();
        });
    }

    public void changePassword(
            User currentUser, String oldPassword, String newPassword, String confirm) {
        if (currentUser == null) throw new IllegalArgumentException("Silakan login terlebih dahulu.");
        validateNewPassword(newPassword, confirm);
        String newHash = PasswordHasher.hash(newPassword);
        db.transaction(c -> {
            var existing = users.findById(c, currentUser.id());
            if (existing == null || !existing.user().active()
                    || !PasswordHasher.verify(oldPassword, existing.passwordHash()))
                throw new IllegalArgumentException("Password lama tidak sesuai.");
            users.updatePassword(c, currentUser.id(), newHash);
            return null;
        });
    }

    public List<User> searchCustomers(User admin, String query) {
        requireAdmin(admin);
        return db.read(c -> users.findCustomers(c, query).stream().filter(User::active).toList());
    }

    private static String validateName(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.length() < 2 || !clean.matches("[\\p{L} .'-]+"))
            throw new IllegalArgumentException("Nama minimal 2 karakter dan hanya huruf.");
        return clean;
    }

    private static String validatePhone(String phone) {
        String clean = phone == null ? "" : phone.trim();
        if (!clean.matches("^(\\+62|62|0)8[0-9]{8,11}$"))
            throw new IllegalArgumentException("Nomor HP tidak valid.");
        return clean;
    }

    private static void validateNewPassword(String password, String confirm) {
        if (password == null || password.length() < 6 || !password.equals(confirm))
            throw new IllegalArgumentException(
                    "Password minimal 6 karakter dan konfirmasi harus sama.");
    }

    public void createInitialAdmin() {
        if (db.read(c -> users.findByEmail(c, "admin@sportfield.com")) != null) return;
        String hash = PasswordHasher.hash("admin123");
        db.transaction(c -> {
            if (users.findByEmail(c, "admin@sportfield.com") == null)
                users.insert(
                        c,
                        new User(
                                "admin",
                                "Admin Utama",
                                "admin@sportfield.com",
                                "",
                                User.Role.ADMIN),
                        hash);
            return null;
        });
    }

    public static void requireAdmin(User user) {
        if (user == null || !user.isAdmin())
            throw new IllegalArgumentException("Aksi ini khusus admin.");
    }

 public List<User> listUsers(User admin) { requireAdmin(admin); return db.read(users::findAll); }
 public void setUserActive(User admin,String id,boolean active) {
  requireAdmin(admin);db.transaction(c->{users.setActive(c,id,active);return null;});
 }

}
