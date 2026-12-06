package com.sportfield.service;

import com.sportfield.dao.ScheduleDao;
import com.sportfield.model.ScheduleSlot;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class ScheduleService {
    private final ScheduleDao dao = new ScheduleDao();

    public List<ScheduleSlot> findSlots(long fieldId, LocalDate date) throws SQLException {
        if (fieldId <= 0) throw new IllegalArgumentException("Pilih lapangan terlebih dahulu.");
        if (date == null || date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Tanggal tidak boleh sudah lewat.");
        }
        return dao.findSlots(fieldId, date);
    }

    public void saveSlot(long fieldId, LocalDate date, LocalTime start,
                         LocalTime end, String status) throws SQLException {
        dao.saveDailySchedule(fieldId, date, start, end, status);
    }

    public void setSlotStatus(long scheduleId, String status) throws SQLException {
        dao.setSlotStatus(scheduleId, status);
    }
}
