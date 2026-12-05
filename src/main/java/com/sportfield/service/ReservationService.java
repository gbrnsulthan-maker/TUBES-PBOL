package com.sportfield.service;

import com.sportfield.dao.ReservationDao;
import com.sportfield.model.Reservation;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class ReservationService {
    private final ReservationDao dao = new ReservationDao();

    public Reservation create(long customerId, long fieldId, LocalDate date,
                              LocalTime start, int duration, String method)
            throws SQLException {
        if (customerId <= 0 || fieldId <= 0) throw new IllegalArgumentException("Data pelanggan atau lapangan tidak valid.");
        if (date == null || date.isBefore(LocalDate.now())) throw new IllegalArgumentException("Tanggal tidak boleh sudah lewat.");
        if (start == null || duration < 1 || duration > 24) throw new IllegalArgumentException("Jam dan durasi wajib dipilih.");
        if (start.getMinute() != 0 || start.getSecond() != 0 || start.getNano() != 0) {
            throw new IllegalArgumentException("Jam mulai harus sesuai dengan slot jadwal.");
        }
        if (date.equals(LocalDate.now()) && !start.isAfter(LocalTime.now())) {
            throw new IllegalArgumentException("Jam mulai tidak boleh sudah lewat.");
        }
        if (start.plusHours(duration).isAfter(LocalTime.of(23, 59))) throw new IllegalArgumentException("Waktu booking melewati jam operasional.");
        if (!"CASH".equals(method) && !"QRIS".equals(method) && !"BANK_TRANSFER".equals(method)) {
            throw new IllegalArgumentException("Metode pembayaran tidak valid.");
        }
        LocalTime end = start.plusHours(duration);
        return dao.createReservation(customerId, fieldId, date, start, end, duration, method);
    }

    public List<Reservation> findByCustomer(long customerId) throws SQLException {
        return dao.findByCustomer(customerId);
    }

    public List<Reservation> findAll() throws SQLException {
        return dao.findAll();
    }

    public void updateStatus(long id, String status) throws SQLException {
        dao.updateStatus(id, status);
    }

    public void requestCancellation(long id) throws SQLException {
        dao.cancel(id);
    }

    public void approveCancellation(long id) throws SQLException {
        dao.approveCancellation(id);
    }
}
