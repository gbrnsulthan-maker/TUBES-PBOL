package com.sportfield.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record BookingRequest(
        String fieldId, LocalDate date, LocalTime start, int duration, long quotedRate) {}
