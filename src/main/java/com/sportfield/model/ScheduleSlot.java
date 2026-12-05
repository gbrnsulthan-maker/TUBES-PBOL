package com.sportfield.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class ScheduleSlot {
    private long id;
    private long fieldId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getFieldId() { return fieldId; }
    public void setFieldId(long fieldId) { this.fieldId = fieldId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
