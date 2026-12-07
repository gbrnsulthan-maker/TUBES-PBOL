package com.sportfield;

import com.sportfield.database.*;
import com.sportfield.model.*;
import com.sportfield.repository.*;
import com.sportfield.service.*;

import java.nio.file.*;
import java.time.*;
import java.util.List;
import java.util.concurrent.*;

/** Executable tests against isolated MySQL schemas, never the user's database. */
public class IntegrationTest {
    private static int checks;

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checks++;
    }

    private static void rejected(Runnable task, String reason) {
        try {
            task.run();
        } catch (IllegalArgumentException expected) {
            checks++;
            return;
        }
        throw new AssertionError("Not rejected: " + reason);
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            Database reopened = new Database(Path.of(args[0]));
            reopened.initialize();
            AuthService auth = new AuthService(reopened);
            User user = auth.login("alice@example.com", "restart123");
            var history = new BookingService(reopened).list(user);
            check(
                    user.name().equals("Alice Baru")
                            && user.phone().equals("081299998888")
                            && history.size() >= 4
                            && history.stream()
                                    .anyMatch(r -> r.payment().status() == Payment.Status.LUNAS),
                    "Profile, password, and reservation persistence in fresh JVM");
            rejected(() -> auth.login("alice@example.com", "secret123"), "old password after restart");
            System.out.println("PASS: persistence in fresh JVM");
            return;
        }
        Path path = Files.createTempDirectory("sportfield-integration-");
        Database db = TestDatabases.create(path);
        db.initialize();
        AuthService auth = new AuthService(db);
        auth.createInitialAdmin();
        FieldService fields = new FieldService(db);
        fields.seedFields();
        BookingService bookings = new BookingService(db);
        User admin = auth.login("admin@sportfield.com", "admin123");
        List<SportField> seededFields = fields.list();
        check(
                seededFields.size() == 8
                        && seededFields.stream().anyMatch(f -> f.id().equals("f-008")),
                "Default demo courts were not seeded");
        check(
                seededFields.stream()
                        .allMatch(
                                f ->
                                        !f.description().isBlank()
                                                && !f.photoPath().isBlank()
                                                && !f.location().isBlank()
                                                && !f.facilities().isBlank()
                                                && (f.surface().equals("INDOOR")
                                                        || f.surface().equals("OUTDOOR"))),
                "Default demo court details are incomplete");
        fields.seedFields();
        check(fields.list().size() == 8, "Default demo court seeding was not idempotent");
        SportField originalSeed =
                fields.list().stream()
                        .filter(f -> f.id().equals("f-001"))
                        .findFirst()
                        .orElseThrow();
        fields.save(
                admin,
                new SportField(
                        originalSeed.id(),
                        originalSeed.name(),
                        originalSeed.type(),
                        originalSeed.hourlyRate(),
                        originalSeed.opening(),
                        originalSeed.closing(),
                        originalSeed.active(),
                        "",
                        "",
                        "",
                        "",
                        ""));
        fields.seedFields();
        SportField backfilledSeed =
                fields.list().stream()
                        .filter(f -> f.id().equals("f-001"))
                        .findFirst()
                        .orElseThrow();
        check(
                !backfilledSeed.description().isBlank()
                        && !backfilledSeed.photoPath().isBlank()
                        && !backfilledSeed.location().isBlank()
                        && !backfilledSeed.facilities().isBlank()
                        && backfilledSeed.surface().equals("INDOOR"),
                "Existing default court details were not safely backfilled");
        SportField customField =
                new SportField(
                        "custom-seed-test",
                        "Lapangan Kustom",
                        SportField.SportType.FUTSAL,
                        160000,
                        LocalTime.of(7, 0),
                        LocalTime.of(23, 0),
                        true,
                        "Lapangan buatan admin",
                        "",
                        "Bandung",
                        "Parkir",
                        "OUTDOOR");
        fields.save(admin, customField);
        fields.seedFields();
        SportField retainedCustom =
                fields.list().stream()
                        .filter(f -> f.id().equals(customField.id()))
                        .findFirst()
                        .orElseThrow();
        check(
                fields.list().size() == 9
                        && retainedCustom.location().equals("Bandung")
                        && retainedCustom.facilities().equals("Parkir")
                        && retainedCustom.surface().equals("OUTDOOR"),
                "Seeding overwrote an existing custom court or its metadata");
        User alice =
                auth.register(
                        "Alice", "alice@example.com", "081234567890", "secret123", "secret123");
        User bob =
                auth.register("Bobby", "bob@example.com", "081234567891", "secret123", "secret123");
        check(
                auth.login("ALICE@example.com", "secret123").id().equals(alice.id()),
                "Login/case insensitive email");
        rejected(() -> auth.login("alice@example.com", "wrong"), "invalid password");
        rejected(() -> auth.login("@", "secret123"), "invalid email");
        rejected(
                () ->
                        auth.register(
                                "Alice",
                                "alice@example.com",
                                "081234567890",
                                "secret123",
                                "secret123"),
                "duplicate email");
        rejected(() -> auth.register("A", "bad", "1", "123", "321"), "registration validation");
        String hash =
                db.read(c -> new UserRepository().findByEmail(c, alice.email()).passwordHash());
        check(
                !hash.contains("secret123") && PasswordHasher.verify("secret123", hash),
                "Hashed password");
        check(
                !hash.equals(
                        db.read(c ->
                                new UserRepository().findByEmail(c, bob.email()).passwordHash())),
                "Unique salts");
        SportField input =
                new SportField(
                        null,
                        "Test Court",
                        SportField.SportType.FUTSAL,
                        120000,
                        LocalTime.of(6, 0),
                        LocalTime.of(23, 0),
                        true,
                        "Test description",
                        "");
        SportField saved = fields.save(admin, input);
        rejected(() -> fields.save(alice, input), "admin authorization");
        SportField edited =
                fields.save(
                        admin,
                        new SportField(
                                saved.id(),
                                "Edited Court",
                                saved.type(),
                                150000,
                                LocalTime.of(7, 0),
                                LocalTime.of(20, 0),
                                true,
                                saved.description(),
                                ""));
        check(
                new FieldService(new Database(path))
                        .list().stream()
                                .anyMatch(
                                        f -> f.id().equals(saved.id()) && f.hourlyRate() == 150000),
                "Shared field data");
        LocalDate date = LocalDate.now().plusDays(2);
        check(
                bookings.availability(edited.id(), date).slots().length == 13,
                "Admin schedule drives slots");
        BookingRequest request =
                new BookingRequest(edited.id(), date, LocalTime.of(8, 0), 2, 150000);
        Reservation cash = bookings.book(alice, request, PaymentMethod.TUNAI);
        check(
                cash.total() == 300000 && cash.payment().status() == Payment.Status.BELUM_DIBAYAR,
                "Cash and price");
        check(bookings.list(bob).isEmpty(), "Customer isolation");
        rejected(() -> bookings.cancel(bob, cash.id()), "other customer cancellation");
        rejected(
                () -> bookings.changePayment(bob, cash.id(), PaymentMethod.TRANSFER),
                "other customer payment");
        rejected(() -> bookings.book(bob, request, PaymentMethod.TRANSFER), "overlap");
        rejected(
                () ->
                        bookings.book(
                                alice,
                                new BookingRequest(
                                        edited.id(), date, LocalTime.of(6, 0), 1, 150000),
                                PaymentMethod.TUNAI),
                "outside schedule");
        rejected(
                () ->
                        bookings.book(
                                alice,
                                new BookingRequest(
                                        edited.id(), date, LocalTime.of(12, 0), 4, 150000),
                                PaymentMethod.TUNAI),
                "max three hours");
        rejected(
                () ->
                        bookings.book(
                                alice,
                                new BookingRequest(
                                        edited.id(), date, LocalTime.of(12, 0), 1, 120000),
                                PaymentMethod.TUNAI),
                "stale price");
        rejected(
                () ->
                        fields.save(
                                admin,
                                edited.withSchedule(LocalTime.of(9, 0), LocalTime.of(20, 0))),
                "schedule cuts existing reservation");
        check(!bookings.availability(edited.id(), date).slots()[1], "Blocked availability");
        bookings.cancel(alice, cash.id());
        check(!bookings.availability(edited.id(), date).slots()[1], "Cancellation request retains slot");
        bookings.approveCancellation(admin,cash.id());
        check(bookings.availability(edited.id(), date).slots()[1], "Cancellation releases slot");
        Reservation transfer = bookings.book(alice, request, PaymentMethod.TRANSFER);
        check(transfer.payment().status() == Payment.Status.BELUM_DIBAYAR, "Transfer requires approval");
        bookings.verifyPayment(admin,transfer.id(),true,"Verified transfer");
        Reservation later =
                bookings.book(
                        alice,
                        new BookingRequest(edited.id(), date, LocalTime.of(10, 0), 1, 150000),
                        PaymentMethod.TUNAI);
        rejected(() -> bookings.confirmCash(bob, later.id()), "cash confirmation authorization");
        bookings.confirmCash(admin, later.id());
        check(
                bookings.list(alice).stream()
                        .anyMatch(r ->
                                r.id().equals(later.id())
                                        && r.payment().status() == Payment.Status.LUNAS),
                "Admin cash confirmation");
        rejected(() -> bookings.confirmCash(admin, later.id()), "duplicate cash confirmation");
        Reservation changed =
                bookings.book(
                        alice,
                        new BookingRequest(edited.id(), date, LocalTime.of(11, 0), 1, 150000),
                        PaymentMethod.TUNAI);
        check(
                bookings.changePayment(alice, changed.id(), PaymentMethod.TRANSFER)
                                .payment()
                                .status()
                        == Payment.Status.BELUM_DIBAYAR,
                "Change payment waits for approval");
        rejected(() -> bookings.confirmPayment(bob, changed.id()), "payment confirmation authorization");
        bookings.confirmPayment(admin, changed.id());
        check(
                bookings.list(alice).stream()
                        .anyMatch(r ->
                                r.id().equals(changed.id())
                                        && r.status() == Reservation.Status.DIKONFIRMASI
                                        && r.payment().method() == PaymentMethod.TRANSFER
                                        && r.payment().status() == Payment.Status.LUNAS
                                        && r.payment().paidAt() != null),
                "Admin transfer payment confirmation");
        rejected(() -> bookings.confirmPayment(admin, changed.id()), "duplicate transfer confirmation");

        int before = bookings.list(admin).size();
        db.transaction(c -> {
            try (var s = c.createStatement()) {
                s.execute(
                        "CREATE TRIGGER fail_payment BEFORE INSERT ON payments FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='test rollback'");
            }
            return null;
        });
        try {
            bookings.book(
                    alice,
                    new BookingRequest(edited.id(), date, LocalTime.of(12, 0), 1, 150000),
                    PaymentMethod.TUNAI);
            throw new AssertionError("Expected SQL failure");
        } catch (IllegalStateException expected) {
        }
        check(
                bookings.list(admin).size() == before && db.read(c -> {
                    try (var p = c.prepareStatement("SELECT (SELECT COUNT(*) FROM reservations), (SELECT COUNT(*) FROM payments)");
                            var r = p.executeQuery()) {
                        return r.next() && r.getInt(1) == before && r.getInt(2) == before;
                    }
                }),
                "Atomic reservation/payment rollback (including unjoined rows)");
        db.transaction(c -> {
            try (var s = c.createStatement()) {
                s.execute("DROP TRIGGER fail_payment");
            }
            return null;
        });
        BookingRequest concurrent =
                new BookingRequest(edited.id(), date, LocalTime.of(13, 0), 1, 150000);
        CountDownLatch ready = new CountDownLatch(2), go = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> task =
                    () -> {
                        ready.countDown();
                        go.await();
                        try {
                            new BookingService(new Database(path))
                                    .book(bob, concurrent, PaymentMethod.TUNAI);
                            return true;
                        } catch (IllegalArgumentException expected) {
                            return false;
                        }
                    };
            Future<Boolean> first = pool.submit(task), second = pool.submit(task);
            ready.await();
            go.countDown();
            check(first.get() != second.get(), "Concurrent booking: exactly one wins");
        }
        fields.deactivate(admin, edited.id());
        rejected(
                () ->
                        bookings.book(
                                alice,
                                new BookingRequest(
                                        edited.id(), date, LocalTime.of(14, 0), 1, 150000),
                                PaymentMethod.TUNAI),
                "inactive field");
        check(bookings.list(admin).size() == before + 1, "Historical rows survive deactivation");

        // 1) Profile update & password change
        User aliceUpdated = auth.updateProfile(alice, "Alice Baru", "081299998888");
        check(
                aliceUpdated.name().equals("Alice Baru")
                        && aliceUpdated.phone().equals("081299998888"),
                "Profile update failed");
        rejected(
                () -> auth.updateProfile(aliceUpdated, "A", "081299998888"),
                "profile name validation");
        rejected(
                () -> auth.updateProfile(aliceUpdated, "Alice Baru", "123"),
                "profile phone validation");
        check(
                auth.login("alice@example.com", "secret123").name().equals("Alice Baru"),
                "Invalid profile data changed the stored customer");
        check(
                auth.login("bob@example.com", "secret123").name().equals("Bobby"),
                "Alice profile update changed another customer's account");
        rejected(
                () -> auth.changePassword(aliceUpdated, "secret123", "newpass1", "mismatch"),
                "password confirmation mismatch");
        rejected(
                () -> auth.changePassword(aliceUpdated, "wrongpass", "newpass1", "newpass1"),
                "wrong old password");
        auth.changePassword(aliceUpdated, "secret123", "newpass1", "newpass1");
        rejected(() -> auth.login("alice@example.com", "secret123"), "old password still valid");
        User aliceRelogin = auth.login("alice@example.com", "newpass1");
        auth.changePassword(aliceRelogin, "newpass1", "secret123", "secret123");

        // 2) Admin direct booking for registered customer
        var foundCustomers = auth.searchCustomers(admin, "alice");
        check(
                foundCustomers.size() == 1 && foundCustomers.get(0).id().equals(aliceRelogin.id()),
                "Admin customer search failed");
        SportField activeField = fields.list().stream().filter(SportField::active).findFirst().orElseThrow();
        Reservation adminBooked =
                bookings.bookForCustomer(
                        admin,
                        aliceRelogin.id(),
                        new BookingRequest(
                                activeField.id(),
                                date.plusDays(1),
                                LocalTime.of(10, 0),
                                1,
                                activeField.hourlyRate()),
                        PaymentMethod.TUNAI);
        check(
                bookings.list(aliceRelogin).stream().anyMatch(r -> r.id().equals(adminBooked.id())),
                "Admin-booked reservation missing from customer list");
        rejected(
                () ->
                        bookings.bookForCustomer(
                                admin,
                                aliceRelogin.id(),
                                new BookingRequest(
                                        activeField.id(),
                                        date.plusDays(1),
                                        LocalTime.of(10, 0),
                                        1,
                                        activeField.hourlyRate()),
                                PaymentMethod.TRANSFER),
                "admin booking slot conflict");

        // 3) Payment expiration (30 min limit) frees slot and blocks confirmation/cancellation
        Reservation expiring =
                bookings.book(
                        bob,
                        new BookingRequest(
                                activeField.id(),
                                date.plusDays(1),
                                LocalTime.of(12, 0),
                                1,
                                activeField.hourlyRate()),
                        PaymentMethod.TUNAI);
        db.transaction(c -> {
            try (var p =
                    c.prepareStatement("UPDATE reservations SET created_at=? WHERE booking_code=?")) {
                p.setTimestamp(1, java.sql.Timestamp.valueOf(LocalDateTime.now().minusMinutes(31).withNano(0)));
                p.setString(2, expiring.id());
                p.executeUpdate();
            }
            return null;
        });
        check(
                bookings.availability(activeField.id(), date.plusDays(1)).slots()[
                        12 - activeField.opening().getHour()],
                "Expired reservation did not free slot");
        Reservation expiredRow =
                bookings.list(bob).stream()
                        .filter(r -> r.id().equals(expiring.id()))
                        .findFirst()
                        .orElseThrow();
        check(
                expiredRow.status() == Reservation.Status.KEDALUWARSA
                        && expiredRow.payment().status() == Payment.Status.DIBATALKAN,
                "Expired reservation status not updated");
        rejected(() -> bookings.confirmCash(admin, expiring.id()), "confirm expired cash");
        rejected(() -> bookings.cancel(bob, expiring.id()), "cancel expired booking");
        Reservation rebooked =
                bookings.book(
                        alice,
                        new BookingRequest(
                                activeField.id(),
                                date.plusDays(1),
                                LocalTime.of(12, 0),
                                1,
                                activeField.hourlyRate()),
                        PaymentMethod.TRANSFER);
        check(rebooked.status() == Reservation.Status.MENUNGGU_PEMBAYARAN, "Rebooking freed slot failed");

        Path originalPhoto = path.resolve("original.png");
        javax.imageio.ImageIO.write(
                new java.awt.image.BufferedImage(8, 8, java.awt.image.BufferedImage.TYPE_INT_RGB),
                "png",
                originalPhoto.toFile());
        SportField withPhoto =
                fields.save(
                        admin,
                        new SportField(
                                null,
                                "Photo Court",
                                SportField.SportType.TENNIS,
                                90000,
                                LocalTime.of(8, 0),
                                LocalTime.of(22, 0),
                                true,
                                "",
                                originalPhoto.toString()));
        Files.delete(originalPhoto);
        check(
                !Path.of(withPhoto.photoPath()).isAbsolute()
                        && Files.isRegularFile(path.resolve(withPhoto.photoPath())),
                "Photo copied with relative path");
        Path relocated = Files.createTempDirectory("sportfield-relocated-");
        Files.copy(path.resolve("mysql.properties"), relocated.resolve("mysql.properties"));
        Files.createDirectories(relocated.resolve("photos"));
        Files.copy(path.resolve(withPhoto.photoPath()), relocated.resolve(withPhoto.photoPath()));
        new FieldService(new Database(relocated)).save(admin, withPhoto);
        check(
                Files.isRegularFile(relocated.resolve(withPhoto.photoPath())),
                "Relocated database and photo");
        check(
                db.read(c -> {
                    try (var st = c.createStatement();
                            var r = st.executeQuery(
                                    "SELECT COUNT(*) FROM reservations r "
                                            + "LEFT JOIN users u ON u.id=r.user_id "
                                            + "LEFT JOIN payments p ON p.reservation_id=r.id "
                                            + "LEFT JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                                            + "LEFT JOIN field_schedules fs ON fs.id=rs.schedule_id "
                                            + "LEFT JOIN fields f ON f.id=fs.field_id "
                                            + "LEFT JOIN sports s ON s.id=f.sport_id "
                                            + "WHERE u.id IS NULL OR p.reservation_id IS NULL OR rs.id IS NULL "
                                            + "OR fs.id IS NULL OR f.id IS NULL OR s.id IS NULL")) {
                        return r.next() && r.getInt(1) == 0;
                    }
                }),
                "MySQL relational ERD integrity");
        User aliceForRestart = auth.login("alice@example.com", "secret123");
        auth.changePassword(aliceForRestart, "secret123", "restart123", "restart123");
        Process child =
                new ProcessBuilder(
                                Path.of(System.getProperty("java.home"), "bin", "java.exe")
                                        .toString(),
                                "--enable-native-access=ALL-UNNAMED",
                                "-cp",
                                System.getProperty("java.class.path"),
                                IntegrationTest.class.getName(),
                                path.toString())
                        .inheritIO()
                        .start();
        check(child.waitFor() == 0, "Fresh process verification");
        System.out.println("PASS: " + checks + " integration checks; database=" + path);
    }
}
