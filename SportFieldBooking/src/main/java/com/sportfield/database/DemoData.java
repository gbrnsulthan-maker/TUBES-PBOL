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
        List<SportField> demoFields = createDemoFields();
        List<User> demoCustomers = createDemoCustomers();

        db.transaction(c -> {
            for (SportField f : demoFields) {
                if (fieldRepo.find(c, f.id()) == null) fieldRepo.save(c, f);
            }
            for (User u : demoCustomers) {
                if (userRepo.findByEmail(c, u.email()) == null) userRepo.insert(c, u, customerHash);
            }
            if (!resRepo.findAll(c, null).isEmpty()) return null;

            Random rng = new Random(42);
            LocalDate today = LocalDate.now();
            int seq = 1;
            for (int dayOffset = -24; dayOffset <= 6; dayOffset++) {
                LocalDate date = today.plusDays(dayOffset);
                int perDay = dayOffset <= 0 ? 3 + rng.nextInt(2) : 2 + rng.nextInt(2);
                for (int k = 0; k < perDay; k++) {
                    SportField f = demoFields.get((seq + k) % demoFields.size());
                    User u = demoCustomers.get((seq * 3 + k) % demoCustomers.size());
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
                    String id = String.format("RSV-DEMO-%03d", seq++);
                    resRepo.insert(
                            c,
                            new Reservation(
                                    id,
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
                field("f-001", "Lapangan Badminton A", SportField.SportType.BADMINTON, 75000, 8, 22, "Indoor, lantai vinyl, 2 net standar BWF", "classpath:/images/badminton.jpg"),
                field("f-002", "Lapangan Futsal B", SportField.SportType.FUTSAL, 120000, 8, 22, "Ukuran 25x15m, rumput sintetis & lampu LED", "classpath:/images/futsal.jpg"),
                field("f-003", "Lapangan Basketball C", SportField.SportType.BASKETBALL, 100000, 8, 22, "Full court indoor, lantai kayu parket", "classpath:/images/basketball.jpg"),
                field("f-004", "Lapangan Tennis D", SportField.SportType.TENNIS, 90000, 7, 21, "Hard court outdoor dengan pencahayaan malam", "classpath:/images/tennis.jpg"),
                field("f-005", "Lapangan Badminton E", SportField.SportType.BADMINTON, 80000, 8, 22, "Indoor VIP, karpet hijau anti-slip", "classpath:/images/badminton.jpg"),
                field("f-006", "Lapangan Futsal F", SportField.SportType.FUTSAL, 140000, 8, 23, "Lapangan interlock premium, tribun penonton", "classpath:/images/futsal.jpg"),
                field("f-007", "Lapangan Basketball G", SportField.SportType.BASKETBALL, 110000, 8, 22, "Ring akrilik tempered, papan skor digital", "classpath:/images/basketball.jpg"),
                field("f-008", "Lapangan Tennis H", SportField.SportType.TENNIS, 95000, 6, 21, "Lapangan hard court dengan area tunggu teduh", "classpath:/images/tennis.jpg"),
                field("f-009", "Lapangan Badminton I", SportField.SportType.BADMINTON, 70000, 8, 22, "Indoor reguler, sirkulasi udara baik", "classpath:/images/badminton.jpg"),
                field("f-010", "Lapangan Futsal J", SportField.SportType.FUTSAL, 130000, 8, 22, "Rumput sintetis generasi baru, ruang ganti", "classpath:/images/futsal.jpg"));
    }

    private static SportField field(
            String id,
            String name,
            SportField.SportType type,
            long rate,
            int open,
            int close,
            String desc,
            String photo) {
        return new SportField(
                id,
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
                            "demo-user-" + (i + 1),
                            names[i],
                            "customer" + (i + 1) + "@demo.com",
                            String.format("08123456%04d", 1000 + i),
                            User.Role.CUSTOMER));
        }
        return list;
    }
}
