package com.sportfield.model;

import java.time.LocalTime;
import java.util.Objects;

/** Immutable field data. Money is stored as whole rupiah, never floating point. */
public record SportField(
        String id,
        String name,
        SportType type,
        long hourlyRate,
        LocalTime opening,
        LocalTime closing,
        boolean active,
        String description,
        String photoPath) {
    public enum SportType {
        BADMINTON,
        FUTSAL,
        BASKETBALL,
        TENNIS
    }

    public SportField {
        Objects.requireNonNull(name);
        Objects.requireNonNull(type);
        Objects.requireNonNull(opening);
        Objects.requireNonNull(closing);
        name = name.trim();
        if (name.length() < 3)
            throw new IllegalArgumentException("Nama lapangan minimal 3 karakter.");
        if (hourlyRate <= 0 || hourlyRate > 1_000_000_000L)
            throw new IllegalArgumentException("Tarif harus antara Rp 1 dan Rp 1.000.000.000.");
        if (!opening.isBefore(closing)
                || opening.getMinute() != 0
                || closing.getMinute() != 0
                || opening.getSecond() != 0
                || closing.getSecond() != 0)
            throw new IllegalArgumentException(
                    "Jam buka harus sebelum jam tutup, dalam jam penuh.");
        description = description == null ? "" : description;
        photoPath = photoPath == null ? "" : photoPath;
    }

    public SportField withSchedule(LocalTime start, LocalTime end) {
        return new SportField(
                id, name, type, hourlyRate, start, end, active, description, photoPath);
    }

    @Override
    public String toString() {
        return name;
    }
}
