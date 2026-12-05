package com.sportfield.dao;

import com.sportfield.config.DatabaseConnection;
import com.sportfield.model.Reservation;

import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReservationDao {
    public Reservation createReservation(long customerId, long fieldId, LocalDate date,
                                         LocalTime start, LocalTime end, int duration,
                                         String method) throws SQLException {
        String fieldSql = "SELECT price_per_hour,status FROM fields WHERE id=? FOR UPDATE";
        String scheduleSql = "SELECT id,start_time,end_time,status FROM field_schedules "
                + "WHERE field_id=? AND schedule_date=? AND start_time<? AND end_time>? "
                + "ORDER BY start_time FOR UPDATE";
        String conflictSql = "SELECT COUNT(*) FROM reservations r "
                + "JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                + "JOIN field_schedules fs ON fs.id=rs.schedule_id "
                + "WHERE fs.field_id=? AND r.booking_date=? AND r.status<>'CANCELLED' "
                + "AND r.start_time<? AND r.end_time>?";
        String insertReservation = "INSERT INTO reservations(user_id,booking_code,booking_date,"
                + "duration_hours,start_time,end_time,total_amount,status) "
                + "VALUES(?,?,?,?,?,?,?, 'PENDING_PAYMENT')";
        String insertLink = "INSERT INTO reservation_schedules(reservation_id,schedule_id) VALUES(?,?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement field = connection.prepareStatement(fieldSql);
                 PreparedStatement schedule = connection.prepareStatement(scheduleSql);
                 PreparedStatement conflict = connection.prepareStatement(conflictSql);
                 PreparedStatement reservation = connection.prepareStatement(
                         insertReservation, PreparedStatement.RETURN_GENERATED_KEYS);
                 PreparedStatement link = connection.prepareStatement(insertLink);
                 PreparedStatement payment = connection.prepareStatement(
                         "INSERT INTO payments(reservation_id,amount,method,status,submitted_at) "
                         + "VALUES(?,?,?,?,NOW())")) {
                field.setLong(1, fieldId);
                BigDecimal hourlyPrice;
                try (ResultSet rs = field.executeQuery()) {
                    if (!rs.next() || !"ACTIVE".equalsIgnoreCase(rs.getString("status"))) {
                        throw new SQLException("Lapangan tidak tersedia untuk dipesan.");
                    }
                    hourlyPrice = rs.getBigDecimal("price_per_hour");
                }
                if (hourlyPrice == null || hourlyPrice.signum() <= 0) {
                    throw new SQLException("Harga lapangan tidak valid.");
                }
                BigDecimal total = hourlyPrice.multiply(BigDecimal.valueOf(duration));

                schedule.setLong(1, fieldId);
                schedule.setDate(2, Date.valueOf(date));
                schedule.setTime(3, Time.valueOf(end));
                schedule.setTime(4, Time.valueOf(start));
                List<ScheduleSelection> selectedSchedules = new ArrayList<>();
                LocalTime cursor = start;
                try (ResultSet rs = schedule.executeQuery()) {
                    while (rs.next()) {
                        LocalTime slotStart = rs.getTime("start_time").toLocalTime();
                        LocalTime slotEnd = rs.getTime("end_time").toLocalTime();
                        if (!"AVAILABLE".equalsIgnoreCase(rs.getString("status"))) {
                            throw new SQLException("Salah satu slot sudah tidak tersedia.");
                        }
                        if (!slotStart.equals(cursor) || slotEnd.isAfter(end)) {
                            throw new SQLException("Jadwal tidak mencakup durasi yang dipilih secara berurutan.");
                        }
                        selectedSchedules.add(new ScheduleSelection(rs.getLong("id"), slotStart, slotEnd));
                        cursor = slotEnd;
                    }
                }
                if (selectedSchedules.isEmpty() || !cursor.equals(end)) {
                    throw new SQLException("Slot belum tersedia untuk seluruh durasi yang dipilih.");
                }

                conflict.setLong(1, fieldId);
                conflict.setDate(2, Date.valueOf(date));
                conflict.setTime(3, Time.valueOf(end));
                conflict.setTime(4, Time.valueOf(start));
                try (ResultSet rs = conflict.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new SQLException("Lapangan sudah dipesan pada waktu tersebut.");
                    }
                }

                String code = "RSV-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
                reservation.setLong(1, customerId);
                reservation.setString(2, code);
                reservation.setDate(3, Date.valueOf(date));
                reservation.setInt(4, duration);
                reservation.setTime(5, Time.valueOf(start));
                reservation.setTime(6, Time.valueOf(end));
                reservation.setBigDecimal(7, total);
                reservation.executeUpdate();

                long reservationId;
                try (ResultSet keys = reservation.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Reservasi tidak dapat dibuat.");
                    reservationId = keys.getLong(1);
                }
                for (ScheduleSelection selected : selectedSchedules) {
                    link.setLong(1, reservationId);
                    link.setLong(2, selected.id());
                    link.addBatch();
                }
                link.executeBatch();

                try (PreparedStatement markBooked = connection.prepareStatement(
                        "UPDATE field_schedules SET status='BOOKED' WHERE id=? AND status='AVAILABLE'")) {
                    for (ScheduleSelection selected : selectedSchedules) {
                        markBooked.setLong(1, selected.id());
                        if (markBooked.executeUpdate() != 1) {
                            throw new SQLException("Slot baru saja dipesan pengguna lain.");
                        }
                    }
                }

                payment.setLong(1, reservationId);
                payment.setBigDecimal(2, total);
                payment.setString(3, method);
                payment.setString(4, "CASH".equals(method) ? "PENDING" : "WAITING_VERIFICATION");
                payment.executeUpdate();

                connection.commit();
                Reservation result = new Reservation();
                result.setId(reservationId);
                result.setCustomerId(customerId);
                result.setFieldId(fieldId);
                result.setBookingCode(code);
                result.setBookingDate(date);
                result.setStartTime(start);
                result.setEndTime(end);
                result.setDurationHours(duration);
                result.setTotalAmount(total.doubleValue());
                result.setStatus("PENDING_PAYMENT");
                result.setPaymentStatus("CASH".equals(method) ? "PENDING" : "WAITING_VERIFICATION");
                result.setPaymentMethod(method);
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private record ScheduleSelection(long id, LocalTime start, LocalTime end) { }

    public List<Reservation> findByCustomer(long customerId) throws SQLException {
        String sql = "SELECT r.*, f.name field_name, u.name customer_name, "
                + "p.status payment_status,p.method payment_method "
                + "FROM reservations r "
                + "LEFT JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                + "LEFT JOIN field_schedules fs ON fs.id=rs.schedule_id "
                + "LEFT JOIN fields f ON f.id=fs.field_id "
                + "JOIN users u ON u.id=r.user_id "
                + "LEFT JOIN payments p ON p.reservation_id=r.id "
                + "WHERE r.user_id=? GROUP BY r.id "
                + "ORDER BY r.created_at DESC";
        return findReservations(sql, customerId);
    }

    public List<Reservation> findAll() throws SQLException {
        String sql = "SELECT r.*, f.name field_name,u.name customer_name,"
                + "p.status payment_status,p.method payment_method "
                + "FROM reservations r "
                + "LEFT JOIN reservation_schedules rs ON rs.reservation_id=r.id "
                + "LEFT JOIN field_schedules fs ON fs.id=rs.schedule_id "
                + "LEFT JOIN fields f ON f.id=fs.field_id "
                + "JOIN users u ON u.id=r.user_id "
                + "LEFT JOIN payments p ON p.reservation_id=r.id "
                + "GROUP BY r.id ORDER BY r.created_at DESC";
        return findReservations(sql, null);
    }

    private List<Reservation> findReservations(String sql, Long customerId) throws SQLException {
        List<Reservation> result = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (customerId != null) statement.setLong(1, customerId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    Reservation r = new Reservation();
                    r.setId(rs.getLong("id"));
                    r.setCustomerId(rs.getLong("user_id"));
                    r.setBookingCode(rs.getString("booking_code"));
                    r.setFieldName(rs.getString("field_name"));
                    r.setCustomerName(rs.getString("customer_name"));
                    r.setBookingDate(rs.getDate("booking_date").toLocalDate());
                    r.setStartTime(rs.getTime("start_time") == null ? null :
                            rs.getTime("start_time").toLocalTime());
                    r.setEndTime(rs.getTime("end_time") == null ? null :
                            rs.getTime("end_time").toLocalTime());
                    r.setDurationHours(rs.getInt("duration_hours"));
                    r.setTotalAmount(rs.getDouble("total_amount"));
                    r.setStatus(rs.getString("status"));
                    r.setPaymentStatus(rs.getString("payment_status"));
                    r.setPaymentMethod(rs.getString("payment_method"));
                    result.add(r);
                }
            }
        }
        return result;
    }

    public void updateStatus(long reservationId, String status) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("UPDATE reservations SET status=? WHERE id=?")) {
            statement.setString(1, status);
            statement.setLong(2, reservationId);
            statement.executeUpdate();
        }
    }

    public void cancel(long reservationId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement insertRequest =
                         connection.prepareStatement(
                                 "INSERT INTO cancellation_requests(reservation_id,user_id,status) "
                                 + "SELECT id,user_id,'REQUESTED' FROM reservations WHERE id=?");
                 PreparedStatement update =
                         connection.prepareStatement(
                                 "UPDATE reservations SET status='CANCELLATION_REQUESTED' WHERE id=?")) {
                insertRequest.setLong(1, reservationId);
                insertRequest.executeUpdate();
                update.setLong(1, reservationId);
                update.executeUpdate();
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void approveCancellation(long reservationId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement updateReservation =
                         connection.prepareStatement("UPDATE reservations SET status='CANCELLED' WHERE id=?");
                 PreparedStatement updateSlots =
                         connection.prepareStatement(
                                 "UPDATE field_schedules fs JOIN reservation_schedules rs "
                                 + "ON rs.schedule_id=fs.id SET fs.status='AVAILABLE' "
                                 + "WHERE rs.reservation_id=?");
                 PreparedStatement updateRequest =
                         connection.prepareStatement(
                                 "UPDATE cancellation_requests SET status='APPROVED',processed_at=NOW() "
                                 + "WHERE reservation_id=?")) {
                updateReservation.setLong(1, reservationId);
                updateReservation.executeUpdate();
                updateSlots.setLong(1, reservationId);
                updateSlots.executeUpdate();
                updateRequest.setLong(1, reservationId);
                updateRequest.executeUpdate();
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
