package com.sportfield.model;

/** Semua metode menunggu verifikasi admin, tanpa payment gateway. */
public enum PaymentMethod {
    TUNAI {
        @Override
        public String displayName() {
            return "Tunai";
        }

        @Override
        public String description() {
            return "Tunai — menunggu penerimaan oleh admin";
        }

        @Override
        public String confirmationNote() {
            return "Pembayaran tunai diterima";
        }
    },
    TRANSFER {
        @Override
        public String displayName() {
            return "Transfer";
        }

        @Override
        public String description() {
            return "Transfer — menunggu verifikasi admin";
        }

        @Override
        public String confirmationNote() {
            return "Pembayaran transfer diverifikasi";
        }
    },
    QRIS {
        @Override
        public String displayName() {
            return "QRIS";
        }

        @Override
        public String description() {
            return "QRIS — menunggu verifikasi admin (simulasi)";
        }

        @Override
        public String confirmationNote() {
            return "Pembayaran QRIS diverifikasi";
        }
    };

    public boolean paidOnBooking() {
        return false;
    }

    public abstract String displayName();

    public abstract String description();

    public abstract String confirmationNote();
}
