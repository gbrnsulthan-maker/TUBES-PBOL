package com.sportfield.service;

import com.sportfield.dao.PaymentDao;

import java.sql.SQLException;
import java.util.List;

public class PaymentService {
    private final PaymentDao dao = new PaymentDao();

    public List<String[]> findAll() throws SQLException {
        return dao.findAll();
    }

    public void verify(long paymentId, boolean approve, String note) throws SQLException {
        if (paymentId <= 0) throw new IllegalArgumentException("Pembayaran tidak valid.");
        if (!approve && (note == null || note.isBlank())) {
            throw new IllegalArgumentException("Alasan penolakan wajib diisi.");
        }
        dao.verify(paymentId, approve, note == null ? "" : note.trim());
    }
}
