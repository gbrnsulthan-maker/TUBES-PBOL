package com.sportfield.ui;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.JTextArea;

import com.sportfield.model.Payment;
import com.sportfield.model.PaymentMethod;
import com.sportfield.model.Reservation;

public final class DisplayFormat {
    private DisplayFormat() {}

    public static String money(long value) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(value);
    }

    public static String date(LocalDate date) {
        return date.format(
                DateTimeFormatter.ofPattern("d MMM uuuu", Locale.forLanguageTag("id-ID")));
    }

    public static String reservationStatus(Reservation.Status status) {
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> "Menunggu Pembayaran";
            case DIKONFIRMASI -> "Dikonfirmasi";
            case SELESAI -> "Selesai";
            case DIBATALKAN -> "Dibatalkan";
            case KEDALUWARSA -> "Kedaluwarsa";
            case PENGAJUAN_PEMBATALAN -> "Pengajuan pembatalan";
        };
    }

    public static String payment(Payment payment) {
        String method =
                payment.method() == PaymentMethod.TUNAI ? "Tunai" : payment.method() == PaymentMethod.QRIS ? "QRIS" : "Transfer";
        String status =
                switch (payment.status()) {
                    case BELUM_DIBAYAR -> "Belum Dibayar";
                    case LUNAS -> "Lunas";
                    case DIBATALKAN -> "Dibatalkan";
                };
        return method + " / " + status;
    }

    public static String reservationId(String id) {
        return id.length() > 18 ? id.substring(0, 8) + "…" + id.substring(id.length() - 6) : id;
    }

    public static JTextArea text(String value) {
        JTextArea area = new JTextArea(value);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.FONT_BODY);
        return area;
    }
}
