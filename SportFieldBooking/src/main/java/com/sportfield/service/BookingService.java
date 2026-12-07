package com.sportfield.service;

import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.repository.*;

import java.sql.*;
import java.time.*;
import java.util.*;

public final class BookingService {
    private final Database db;
    private final FieldRepository fields = new FieldRepository();
    private final ReservationRepository reservations = new ReservationRepository();
    private final UserRepository users = new UserRepository();
    private final ScheduleRepository schedules = new ScheduleRepository();
    private final CategoryRepository categories = new CategoryRepository();

    public BookingService(Database db) {
        this.db = db;
    }

    public List<Reservation> list(User user) {
        requireUser(user);
        return db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            return reservations.findAll(c, user.isAdmin() ? null : user.id());
        });
    }

    public record Availability(SportField field, LocalDate date, boolean[] slots) {
        public Availability {
            slots = slots.clone();
        }

        @Override
        public boolean[] slots() {
            return slots.clone();
        }
    }

    public Availability availability(String fieldId, LocalDate date) {
        return db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            SportField base = requiredField(c, fieldId);
            OpeningHours hours = schedules.forDate(c, base, date);
            SportField f = base.withSchedule(hours.opening(), hours.closing());
            var booked = reservations.forDate(c, fieldId, date);
            Map<LocalTime, String> slotStatuses = schedules.slotStatusesForDate(c, fieldId, date);
            boolean categoryActive = categories.active(c, f.type().name());

            int count = f.closing().getHour() - f.opening().getHour();
            boolean[] free = new boolean[count];
            for (int i = 0; i < count; i++) {
                LocalTime start = f.opening().plusHours(i);
                LocalTime end = start.plusHours(1);
                String slotStatus = slotStatuses.get(start);
                boolean slotOpen = slotStatus == null || "AVAILABLE".equalsIgnoreCase(slotStatus);
                free[i] =
                        f.active()
                                && !hours.closed()
                                && categoryActive
                                && slotOpen
                                && date.atTime(start).isAfter(LocalDateTime.now())
                                && booked.stream().noneMatch(r -> overlaps(start, end, r));
            }
            return new Availability(f, date, free);
        });
    }

    public Reservation book(User user, BookingRequest request, PaymentMethod method) {
        requireUser(user);
        if (user.isAdmin())
            throw new IllegalArgumentException("Reservasi dibuat melalui akun customer.");
        Objects.requireNonNull(method);
        return db.transaction(c -> createReservation(c, user, request, method));
    }

    public Reservation bookForCustomer(
            User admin, String customerId, BookingRequest request, PaymentMethod method) {
        AuthService.requireAdmin(admin);
        Objects.requireNonNull(method);
        return db.transaction(c -> {
            var credentials = users.findById(c, customerId);
            if (credentials == null || credentials.user().isAdmin())
                throw new IllegalArgumentException("Customer tidak ditemukan.");
            return createReservation(c, credentials.user(), request, method);
        });
    }

    private Reservation createReservation(
            Connection c, User customer, BookingRequest request, PaymentMethod method)
            throws SQLException {
        // Kunci baris lapangan terlebih dahulu untuk menserialkan booking bersamaan pada lapangan sama
        fields.lockForUpdate(c, request.fieldId());
        reservations.expireOverdue(c, LocalDateTime.now());

        var account = users.findById(c, customer.id());
        if (account == null || !account.user().active())
            throw new IllegalArgumentException("Akun customer tidak aktif.");

        SportField base = requiredField(c, request.fieldId());
        if (request.date() == null) throw new IllegalArgumentException("Tanggal wajib diisi.");

        OpeningHours hours = schedules.forDate(c, base, request.date());
        if (hours.closed() || !categories.active(c, base.type().name()))
            throw new IllegalArgumentException("Lapangan tidak tersedia pada hari tersebut.");

        SportField f = base.withSchedule(hours.opening(), hours.closing());
        validateRequest(f, request);

        LocalTime end = request.start().plusHours(request.duration());
        if (reservations.forDate(c, f.id(), request.date()).stream()
                .anyMatch(r -> overlaps(request.start(), end, r))) {
            throw new IllegalArgumentException(
                    "Slot baru saja dipesan. Silakan pilih jadwal lain.");
        }

        Payment payment = payment(method);
        String bookingCode = "RSV-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
        Reservation r =
                new Reservation(
                        bookingCode,
                        customer.id(),
                        customer.name(),
                        f.id(),
                        f.name(),
                        request.date(),
                        request.start(),
                        end,
                        f.hourlyRate(),
                        method.paidOnBooking()
                                ? Reservation.Status.DIKONFIRMASI
                                : Reservation.Status.MENUNGGU_PEMBAYARAN,
                        payment,
                        LocalDateTime.now().withNano(0));
        reservations.insert(c, r);
        return r;
    }

    private void validateRequest(SportField f, BookingRequest r) {
        if (!f.active()) throw new IllegalArgumentException("Lapangan sudah nonaktif.");
        if (r.date() == null
                || r.start() == null
                || !r.date().atTime(r.start()).isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Jadwal harus berada di masa depan.");
        if (r.duration() < 1
                || r.duration() > 3
                || r.start().getMinute() != 0
                || r.start().getSecond() != 0
                || r.start().getNano() != 0
                || r.start().isBefore(f.opening())
                || r.start().getHour() + r.duration() > f.closing().getHour())
            throw new IllegalArgumentException("Pilih 1–3 jam berurutan dalam jam operasional.");
        if (r.quotedRate() != f.hourlyRate())
            throw new IllegalArgumentException(
                    "Tarif berubah. Cari jadwal kembali sebelum memesan.");
    }

    private boolean overlaps(LocalTime start, LocalTime end, Reservation r) {
        return start.isBefore(r.end()) && end.isAfter(r.start());
    }

    public Reservation changePayment(User user, String id, PaymentMethod method) {
        Objects.requireNonNull(method);
        return db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            Reservation r = owned(c, user, id);
            requireUnpaid(r);
            Payment updated = payment(method);
            reservations.savePayment(c, id, updated);
            reservations.updateStatus(
                    c,
                    id,
                    method.paidOnBooking()
                            ? Reservation.Status.DIKONFIRMASI
                            : Reservation.Status.MENUNGGU_PEMBAYARAN);
            reservations.recordPaymentHistory(
                    c,
                    id,
                    null,
                    ReservationRepository.toDbPaymentStatus(r.payment().status()),
                    ReservationRepository.toDbPaymentStatus(updated.status()),
                    "Metode pembayaran diubah ke " + ReservationRepository.toDbMethod(method));
            return reservations.find(c, id);
        });
    }

    public void confirmPayment(User admin, String id) {
        AuthService.requireAdmin(admin);
        Reservation r = db.read(c -> reservations.find(c, id));
        if (r == null) throw new IllegalArgumentException("Reservasi tidak ditemukan.");
        verifyPayment(admin, id, true, r.payment().method().confirmationNote());
    }

    public void confirmCash(User admin, String id) {
        AuthService.requireAdmin(admin);
        Reservation r = db.read(c -> reservations.find(c, id));
        if (r == null || r.payment().method() != PaymentMethod.TUNAI)
            throw new IllegalArgumentException("Hanya pembayaran tunai yang dikonfirmasi di sini.");
        confirmPayment(admin, id);
    }

    public void cancel(User user, String id) {
        db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            Reservation r = owned(c, user, id);
            if (!r.canCancel())
                throw new IllegalArgumentException("Reservasi tidak dapat diajukan pembatalan.");
            reservations.createCancellationRequest(c, id, user.id(), "Pengajuan pembatalan pelanggan");
            reservations.updateStatus(c, id, Reservation.Status.PENGAJUAN_PEMBATALAN);
            return null;
        });
    }

    public void approveCancellation(User admin, String id) {
        AuthService.requireAdmin(admin);
        db.transaction(c -> {
            Reservation r = reservations.find(c, id);
            if (r == null || r.status() != Reservation.Status.PENGAJUAN_PEMBATALAN)
                throw new IllegalArgumentException("Tidak ada pengajuan pembatalan aktif.");
            String prevPayStatus = ReservationRepository.toDbPaymentStatus(r.payment().status());
            String nextPayStatus = r.payment().status() == Payment.Status.LUNAS ? "REFUNDED" : "REJECTED";
            reservations.updateStatus(c, id, Reservation.Status.DIBATALKAN);
            reservations.savePaymentWithDbStatus(
                    c,
                    id,
                    ReservationRepository.toDbMethod(r.payment().method()),
                    nextPayStatus,
                    null,
                    "Pembatalan disetujui admin");
            reservations.recordPaymentHistory(
                    c, id, null, prevPayStatus, nextPayStatus, "Pembatalan disetujui admin");
            reservations.approveCancellationRequest(c, id, admin.id());
            reservations.releaseSchedules(c, id);
            return null;
        });
    }

    public void verifyPayment(User admin, String id, boolean approve, String note) {
        AuthService.requireAdmin(admin);
        if (!approve && (note == null || note.isBlank()))
            throw new IllegalArgumentException("Alasan penolakan wajib diisi.");
        db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            Reservation r = reservations.find(c, id);
            if (r == null) throw new IllegalArgumentException("Reservasi tidak ditemukan.");
            requireUnpaid(r);
            String cleanNote = note == null ? "" : note.trim();
            String fromStatus = ReservationRepository.toDbPaymentStatus(r.payment().status());
            if (approve) {
                reservations.savePayment(
                        c,
                        id,
                        new Payment(r.payment().method(), Payment.Status.LUNAS, LocalDateTime.now().withNano(0)),
                        cleanNote);
                reservations.updateStatus(c, id, Reservation.Status.DIKONFIRMASI);
                reservations.recordPaymentHistory(c, id, admin.id(), fromStatus, "PAID", cleanNote);
            } else {
                // Status pembayaran tetap PENDING agar pelanggan bisa memperbaiki pembayaran
                reservations.savePayment(c, id, r.payment(), cleanNote);
                reservations.recordPaymentHistory(c, id, admin.id(), fromStatus, "REJECTED", cleanNote);
            }
            return null;
        });
    }

    public record PaymentReview(
            String reservationId, String adminName, boolean approved, String note, String time) {}

    public List<PaymentReview> paymentHistory(User admin) {
        AuthService.requireAdmin(admin);
        return db.read(c -> reservations.listPaymentReviews(c).stream()
                .map(row -> new PaymentReview(
                        row.reservationId(), row.adminName(), row.approved(), row.note(), row.time()))
                .toList());
    }

    private Reservation owned(Connection c, User user, String id) throws SQLException {
        requireUser(user);
        Reservation r = reservations.find(c, id);
        if (r == null || !r.userId().equals(user.id()))
            throw new IllegalArgumentException("Reservasi tidak ditemukan untuk akun ini.");
        return r;
    }

    private void requireUnpaid(Reservation r) {
        if (r.status() != Reservation.Status.MENUNGGU_PEMBAYARAN
                || r.payment().status() != Payment.Status.BELUM_DIBAYAR)
            throw new IllegalArgumentException(
                    "Hanya reservasi belum dibayar yang dapat diproses.");
    }

    private void requireUser(User user) {
        if (user == null) throw new IllegalArgumentException("Silakan login terlebih dahulu.");
        var account = db.read(c -> users.findById(c, user.id()));
        if (account == null || !account.user().active())
            throw new IllegalArgumentException("Akun tidak aktif.");
    }

    private SportField requiredField(Connection c, String id) throws SQLException {
        SportField f = fields.find(c, id);
        if (f == null) throw new IllegalArgumentException("Lapangan tidak ditemukan.");
        return f;
    }

    private Payment payment(PaymentMethod method) {
        return new Payment(
                method,
                method.paidOnBooking() ? Payment.Status.LUNAS : Payment.Status.BELUM_DIBAYAR,
                method.paidOnBooking() ? LocalDateTime.now().withNano(0) : null);
    }
}
