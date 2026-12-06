package com.sportfield.service;

import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.repository.*;

import java.nio.file.*;
import java.time.LocalTime;
import java.util.*;

public final class FieldService {
    private final Database db;
    private final FieldRepository fields = new FieldRepository();
    private final ReservationRepository reservations = new ReservationRepository();

    public FieldService(Database db) {
        this.db = db;
    }

    public List<SportField> list() {
        return db.read(fields::findAll);
    }

    public SportField save(User admin, SportField input) {
        AuthService.requireAdmin(admin);
        String photo = importPhoto(input.photoPath());
        SportField f =
                new SportField(
                        input.id() == null || input.id().isBlank()
                                ? UUID.randomUUID().toString()
                                : input.id(),
                        input.name(),
                        input.type(),
                        input.hourlyRate(),
                        input.opening(),
                        input.closing(),
                        input.active(),
                        input.description(),
                        photo);
        return db.transaction(c -> {
            for (SportField other : fields.findAll(c)) {
                if (!other.id().equals(f.id()) && other.name().equalsIgnoreCase(f.name()))
                    throw new IllegalArgumentException("Nama lapangan sudah digunakan.");
            }
            if (reservations.hasFutureOutside(c, f))
                throw new IllegalArgumentException(
                        "Jadwal baru memotong reservasi aktif. Selesaikan reservasi tersebut"
                            + " dahulu.");
            fields.save(c, f);
            return f;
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
                            f.photoPath()));
            return null;
        });
    }

    private String importPhoto(String source) {
        if (source.isBlank()) return "";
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

    public void seedFields() {
        db.transaction(c -> {
            List<SportField> existing = fields.findAll(c);
            if (!existing.isEmpty()) {
                for (SportField f : existing) {
                    if (f.photoPath().isBlank()) {
                        fields.save(
                                c,
                                new SportField(
                                        f.id(),
                                        f.name(),
                                        f.type(),
                                        f.hourlyRate(),
                                        f.opening(),
                                        f.closing(),
                                        f.active(),
                                        f.description(),
                                        defaultPhoto(f.type())));
                    }
                }
                return null;
            }
            fields.save(
                    c,
                    seed(
                            "f-001",
                            "Lapangan Badminton A",
                            SportField.SportType.BADMINTON,
                            75000,
                            "Indoor, lantai vinyl",
                            "classpath:/images/badminton.jpg"));
            fields.save(
                    c,
                    seed(
                            "f-002",
                            "Lapangan Futsal B",
                            SportField.SportType.FUTSAL,
                            120000,
                            "Ukuran 25x15m",
                            "classpath:/images/futsal.jpg"));
            fields.save(
                    c,
                    seed(
                            "f-003",
                            "Lapangan Basketball C",
                            SportField.SportType.BASKETBALL,
                            100000,
                            "Full court",
                            "classpath:/images/basketball.jpg"));
            fields.save(
                    c,
                    seed(
                            "f-004",
                            "Lapangan Tennis D",
                            SportField.SportType.TENNIS,
                            90000,
                            "Hard court",
                            "classpath:/images/tennis.jpg"));
            return null;
        });
    }

    private static String defaultPhoto(SportField.SportType type) {
        return switch (type) {
            case BADMINTON -> "classpath:/images/badminton.jpg";
            case FUTSAL -> "classpath:/images/futsal.jpg";
            case BASKETBALL -> "classpath:/images/basketball.jpg";
            case TENNIS -> "classpath:/images/tennis.jpg";
        };
    }

    private SportField seed(
            String id,
            String name,
            SportField.SportType type,
            long rate,
            String description,
            String photoPath) {
        return new SportField(
                id,
                name,
                type,
                rate,
                LocalTime.of(8, 0),
                LocalTime.of(22, 0),
                true,
                description,
                photoPath);
    }
}
