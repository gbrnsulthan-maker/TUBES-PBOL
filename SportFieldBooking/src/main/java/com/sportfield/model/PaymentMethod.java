package com.sportfield.model;
/** Semua metode menunggu verifikasi admin, tanpa payment gateway. */
public enum PaymentMethod {
 TUNAI, TRANSFER, QRIS;
 public boolean paidOnBooking() { return false; }
 public String description() { return switch(this) {
  case TUNAI -> "Tunai — menunggu penerimaan oleh admin";
  case TRANSFER -> "Transfer — menunggu verifikasi admin";
  case QRIS -> "QRIS — menunggu verifikasi admin (simulasi)";
 }; }
}
