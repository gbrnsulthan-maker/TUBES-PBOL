package com.sportfield.database;

import com.sportfield.model.*;
import com.sportfield.repository.*;
import com.sportfield.service.PasswordHasher;

import java.time.*;
import java.util.*;

/**
 * Data demonstrasi fiktif untuk mode demo interaktif (-Dsportfield.demo=true). Tidak pernah
 * menimpa database pengguna atau dicampur dengan automated test.
 */
public final class DemoData {
    private DemoData() {}

    public static void seedIfEmpty(Database db) {
        FieldRepository fieldRepo = new FieldRepository();
        UserRepository userRepo = new UserRepository();
        ReservationRepository resRepo = new ReservationRepository();

        boolean needsSeed =
                db.read(c -> fieldRepo.findAll(c).size() <= 4 && userRepo.findCustomers(c, "").isEmpty());
        if (!needsSeed) return;

        String customerHash = PasswordHasher.hash("demo123");
        List<SportField> demoFieldTemplates = createDemoFields();
        List<User> demoCustomerTemplates = createDemoCustomers();

        db.transaction(c -> {
            List<SportField> existingFields = fieldRepo.findAll(c);
            List<SportField> savedFields = new ArrayList<>(existingFields);
            for (SportField f : demoFieldTemplates) {
                boolean exists = existingFields.stream().anyMatch(e -> e.name().equalsIgnoreCase(f.name()));
                if (!exists) {
                    savedFields.add(fieldRepo.save(c, f));
                }
            }
            List<User> savedCustomers = new ArrayList<>();
            for (User u : demoCustomerTemplates) {
                var found = userRepo.findByEmail(c, u.email());
                if (found == null) {
                    savedCustomers.add(userRepo.insert(c, u, customerHash));
                } else {
                    savedCustomers.add(found.user());
                }
            }
            if (!resRepo.findAll(c, null).isEmpty() || savedFields.isEmpty() || savedCustomers.isEmpty()) {
                return null;
            }

            Random rng = new Random(42);
            LocalDate today = LocalDate.now();
            int seq = 1;
            for (int dayOffset = -24; dayOffset <= 6; dayOffset++) {
                LocalDate date = today.plusDays(dayOffset);
                int perDay = dayOffset <= 0 ? 3 + rng.nextInt(2) : 2 + rng.nextInt(2);
                for (int k = 0; k < perDay; k++) {
                    SportField f = savedFields.get((seq + k) % savedFields.size());
                    User u = savedCustomers.get((seq * 3 + k) % savedCustomers.size());
                    int startHour = 8 + ((k * 3 + Math.abs(dayOffset)) % 10);
                    int duration = 1 + (seq % 3);
                    if (startHour + duration > f.closing().getHour()) duration = 1;
                    LocalTime start = LocalTime.of(startHour, 0);
                    LocalTime end = start.plusHours(duration);

                    boolean overlap =
                            resRepo.forDate(c, f.id(), date).stream()
                                    .anyMatch(r -> start.isBefore(r.end()) && end.isAfter(r.start()));
                    if (overlap) continue;

                    Reservation.Status status;
                    Payment payment;
                    LocalDateTime createdAt =
                            dayOffset <= 0
                                    ? date.atTime(Math.max(6, startHour - 2), 0)
                                    : LocalDateTime.now().minusMinutes(10L + (seq % 15));

                    int roll = seq % 10;
                    if (dayOffset < 0) {
                        if (roll == 8) {
                            status = Reservation.Status.DIBATALKAN;
                            payment = new Payment(PaymentMethod.TUNAI, Payment.Status.DIBATALKAN, null);
                        } else if (roll == 9) {
                            status = Reservation.Status.KEDALUWARSA;
                            payment = new Payment(PaymentMethod.TUNAI, Payment.Status.DIBATALKAN, null);
                        } else {
                            status = Reservation.Status.DIKONFIRMASI;
                            PaymentMethod m =
                                    roll % 2 == 0 ? PaymentMethod.TRANSFER : PaymentMethod.TUNAI;
                            payment = new Payment(m, Payment.Status.LUNAS, createdAt.plusMinutes(5));
                        }
                    } else {
                        if (roll <= 4) {
                            status = Reservation.Status.DIKONFIRMASI;
                            payment =
                                    new Payment(
                                            PaymentMethod.TRANSFER,
                                            Payment.Status.LUNAS,
                                            createdAt.plusMinutes(1));
                        } else if (roll <= 7) {
                            status = Reservation.Status.MENUNGGU_PEMBAYARAN;
                            payment =
                                    new Payment(
                                            PaymentMethod.TUNAI, Payment.Status.BELUM_DIBAYAR, null);
                        } else if (roll == 8) {
                            status = Reservation.Status.DIBATALKAN;
                            payment =
                                    new Payment(
                                            PaymentMethod.TUNAI, Payment.Status.DIBATALKAN, null);
                        } else {
                            status = Reservation.Status.KEDALUWARSA;
                            payment =
                                    new Payment(
                                            PaymentMethod.TUNAI, Payment.Status.DIBATALKAN, null);
                        }
                    }
                    String code = String.format("RSV-DEMO-%03d", seq++);
                    resRepo.insert(
                            c,
                            new Reservation(
                                    code,
                                    u.id(),
                                    u.name(),
                                    f.id(),
                                    f.name(),
                                    date,
                                    start,
                                    end,
                                    f.hourlyRate(),
                                    status,
                                    payment,
                                    createdAt));
                }
            }
            return null;
        });
    }

    private static List<SportField> createDemoFields() {
        return List.of(
                field("Lapangan Badminton A", SportField.SportType.BADMINTON, 75000, 8, 22, "Indoor, lantai vinyl, 2 net standar BWF", "classpath:/images/badminton.jpg"),
                field("Lapangan Futsal B", SportField.SportType.FUTSAL, 120000, 8, 22, "Ukuran 25x15m, rumput sintetis & lampu LED", "classpath:/images/futsal.jpg"),
                field("Lapangan Basketball C", SportField.SportType.BASKETBALL, 100000, 8, 22, "Full court indoor, lantai kayu parket", "classpath:/images/basketball.jpg"),
                field("Lapangan Tennis D", SportField.SportType.TENNIS, 90000, 7, 21, "Hard court outdoor dengan pencahayaan malam", "classpath:/images/tennis.jpg"),
                field("Lapangan Badminton E", SportField.SportType.BADMINTON, 80000, 8, 22, "Indoor VIP, karpet hijau anti-slip", "classpath:/images/badminton.jpg"),
                field("Lapangan Futsal F", SportField.SportType.FUTSAL, 140000, 8, 23, "Lapangan interlock premium, tribun penonton", "classpath:/images/futsal.jpg"),
                field("Lapangan Basketball G", SportField.SportType.BASKETBALL, 110000, 8, 22, "Ring akrilik tempered, papan skor digital", "classpath:/images/basketball.jpg"),
                field("Lapangan Tennis H", SportField.SportType.TENNIS, 95000, 6, 21, "Lapangan hard court dengan area tunggu teduh", "classpath:/images/tennis.jpg"),
                field("Lapangan Badminton I", SportField.SportType.BADMINTON, 70000, 8, 22, "Indoor reguler, sirkulasi udara baik", "classpath:/images/badminton.jpg"),
                field("Lapangan Futsal J", SportField.SportType.FUTSAL, 130000, 8, 22, "Rumput sintetis generasi baru, ruang ganti", "classpath:/images/futsal.jpg"));
    }

    private static SportField field(
            String name,
            SportField.SportType type,
            long rate,
            int open,
            int close,
            String desc,
            String photo) {
        return new SportField(
                null,
                name,
                type,
                rate,
                LocalTime.of(open, 0),
                LocalTime.of(close, 0),
                true,
                desc,
                photo);
    }

    private static List<User> createDemoCustomers() {
        String[] names = {
            "Andi Pratama", "Budi Santoso", "Citra Dewi", "Dimas Wijaya", "Eka Putri",
            "Fajar Nugroho", "Gita Lestari", "Hendra Kusuma", "Intan Permata", "Joko Susilo",
            "Kartika Sari", "Lukman Hakim", "Maya Anggraini", "Naufal Rizky", "Olivia Tan",
            "Putra Mahendra", "Qori Amalia", "Rama Hidayat", "Sinta Wulandari", "Taufik Rahman"
        };
        List<User> list = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            list.add(
                    new User(
                            null,
                            names[i],
                            "customer" + (i + 1) + "@demo.com",
                            String.format("08123456%04d", 1000 + i),
                            User.Role.CUSTOMER));
        }
        return list;
    }
}
