package com.sportfield.ui.customer;

import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

/** Detail lapangan yang dibuka dari katalog; booking dimulai dari sini. */
public class FieldDetailPanel extends JPanel {
    private final JLabel fieldName = new JLabel();
    private final JLabel sport = new JLabel();
    private final JLabel status = new JLabel();
    private final JLabel price = new JLabel();
    private final JLabel hours = new JLabel();
    private final JLabel location = new JLabel();
    private final JLabel surface = new JLabel();
    private final JLabel visualMessage = new JLabel("", SwingConstants.CENTER);
    private final JPanel visual = new JPanel(new BorderLayout());
    private final JLabel photo = new JLabel();
    private final JTextArea description = createInfoArea();
    private final JTextArea facilities = createInfoArea();
    private final RoundedButton bookButton =
            new RoundedButton("Booking Lapangan Ini", RoundedButton.Style.PRIMARY);
    private final JButton backButton =
            new RoundedButton("Kembali", RoundedButton.Style.OUTLINE);
    private Runnable onBook;
    private Runnable onBack;
    private String currentPhotoPath;
    private String currentSport;
    private int renderedPhotoWidth;

    public FieldDetailPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(20, 28, 20, 28));

        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        backButton.setAlignmentX(LEFT_ALIGNMENT);
        backButton.addActionListener(e -> {
            if (onBack != null) onBack.run();
        });
        page.add(backButton);
        page.add(Box.createVerticalStrut(16));

        JLabel title = new JLabel("Detail Lapangan");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Pastikan lapangan dan jadwal sesuai sebelum booking.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        page.add(title);
        page.add(Box.createVerticalStrut(5));
        page.add(subtitle);
        page.add(Box.createVerticalStrut(18));

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 18, 18));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        visual.setOpaque(false);
        visual.setPreferredSize(new Dimension(680, 382));
        visual.setMinimumSize(new Dimension(0, 170));
        visual.setMaximumSize(new Dimension(860, 484));
        visual.setAlignmentX(CENTER_ALIGNMENT);
        photo.setHorizontalAlignment(SwingConstants.CENTER);
        visual.add(photo, BorderLayout.CENTER);
        visualMessage.setFont(Theme.FONT_BODY);
        visualMessage.setForeground(Theme.TEXT_SECONDARY);
        visual.add(visualMessage, BorderLayout.SOUTH);
        visual.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                updatePhoto();
            }
        });
        card.add(visual);
        card.add(Box.createVerticalStrut(18));

        fieldName.setFont(new Font("Segoe UI", Font.BOLD, 24));
        fieldName.setForeground(Theme.TEXT_PRIMARY);
        fieldName.setAlignmentX(LEFT_ALIGNMENT);
        card.add(fieldName);
        card.add(Box.createVerticalStrut(5));

        JPanel categoryStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        categoryStatus.setOpaque(false);
        categoryStatus.setAlignmentX(LEFT_ALIGNMENT);
        sport.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        sport.setForeground(Theme.PRIMARY);
        status.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        categoryStatus.add(sport);
        categoryStatus.add(status);
        card.add(categoryStatus);
        card.add(Box.createVerticalStrut(12));

        styleSecondary(location);
        styleSecondary(surface);
        styleSecondary(hours);
        location.setAlignmentX(LEFT_ALIGNMENT);
        surface.setAlignmentX(LEFT_ALIGNMENT);
        hours.setAlignmentX(LEFT_ALIGNMENT);
        card.add(location);
        card.add(Box.createVerticalStrut(5));
        card.add(surface);
        card.add(Box.createVerticalStrut(5));
        card.add(hours);
        card.add(Box.createVerticalStrut(12));

        price.setFont(new Font("Segoe UI", Font.BOLD, 20));
        price.setForeground(Theme.PRIMARY);
        price.setAlignmentX(LEFT_ALIGNMENT);
        card.add(price);
        card.add(Box.createVerticalStrut(14));

        card.add(sectionLabel("Deskripsi"));
        card.add(createTextScroll(description));
        card.add(Box.createVerticalStrut(10));
        card.add(sectionLabel("Fasilitas"));
        card.add(createTextScroll(facilities));
        card.add(Box.createVerticalStrut(16));

        bookButton.setPreferredSize(new Dimension(230, 44));
        bookButton.setMaximumSize(new Dimension(250, 44));
        bookButton.setAlignmentX(LEFT_ALIGNMENT);
        bookButton.addActionListener(e -> {
            if (onBook != null) onBook.run();
        });
        card.add(bookButton);
        page.add(card);

        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Theme.BG_MAIN);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        setLoading();
    }

    private static JTextArea createInfoArea() {
        JTextArea area = new JTextArea(3, 40);
        area.setFont(Theme.FONT_BODY);
        area.setForeground(Theme.TEXT_SECONDARY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setBorder(new EmptyBorder(4, 0, 4, 0));
        return area;
    }

    private JScrollPane createTextScroll(JTextArea area) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.setPreferredSize(new Dimension(0, 78));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        scroll.setAlignmentX(LEFT_ALIGNMENT);
        return scroll;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD));
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private void styleSecondary(JLabel label) {
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_SECONDARY);
    }

    private void updatePhoto() {
        if (currentSport == null) return;
        int width = Math.min(860, Math.max(240, visual.getWidth()));
        if (width == renderedPhotoWidth) return;
        renderedPhotoWidth = width;
        int height = width * 9 / 16;
        photo.setIcon(FieldVisuals.thumbnail(currentPhotoPath, currentSport, width, height, 12));
        visual.setPreferredSize(new Dimension(width, height));
        visual.revalidate();
    }

    public void setLoading() {
        fieldName.setText("Memuat detail lapangan...");
        sport.setText("");
        status.setText("");
        price.setText("");
        location.setText("");
        surface.setText("");
        hours.setText("");
        description.setText("");
        facilities.setText("");
        currentPhotoPath = null;
        currentSport = null;
        photo.setIcon(null);
        visualMessage.setText("");
        bookButton.setEnabled(false);
    }

    public void setError(String message) {
        setLoading();
        fieldName.setText("Detail tidak dapat dimuat");
        visualMessage.setText(message == null ? "Periksa koneksi database lalu coba lagi." : message);
    }

    public void setField(String[] data) {
        if (data == null || data.length < 7) {
            setError("Data lapangan tidak tersedia.");
            return;
        }

        fieldName.setText(textOr(data[1], "Lapangan"));
        currentSport = textOr(data[2], "Olahraga");
        sport.setText(currentSport.toUpperCase(Locale.ROOT));
        String fieldStatus = data.length > 11 ? data[11] : "ACTIVE";
        boolean available = fieldStatus == null || fieldStatus.isBlank()
                || "ACTIVE".equalsIgnoreCase(fieldStatus)
                || "TERSEDIA".equalsIgnoreCase(fieldStatus);
        status.setText(available ? "Tersedia" : "Tidak tersedia");
        status.setForeground(available ? Theme.SUCCESS : Theme.DANGER);
        location.setText("Lokasi: " + textOr(data.length > 8 ? data[8] : null,
                "Belum diatur"));
        surface.setText("Tipe lapangan: " + textOr(data.length > 9 ? data[9] : null,
                "Belum diatur"));
        String opening = data.length > 4 ? data[4] : null;
        String closing = data.length > 5 ? data[5] : null;
        hours.setText(opening == null || opening.isBlank() || closing == null || closing.isBlank()
                ? "Jadwal operasional belum tersedia."
                : "Jam operasional: " + opening + " - " + closing);
        price.setText(formatPrice(data[3]));
        description.setText(textOr(data.length > 6 ? data[6] : null,
                "Deskripsi belum tersedia."));
        facilities.setText(textOr(data.length > 7 ? data[7] : null,
                "Informasi fasilitas belum tersedia."));
        currentPhotoPath = data.length > 10 ? data[10] : null;
        renderedPhotoWidth = 0;
        visualMessage.setText("");
        bookButton.setEnabled(available && parsePrice(data[3]) > 0);
        updatePhoto();
        revalidate();
        repaint();
    }

    private String formatPrice(String rawPrice) {
        double value = parsePrice(rawPrice);
        if (value <= 0) return "Harga belum tersedia";
        return "Rp " + NumberFormat.getInstance(new Locale("id", "ID")).format(value) + " / jam";
    }

    private double parsePrice(String rawPrice) {
        if (rawPrice == null) return 0;
        try {
            return Double.parseDouble(rawPrice.replace(".", "").replace(",", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String textOr(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    public void setOnBook(Runnable callback) {
        onBook = callback;
    }

    public void setOnBack(Runnable callback) {
        onBack = callback;
    }
}
