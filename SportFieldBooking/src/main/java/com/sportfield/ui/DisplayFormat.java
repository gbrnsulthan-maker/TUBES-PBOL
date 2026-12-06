package com.sportfield.ui;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.JTextArea;

public final class DisplayFormat {
    private DisplayFormat() {}

    public static String money(long value) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(value);
    }

    public static String date(LocalDate date) {
        return date.format(
                DateTimeFormatter.ofPattern("d MMM uuuu", Locale.forLanguageTag("id-ID")));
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
