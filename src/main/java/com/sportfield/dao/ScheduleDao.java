package com.sportfield.dao;

import com.sportfield.config.DatabaseConnection;
import com.sportfield.model.ScheduleSlot;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDao {
    public List<ScheduleSlot> findSlots(long fieldId, LocalDate date) throws SQLException {
        String sql = "SELECT id,field_id,schedule_date,start_time,end_time,status "
                + "FROM field_schedules WHERE field_id=? AND schedule_date=? "
                + "ORDER BY start_time";
        List<ScheduleSlot> slots = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, fieldId);
            statement.setDate(2, Date.valueOf(date));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    ScheduleSlot slot = new ScheduleSlot();
                    slot.setId(rs.getLong("id"));
                    slot.setFieldId(rs.getLong("field_id"));
                    slot.setDate(rs.getDate("schedule_date").toLocalDate());
                    slot.setStartTime(rs.getTime("start_time").toLocalTime());
                    slot.setEndTime(rs.getTime("end_time").toLocalTime());
                    slot.setStatus(rs.getString("status"));
                    slots.add(slot);
                }
            }
        }
        return slots;
    }

    public void setSlotStatus(long scheduleId, String status) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement("UPDATE field_schedules SET status=? WHERE id=?")) {
            statement.setString(1, status);
            statement.setLong(2, scheduleId);
            statement.executeUpdate();
        }
    }

    public void saveDailySchedule(long fieldId, LocalDate date, LocalTime start,
                                  LocalTime end, String status) throws SQLException {
        if (fieldId <= 0 || date == null || start == null || end == null
                || !start.isBefore(end)) {
            throw new SQLException("Rentang jadwal tidak valid.");
        }
        if (start.getMinute() != 0 || end.getMinute() != 0
                || start.getSecond() != 0 || end.getSecond() != 0) {
            throw new SQLException("Jadwal operasional harus menggunakan batas jam penuh.");
        }
        if (!"AVAILABLE".equals(status) && !"BLOCKED".equals(status) && !"CLOSED".equals(status)) {
            throw new SQLException("Status jadwal tidak valid.");
        }
        String delete = "DELETE FROM field_schedules WHERE field_id=? AND schedule_date=? "
                + "AND status IN ('AVAILABLE','BLOCKED','CLOSED')";
        String sql = "INSERT INTO field_schedules(field_id,schedule_date,start_time,end_time,status) "
                + "VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                + "end_time=IF(status='BOOKED',end_time,VALUES(end_time)),"
                + "status=IF(status='BOOKED',status,VALUES(status))";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement del = connection.prepareStatement(delete);
                 PreparedStatement insert = connection.prepareStatement(sql)) {
                del.setLong(1, fieldId);
                del.setDate(2, Date.valueOf(date));
                del.executeUpdate();
                LocalTime cursor=start;
                while(cursor.plusHours(1).compareTo(end)<=0) {
                    insert.setLong(1,fieldId);
                    insert.setDate(2,Date.valueOf(date));
                    insert.setTime(3,Time.valueOf(cursor));
                    insert.setTime(4,Time.valueOf(cursor.plusHours(1)));
                    insert.setString(5,status);
                    insert.executeUpdate();
                    cursor=cursor.plusHours(1);
                }
                connection.commit();
            } catch(SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
