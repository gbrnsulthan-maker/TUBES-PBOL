package com.sportfield.model;

/** The two payment methods have different confirmation behavior. */
public enum PaymentMethod {
    TUNAI {
        @Override
        public boolean paidOnBooking() {
            return false;
        }

        @Override
        public String description() {
            return "Tunai — dikonfirmasi admin setelah diterima";
        }
    },
    TRANSFER {
        @Override
        public boolean paidOnBooking() {
            return true;
        }

        @Override
        public String description() {
            return "Transfer SIMULASI — tidak mengirim uang ke bank";
        }
    };

    public abstract boolean paidOnBooking();

    public abstract String description();
}
