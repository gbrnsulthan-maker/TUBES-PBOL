package com.sportfield.service;

import com.sportfield.dao.ReportDao;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class ReportService {
    private final ReportDao dao = new ReportDao();

    public int countActiveFields() throws SQLException { return dao.countActiveFields(); }
    public int countReservationsToday() throws SQLException { return dao.countReservationsToday(); }
    public int countWaitingPayments() throws SQLException { return dao.countWaitingPayments(); }
    public double totalPaidRevenue(LocalDate from, LocalDate to) throws SQLException {
        return dao.totalPaidRevenue(from, to);
    }
    public List<String[]> recentReservations(int limit) throws SQLException {
        return dao.recentReservations(limit);
    }
    public List<String[]> reportTransactions(LocalDate from, LocalDate to) throws SQLException {
        return dao.reportTransactions(from, to);
    }
}
