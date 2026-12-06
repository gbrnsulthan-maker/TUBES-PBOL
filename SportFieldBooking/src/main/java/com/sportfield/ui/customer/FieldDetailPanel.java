package com.sportfield.ui.customer;

import com.sportfield.model.SportField;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Halaman detail lapangan olahraga: header ringkas, foto proporsional, dan tata letak dua kolom. */
public class FieldDetailPanel extends JPanel {

    private final JPanel content;
    private SportField field;
    private BufferedImage photo;
    private Runnable onBack;
    private Runnable onBook;

    public FieldDetailPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);

        content = new ScrollableColumn();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(24, 28, 28, 28));

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void setField(SportField field) {
        this.field = field;
        this.photo =
                field == null
                        ? null
                        : FieldVisuals.loadImageOrDefault(
                                field.photoPath(), field.type().name());
        content.removeAll();

        if (this.field == null) {
            JLabel empty = new JLabel("Detail lapangan tidak tersedia.");
            empty.setFont(Theme.FONT_BODY);
            empty.setForeground(Theme.TEXT_SECONDARY);
            content.add(empty);
            content.revalidate();
            content.repaint();
            return;
        }

        // ── 1. Header ──
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);

        JButton backBtn = new JButton("← Kembali");
        backBtn.setFont(Theme.FONT_BODY);
        backBtn.setForeground(Theme.TEXT_SECONDARY);
        backBtn.setContentAreaFilled(false);
        backBtn.setBorderPainted(false);
        backBtn.setFocusPainted(false);
        backBtn.setBorder(new EmptyBorder(0, 0, 10, 8));
        backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backBtn.setAlignmentX(LEFT_ALIGNMENT);
        backBtn.addActionListener(e -> {
            if (onBack != null) onBack.run();
        });
        header.add(backBtn);

        JLabel nameLabel = new JLabel(field.name());
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        nameLabel.setForeground(Theme.TEXT_PRIMARY);
        nameLabel.setAlignmentX(LEFT_ALIGNMENT);
        header.add(nameLabel);
        header.add(Box.createVerticalStrut(4));

        JLabel typeSubtitle = new JLabel(FieldVisuals.capitalize(field.type().name()));
        typeSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        typeSubtitle.setForeground(Theme.TEXT_SECONDARY);
        typeSubtitle.setAlignmentX(LEFT_ALIGNMENT);
        header.add(typeSubtitle);

        content.add(header);
        content.add(Box.createVerticalStrut(18));

        // ── 2. Foto Lapangan Proporsional ──
        JPanel photoBanner = createPhotoBanner();
        photoBanner.setAlignmentX(LEFT_ALIGNMENT);
        content.add(photoBanner);
        content.add(Box.createVerticalStrut(24));

        // ── 3. Dua Kolom Informasi (65% kiri : 35% kanan, gap 28px) ──
        JPanel twoCol = new JPanel(new GridBagLayout());
        twoCol.setOpaque(false);
        twoCol.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 28);
        twoCol.add(buildLeftColumn(field), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 0, 0, 0);
        twoCol.add(buildRightColumn(field), gbc);

        content.add(twoCol);
        content.revalidate();
        content.repaint();
    }

    private JPanel buildLeftColumn(SportField f) {
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        JLabel aboutTitle = new JLabel("Tentang lapangan");
        aboutTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        aboutTitle.setForeground(Theme.TEXT_PRIMARY);
        aboutTitle.setAlignmentX(LEFT_ALIGNMENT);
        left.add(aboutTitle);
        left.add(Box.createVerticalStrut(10));

        String descText =
                f.description().isBlank()
                        ? "Lapangan "
                                + FieldVisuals.capitalize(f.type().name())
                                + " siap digunakan sesuai jam operasional."
                        : f.description();
        JTextArea descArea = DisplayFormat.text(descText);
        descArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        descArea.setForeground(Theme.TEXT_SECONDARY);
        descArea.setAlignmentX(LEFT_ALIGNMENT);
        left.add(descArea);
        left.add(Box.createVerticalStrut(24));

        JLabel infoTitle = new JLabel("Informasi lapangan");
        infoTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        infoTitle.setForeground(Theme.TEXT_PRIMARY);
        infoTitle.setAlignmentX(LEFT_ALIGNMENT);
        left.add(infoTitle);
        left.add(Box.createVerticalStrut(14));

        JPanel infoGrid = new JPanel(new GridLayout(0, 2, 24, 18));
        infoGrid.setOpaque(false);
        infoGrid.setAlignmentX(LEFT_ALIGNMENT);
        infoGrid.add(createInfoItem("Jenis olahraga", FieldVisuals.capitalize(f.type().name())));
        infoGrid.add(createInfoItem("Status lapangan", f.active() ? "Tersedia" : "Nonaktif"));
        infoGrid.add(createInfoItem("Jam buka", f.opening().toString()));
        infoGrid.add(createInfoItem("Jam tutup", f.closing().toString()));
        left.add(infoGrid);

        return left;
    }

    private static JPanel createInfoItem(String label, String value) {
        JPanel item = new JPanel();
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        item.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(Theme.TEXT_SECONDARY);
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 14));
        val.setForeground(Theme.TEXT_PRIMARY);
        val.setAlignmentX(LEFT_ALIGNMENT);

        item.add(lbl);
        item.add(Box.createVerticalStrut(6));
        item.add(val);
        return item;
    }

    private JPanel buildRightColumn(SportField f) {
        CardPanel priceCard = new CardPanel();
        priceCard.setLayout(new BoxLayout(priceCard, BoxLayout.Y_AXIS));
        priceCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel rateCaption = new JLabel("Harga sewa");
        rateCaption.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        rateCaption.setForeground(Theme.TEXT_SECONDARY);
        rateCaption.setAlignmentX(LEFT_ALIGNMENT);
        rateCaption.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        priceCard.add(rateCaption);
        priceCard.add(Box.createVerticalStrut(6));

        JLabel priceLabel = new JLabel("Rp " + DisplayFormat.money(f.hourlyRate()));
        priceLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        priceLabel.setForeground(Theme.PRIMARY);
        priceLabel.setAlignmentX(LEFT_ALIGNMENT);
        priceLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        priceCard.add(priceLabel);
        priceCard.add(Box.createVerticalStrut(2));

        JLabel perHourLabel = new JLabel("per jam");
        perHourLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        perHourLabel.setForeground(Theme.TEXT_SECONDARY);
        perHourLabel.setAlignmentX(LEFT_ALIGNMENT);
        perHourLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        priceCard.add(perHourLabel);
        priceCard.add(Box.createVerticalStrut(14));

        JLabel statusLabel =
                new JLabel(f.active() ? "Tersedia untuk dipesan" : "Lapangan sedang nonaktif");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statusLabel.setForeground(f.active() ? Theme.SUCCESS : Theme.DANGER);
        statusLabel.setAlignmentX(LEFT_ALIGNMENT);
        statusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        priceCard.add(statusLabel);
        priceCard.add(Box.createVerticalStrut(16));

        RoundedButton bookButton =
                new RoundedButton("Pesan lapangan", RoundedButton.Style.PRIMARY);
        bookButton.setEnabled(f.active());
        bookButton.setPreferredSize(new Dimension(0, 42));
        bookButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        bookButton.setAlignmentX(LEFT_ALIGNMENT);
        bookButton.addActionListener(e -> {
            if (onBook != null) onBook.run();
        });
        priceCard.add(bookButton);
        priceCard.add(Box.createVerticalStrut(12));

        JTextArea note =
                DisplayFormat.text("Pilih tanggal dan jam bermain pada tahap berikutnya.");
        note.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        note.setForeground(Theme.TEXT_SECONDARY);
        note.setAlignmentX(LEFT_ALIGNMENT);
        priceCard.add(note);

        return priceCard;
    }

    private JPanel createPhotoBanner() {
        JPanel banner =
                new JPanel() {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        super.paintComponent(graphics);
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setRenderingHint(
                                RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                        int w = getWidth();
                        int h = getHeight();
                        Shape clip = new RoundRectangle2D.Float(0, 0, w, h, 14, 14);
                        g.setClip(clip);

                        if (photo != null) {
                            double scale =
                                    Math.max(
                                            (double) w / photo.getWidth(),
                                            (double) h / photo.getHeight());
                            int dw = (int) Math.ceil(photo.getWidth() * scale);
                            int dh = (int) Math.ceil(photo.getHeight() * scale);
                            g.drawImage(
                                    photo,
                                    (w - dw) / 2,
                                    (h - dh) / 2,
                                    dw,
                                    dh,
                                    null);
                        } else {
                            g.setColor(new Color(241, 245, 249));
                            g.fillRect(0, 0, w, h);
                            g.setColor(Theme.TEXT_SECONDARY);
                            g.setFont(Theme.FONT_BODY);
                            String msg = "Foto tidak tersedia";
                            FontMetrics fm = g.getFontMetrics();
                            g.drawString(
                                    msg,
                                    (w - fm.stringWidth(msg)) / 2,
                                    (h + fm.getAscent() - fm.getDescent()) / 2);
                        }
                        g.dispose();
                    }
                };
        banner.setOpaque(false);
        banner.setPreferredSize(new Dimension(0, 260));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        return banner;
    }

    public SportField getField() {
        return field;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    public void setOnBook(Runnable onBook) {
        this.onBook = onBook;
    }

    private static class ScrollableColumn extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
