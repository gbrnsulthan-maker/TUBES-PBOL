package com.sportfield.model;

import java.time.LocalTime;
import java.util.Locale;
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
        String photoPath,
        String location,
        String facilities,
        String surface) {

    public record SportType(String name) {
        public static final SportType BADMINTON = new SportType("Badminton");
        public static final SportType FUTSAL = new SportType("Futsal");
        public static final SportType BASKETBALL = new SportType("Basketball");
        public static final SportType TENNIS = new SportType("Tennis");

        public SportType {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Kategori wajib diisi.");
            }
            name = name.trim();
        }

        public static SportType valueOf(String name) {
            return new SportType(name);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof SportType other)) return false;
            return name.equalsIgnoreCase(other.name);
        }

        @Override
        public int hashCode() {
            return name.toLowerCase(Locale.ROOT).hashCode();
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public SportField(
            String id,
            String name,
            SportType type,
            long rate,
            LocalTime opening,
            LocalTime closing,
            boolean active,
            String description,
            String photoPath) {
        this(id, name, type, rate, opening, closing, active, description, photoPath, "", "", "INDOOR");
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
        location = location == null ? "" : location.trim();
        facilities = facilities == null ? "" : facilities.trim();
        surface = surface == null || surface.isBlank() ? "INDOOR" : surface.trim().toUpperCase(Locale.ROOT);
    }

    public SportField withId(String newId) {
        return new SportField(
                newId, name, type, hourlyRate, opening, closing, active, description, photoPath, location, facilities, surface);
    }

    public SportField withSchedule(LocalTime start, LocalTime end) {
        return new SportField(
                id, name, type, hourlyRate, start, end, active, description, photoPath, location, facilities, surface);
    }

    @Override
    public String toString() {
        return name;
    }
}
