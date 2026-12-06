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
            SportField f = requiredField(c, fieldId);
            var booked = reservations.forDate(c, fieldId, date);
            int count = f.closing().getHour() - f.opening().getHour();
            boolean[] free = new boolean[count];
            for (int i = 0; i < count; i++) {
                LocalTime start = f.opening().plusHours(i);
                LocalTime end = start.plusHours(1);
                free[i] =
                        f.active()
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
        reservations.expireOverdue(c, LocalDateTime.now());
        SportField f = requiredField(c, request.fieldId());
        validateRequest(f, request);
        LocalTime end = request.start().plusHours(request.duration());
        if (reservations.forDate(c, f.id(), request.date()).stream()
                .anyMatch(r -> overlaps(request.start(), end, r)))
            throw new IllegalArgumentException(
                    "Slot baru saja dipesan. Silakan pilih jadwal lain.");
        Payment payment = payment(method);
        Reservation r =
                new Reservation(
                        "RSV-" + UUID.randomUUID(),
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
                        LocalDateTime.now());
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
        return db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            Reservation r = owned(c, user, id);
            requireUnpaid(r);
            reservations.savePayment(c, id, payment(method));
            reservations.updateStatus(
                    c,
                    id,
                    method.paidOnBooking()
                            ? Reservation.Status.DIKONFIRMASI
                            : Reservation.Status.MENUNGGU_PEMBAYARAN);
            return reservations.find(c, id);
        });
    }

    public void confirmCash(User admin, String id) {
        AuthService.requireAdmin(admin);
        db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            Reservation r = reservations.find(c, id);
            if (r == null) throw new IllegalArgumentException("Reservasi tidak ditemukan.");
            requireUnpaid(r);
            if (r.payment().method() != PaymentMethod.TUNAI)
                throw new IllegalArgumentException(
                        "Hanya pembayaran tunai yang dikonfirmasi admin.");
            reservations.savePayment(
                    c,
                    id,
                    new Payment(PaymentMethod.TUNAI, Payment.Status.LUNAS, LocalDateTime.now()));
            reservations.updateStatus(c, id, Reservation.Status.DIKONFIRMASI);
            return null;
        });
    }

    public void cancel(User user, String id) {
        db.transaction(c -> {
            reservations.expireOverdue(c, LocalDateTime.now());
            Reservation r = owned(c, user, id);
            requireUnpaid(r);
            if (!r.date().atTime(r.start()).isAfter(LocalDateTime.now()))
                throw new IllegalArgumentException(
                        "Reservasi yang sudah dimulai tidak dapat dibatalkan.");
            reservations.updateStatus(c, id, Reservation.Status.DIBATALKAN);
            reservations.savePayment(
                    c, id, new Payment(r.payment().method(), Payment.Status.DIBATALKAN, null));
            return null;
        });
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
                method.paidOnBooking() ? LocalDateTime.now() : null);
    }
}
