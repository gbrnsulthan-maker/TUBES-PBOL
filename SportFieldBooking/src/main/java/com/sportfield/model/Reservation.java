package com.sportfield.model;

import java.time.*;

public record Reservation(
        String id,
        String userId,
        String customerName,
        String fieldId,
        String fieldName,
        LocalDate date,
        LocalTime start,
        LocalTime end,
        long hourlyRate,
        Status status,
        Payment payment,
        LocalDateTime createdAt) {
    public enum Status {
        MENUNGGU_PEMBAYARAN,
        DIKONFIRMASI,
        SELESAI,
        DIBATALKAN,
        KEDALUWARSA
    }

    public int duration() {
        return (int) Duration.between(start, end).toHours();
    }

    public long total() {
        return Math.multiplyExact(hourlyRate, duration());
    }

    public boolean cancelled() {
        return status == Status.DIBATALKAN || status == Status.KEDALUWARSA;
    }

    public LocalDateTime paymentDeadline() {
        LocalDateTime createdLimit = createdAt.plusMinutes(30);
        LocalDateTime startLimit = date.atTime(start);
        return createdLimit.isBefore(startLimit) ? createdLimit : startLimit;
    }

    public boolean isPaymentExpired() {
        return isPaymentExpired(LocalDateTime.now());
    }

    public boolean isPaymentExpired(LocalDateTime now) {
        return status == Status.MENUNGGU_PEMBAYARAN
                && payment.status() == Payment.Status.BELUM_DIBAYAR
                && !now.isBefore(paymentDeadline());
    }

    public boolean canCancel() {
        return status == Status.MENUNGGU_PEMBAYARAN
                && payment.status() == Payment.Status.BELUM_DIBAYAR
                && !isPaymentExpired()
                && date.atTime(start).isAfter(LocalDateTime.now());
    }

    public Status displayStatus() {
        if (isPaymentExpired()) return Status.KEDALUWARSA;
        return status == Status.DIKONFIRMASI && date.atTime(end).isBefore(LocalDateTime.now())
                ? Status.SELESAI
                : status;
    }
}
