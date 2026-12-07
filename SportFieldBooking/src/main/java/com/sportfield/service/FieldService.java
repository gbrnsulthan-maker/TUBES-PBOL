package com.sportfield.service;

import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.repository.*;

import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

public final class FieldService {
    private final Database db;
    private final FieldRepository fields = new FieldRepository();
    private final ReservationRepository reservations = new ReservationRepository();
    private final ScheduleRepository schedules = new ScheduleRepository();
    private final CategoryRepository categories = new CategoryRepository();

    public FieldService(Database db) {
        this.db = db;
    }

    public List<SportField> list() {
        return db.read(fields::findAll);
    }

    public SportField save(User admin, SportField input) {
        AuthService.requireAdmin(admin);
        String photo = importPhoto(input.photoPath());
        SportField draft =
                new SportField(
                        input.id() == null || input.id().isBlank() ? null : input.id().trim(),
                        input.name(),
                        input.type(),
                        input.hourlyRate(),
                        input.opening(),
                        input.closing(),
                        input.active(),
                        input.description(),
                        photo,
                        input.location(),
                        input.facilities(),
                        input.surface());
        return db.transaction(c -> {
            if (!categories.active(c, draft.type().name()) && draft.active()) {
                throw new IllegalArgumentException("Kategori tidak aktif.");
            }
            for (SportField other : fields.findAll(c)) {
                if ((draft.id() == null || !other.id().equals(draft.id()))
                        && other.name().equalsIgnoreCase(draft.name())) {
                    throw new IllegalArgumentException("Nama lapangan sudah digunakan.");
                }
            }
            if (draft.id() != null && reservations.hasFutureOutside(c, draft)) {
                throw new IllegalArgumentException(
                        "Jadwal baru memotong reservasi aktif. Selesaikan reservasi tersebut dahulu.");
            }
            SportField saved = fields.save(c, draft);
            schedules.syncDefaultHours(c, saved.id(), draft.opening(), draft.closing());
            return fields.find(c, saved.id());
        });
    }

    public void deactivate(User admin, String id) {
        AuthService.requireAdmin(admin);
        db.transaction(c -> {
            SportField f = fields.find(c, id);
            if (f == null) throw new IllegalArgumentException("Lapangan tidak ditemukan.");
            fields.save(
                    c,
                    new SportField(
                            f.id(),
                            f.name(),
                            f.type(),
                            f.hourlyRate(),
                            f.opening(),
                            f.closing(),
                            false,
                            f.description(),
                            f.photoPath(),
                            f.location(),
                            f.facilities(),
                            f.surface()));
            return null;
        });
    }

    private String importPhoto(String source) {
        if (source == null || source.isBlank()) return "";
        if (source.startsWith("classpath:")) {
            String res = source.substring("classpath:".length());
            if (FieldService.class.getResource(res) == null)
                throw new IllegalArgumentException("Foto bawaan tidak ditemukan.");
            return source;
        }
        Path path = Path.of(source);
        if (!path.isAbsolute()) {
            if (!path.normalize().startsWith("photos")
                    || !Files.isRegularFile(db.directory().resolve(path)))
                throw new IllegalArgumentException("Foto tersimpan tidak ditemukan.");
            return path.toString().replace('\\', '/');
        }
        try {
            if (Files.size(path) > 2 * 1024 * 1024)
                throw new IllegalArgumentException("Foto maksimal 2 MB.");
            var image = javax.imageio.ImageIO.read(path.toFile());
            if (image == null) throw new IllegalArgumentException("File bukan gambar yang valid.");
            String relative = "photos/" + UUID.randomUUID() + ".png";
            Files.createDirectories(db.directory().resolve("photos"));
            javax.imageio.ImageIO.write(image, "png", db.directory().resolve(relative).toFile());
            return relative;
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException("Foto tidak dapat disalin.", e);
        }
    }

    /**
     * Mengisi 4 lapangan contoh HANYA jika tabel fields benar-benar kosong (misalnya untuk
     * database test baru). Tidak pernah menghapus, mengubah, atau menimpa data existing pada
     * database sportfield_booking (32 lapangan & 16 kategori tetap utuh).
     */
    public void seedFields() {
        db.transaction(c -> {
            if (!fields.findAll(c).isEmpty()) {
                return null;
            }
            fields.save(
                    c,
                    seed(
                            "Lapangan Badminton A",
                            SportField.SportType.BADMINTON,
                            75000,
                            "Indoor, lantai vinyl",
                            "classpath:/images/badminton.jpg"));
            fields.save(
                    c,
                    seed(
                            "Lapangan Futsal B",
                            SportField.SportType.FUTSAL,
                            120000,
                            "Ukuran 25x15m",
                            "classpath:/images/futsal.jpg"));
            fields.save(
                    c,
                    seed(
                            "Lapangan Basketball C",
                            SportField.SportType.BASKETBALL,
                            100000,
                            "Full court",
                            "classpath:/images/basketball.jpg"));
            fields.save(
                    c,
                    seed(
                            "Lapangan Tennis D",
                            SportField.SportType.TENNIS,
                            90000,
                            "Hard court",
                            "classpath:/images/tennis.jpg"));
            return null;
        });
    }

    private SportField seed(
            String name,
            SportField.SportType type,
            long rate,
            String description,
            String photoPath) {
        return new SportField(
                null,
                name,
                type,
                rate,
                LocalTime.of(8, 0),
                LocalTime.of(22, 0),
                true,
                description,
                photoPath);
    }

    public List<Category> categories() {
        return db.read(categories::list);
    }

    public void saveCategory(User admin, String oldName, String name, boolean active) {
        AuthService.requireAdmin(admin);
        String clean = name == null ? "" : name.trim();
        if (clean.length() < 2 || clean.length() > 80) {
            throw new IllegalArgumentException("Nama kategori harus 2–80 karakter.");
        }
        db.transaction(c -> {
            categories.save(c, oldName, clean, active);
            return null;
        });
    }

    public List<OpeningHours> schedule(String fieldId) {
        return db.read(c -> {
            SportField f = fields.find(c, fieldId);
            if (f == null) throw new IllegalArgumentException("Lapangan tidak ditemukan.");
            return schedules.list(c, f);
        });
    }

    public Map<String, List<OpeningHours>> allSchedules(List<SportField> allFields) {
        return db.read(c -> schedules.listAll(c, allFields));
    }

    public void saveSchedule(User admin, String fieldId, List<OpeningHours> hours) {
        AuthService.requireAdmin(admin);
        if (hours.size() != 7 || hours.stream().map(OpeningHours::weekday).distinct().count() != 7) {
            throw new IllegalArgumentException("Jadwal harus mencakup tujuh hari.");
        }
        db.transaction(c -> {
            fields.lockForUpdate(c, fieldId);
            if (fields.find(c, fieldId) == null) {
                throw new IllegalArgumentException("Lapangan tidak ditemukan.");
            }
            for (Reservation r : reservations.findAll(c, null)) {
                if (!r.fieldId().equals(fieldId)
                        || r.cancelled()
                        || !r.date().atTime(r.end()).isAfter(LocalDateTime.now())) {
                    continue;
                }
                OpeningHours h = hours.stream()
                        .filter(row -> row.weekday() == r.date().getDayOfWeek().getValue())
                        .findFirst()
                        .orElseThrow();
                if (h.closed() || r.start().isBefore(h.opening()) || r.end().isAfter(h.closing())) {
                    throw new IllegalArgumentException("Jadwal memotong reservasi aktif.");
                }
            }
            for (OpeningHours h : hours) {
                schedules.save(c, fieldId, h);
            }
            return null;
        });
    }
}
