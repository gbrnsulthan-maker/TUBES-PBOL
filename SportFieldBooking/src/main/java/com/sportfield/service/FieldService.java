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
                        photo, input.location(), input.facilities(), input.surface());
        return db.transaction(c -> {
            if (!new CategoryRepository().active(c, f.type().name()) && f.active())
                throw new IllegalArgumentException("Kategori tidak aktif.");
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
                            f.photoPath(), f.location(), f.facilities(), f.surface()));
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
            List<SportField> defaults = defaultFields();
            Map<String, SportField> defaultsById = new HashMap<>();
            for (SportField seed : defaults) defaultsById.put(seed.id(), seed);
            Set<String> existingIds = new HashSet<>();
            Set<String> existingNames = new HashSet<>();
            for (SportField field : existing) {
                existingIds.add(field.id());
                existingNames.add(field.name().toLowerCase(Locale.ROOT));
                SportField seed = defaultsById.get(field.id());
                String photo =
                        field.photoPath().isBlank()
                                ? seed == null ? defaultPhoto(field.type()) : seed.photoPath()
                                : field.photoPath();
                String description =
                        field.description().isBlank() && seed != null
                                ? seed.description()
                                : field.description();
                String location =
                        field.location().isBlank() && seed != null
                                ? seed.location()
                                : field.location();
                String facilities =
                        field.facilities().isBlank() && seed != null
                                ? seed.facilities()
                                : field.facilities();
                String surface =
                        field.surface().isBlank() && seed != null
                                ? seed.surface()
                                : field.surface();
                if (!photo.equals(field.photoPath())
                        || !description.equals(field.description())
                        || !location.equals(field.location())
                        || !facilities.equals(field.facilities())
                        || !surface.equals(field.surface())) {
                    fields.save(
                            c,
                            new SportField(
                                    field.id(),
                                    field.name(),
                                    field.type(),
                                    field.hourlyRate(),
                                    field.opening(),
                                    field.closing(),
                                    field.active(),
                                    description,
                                    photo,
                                    location,
                                    facilities,
                                    surface));
                }
            }
            for (SportField seed : defaults) {
                if (existingIds.contains(seed.id())
                        || existingNames.contains(seed.name().toLowerCase(Locale.ROOT))) {
                    continue;
                }
                fields.save(c, seed);
                existingIds.add(seed.id());
                existingNames.add(seed.name().toLowerCase(Locale.ROOT));
            }
            return null;
        });
    }

    private List<SportField> defaultFields() {
        return List.of(
                seed(
                        "f-001",
                        "Lapangan Badminton A",
                        SportField.SportType.BADMINTON,
                        75000,
                        "Lapangan indoor dengan lantai vinyl dan pencahayaan merata.",
                        "classpath:/images/badminton.jpg",
                        "SportField Center - Area Demo A",
                        "Penyewaan raket, ruang ganti, parkir",
                        "INDOOR"),
                seed(
                        "f-002",
                        "Lapangan Futsal B",
                        SportField.SportType.FUTSAL,
                        120000,
                        "Lapangan futsal sintetis berukuran 25 x 15 meter.",
                        "classpath:/images/futsal.jpg",
                        "SportField Center - Area Demo B",
                        "Bola, rompi, ruang ganti, parkir",
                        "INDOOR"),
                seed(
                        "f-003",
                        "Lapangan Basketball C",
                        SportField.SportType.BASKETBALL,
                        100000,
                        "Lapangan basket indoor ukuran full court.",
                        "classpath:/images/basketball.jpg",
                        "SportField Center - Area Demo C",
                        "Bola basket, tribun, ruang ganti, parkir",
                        "INDOOR"),
                seed(
                        "f-004",
                        "Lapangan Tennis D",
                        SportField.SportType.TENNIS,
                        90000,
                        "Lapangan tenis hard court untuk latihan dan pertandingan.",
                        "classpath:/images/tennis.jpg",
                        "SportField Center - Area Demo D",
                        "Net, bangku pemain, ruang ganti, parkir",
                        "INDOOR"),
                seed(
                        "f-005",
                        "Lapangan Badminton B",
                        SportField.SportType.BADMINTON,
                        80000,
                        "Lapangan indoor dengan lantai vinyl dan pencahayaan merata.",
                        "classpath:/images/badminton.jpg",
                        "SportField Center - Area Demo A",
                        "Ruang ganti, parkir, penyewaan raket",
                        "INDOOR"),
                seed(
                        "f-006",
                        "Lapangan Futsal A",
                        SportField.SportType.FUTSAL,
                        140000,
                        "Lapangan sintetis untuk permainan futsal 5 lawan 5.",
                        "classpath:/images/futsal.jpg",
                        "SportField Center - Area Demo B",
                        "Bola, rompi, ruang ganti, parkir",
                        "OUTDOOR"),
                seed(
                        "f-007",
                        "Lapangan Basketball D",
                        SportField.SportType.BASKETBALL,
                        125000,
                        "Lapangan basket indoor untuk latihan dan pertandingan.",
                        "classpath:/images/basketball.jpg",
                        "SportField Center - Area Demo C",
                        "Tribun, ruang ganti, parkir",
                        "INDOOR"),
                seed(
                        "f-008",
                        "Lapangan Tennis E",
                        SportField.SportType.TENNIS,
                        100000,
                        "Lapangan hard court outdoor dengan area bermain luas.",
                        "classpath:/images/tennis.jpg",
                        "SportField Center - Area Demo D",
                        "Ruang ganti, bangku pemain, parkir",
                        "OUTDOOR"));
    }

    private static String defaultPhoto(SportField.SportType type) {
        return switch (type.name()) {
            case "BADMINTON" -> "classpath:/images/badminton.jpg";
            case "FUTSAL" -> "classpath:/images/futsal.jpg";
            case "BASKETBALL" -> "classpath:/images/basketball.jpg";
            case "TENNIS" -> "classpath:/images/tennis.jpg";
            default -> "";
        };
    }

    private SportField seed(
            String id,
            String name,
            SportField.SportType type,
            long rate,
            String description,
            String photoPath,
            String location,
            String facilities,
            String surface) {
        return new SportField(
                id,
                name,
                type,
                rate,
                LocalTime.of(8, 0),
                LocalTime.of(22, 0),
                true,
                description,
                photoPath,
                location,
                facilities,
                surface);
    }

 public List<Category> categories() {return db.read(c->new CategoryRepository().list(c));}
 public void saveCategory(User admin,String oldName,String name,boolean active) {
  AuthService.requireAdmin(admin);
  String clean=name==null?"":name.trim().toUpperCase(Locale.ROOT);
  if(clean.length()<2||clean.length()>80)throw new IllegalArgumentException("Nama kategori harus 2–80 karakter.");
  db.transaction(c->{new CategoryRepository().save(c,oldName,clean,active);return null;});
 }
 public List<OpeningHours> schedule(String fieldId) {
  return db.read(c->{SportField f=fields.find(c,fieldId);if(f==null)throw new IllegalArgumentException("Lapangan tidak ditemukan.");return new ScheduleRepository().list(c,f);});
 }
 public void saveSchedule(User admin,String fieldId,List<OpeningHours> hours) {
  AuthService.requireAdmin(admin);
  if(hours.size()!=7||hours.stream().map(OpeningHours::weekday).distinct().count()!=7)throw new IllegalArgumentException("Jadwal harus mencakup tujuh hari.");
  db.transaction(c->{
   if(fields.find(c,fieldId)==null)throw new IllegalArgumentException("Lapangan tidak ditemukan.");
   for(Reservation r:reservations.findAll(c,null)) {
    if(!r.fieldId().equals(fieldId)||r.cancelled()||!r.date().atTime(r.end()).isAfter(java.time.LocalDateTime.now()))continue;
    OpeningHours h=hours.stream().filter(row->row.weekday()==r.date().getDayOfWeek().getValue()).findFirst().orElseThrow();
    if(h.closed()||r.start().isBefore(h.opening())||r.end().isAfter(h.closing()))throw new IllegalArgumentException("Jadwal memotong reservasi aktif.");
   }
   ScheduleRepository repo=new ScheduleRepository();for(OpeningHours h:hours)repo.save(c,fieldId,h);return null;
  });
 }

}
