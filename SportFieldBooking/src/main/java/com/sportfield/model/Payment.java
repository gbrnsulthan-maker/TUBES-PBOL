package com.sportfield.model;

import java.time.LocalDateTime;

public record Payment(PaymentMethod method, Status status, LocalDateTime paidAt) {
    public enum Status {
        BELUM_DIBAYAR,
        LUNAS,
        DIBATALKAN
    }
}
