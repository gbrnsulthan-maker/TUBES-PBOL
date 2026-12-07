package com.sportfield.ui.components;

import com.sportfield.ui.Theme;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * Helper visual untuk lapangan: warna dan emoji per jenis olahraga, pemuat foto, thumbnail, serta
 * styling combo box yang dipakai ManageFieldPanel dan AddFieldPanel.
 */
public final class FieldVisuals {

    private static final Map<String, Icon> ICON_CACHE = new HashMap<>();

    private FieldVisuals() {}

    // ── Warna & emoji per jenis (sama dengan FieldListPanel) ──

    public static Color colorFor(String type) {
        if (type == null) return Theme.PRIMARY;
        String key = type.trim().toLowerCase();
        return switch (key) {
            case "badminton", "table tennis", "squash" -> new Color(59, 130, 246);
            case "futsal", "mini soccer", "sepak bola" -> new Color(34, 197, 94);
            case "basketball", "volleyball", "boxing", "martial arts" -> new Color(249, 115, 22);
            case "tennis", "padel", "archery" -> new Color(139, 92, 246);
            case "swimming" -> new Color(14, 165, 233);
            case "gym & fitness", "bowling" -> new Color(236, 72, 153);
            default -> Theme.PRIMARY;
        };
    }

    public static String emojiFor(String type) {
        if (type == null || type.isBlank()) return "SPORT";
        return type.trim().toUpperCase();
    }

    /** Mengubah "BADMINTON" -> "Badminton", "MINI SOCCER" -> "Mini Soccer", "Gym & Fitness" -> "Gym & Fitness". */
    public static String capitalize(String s) {
        if (s == null || s.isBlank()) return "";
        String trimmed = s.trim();
        String[] words = trimmed.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (i > 0) out.append(' ');
            String w = words[i];
            if (w.length() == 1) {
                out.append(w.toUpperCase());
            } else {
                out.append(Character.toUpperCase(w.charAt(0)))
                        .append(w.substring(1).toLowerCase());
            }
        }
        return out.toString();
    }

    // ── Foto ──

    public static String defaultPhotoFor(String type) {
        if (type == null) return "classpath:/images/futsal.jpg";
        return switch (type.trim().toLowerCase()) {
            case "futsal" -> "classpath:/images/futsal.jpg";
            case "mini soccer" -> "classpath:/images/fields/northside-mini-soccer.jpg";
            case "sepak bola" -> "classpath:/images/fields/medan-football-center.jpg";
            case "badminton" -> "classpath:/images/badminton.jpg";
            case "basketball" -> "classpath:/images/basketball.jpg";
            case "volleyball" -> "classpath:/images/fields/victory-volleyball-court.jpg";
            case "tennis" -> "classpath:/images/tennis.jpg";
            case "table tennis" -> "classpath:/images/fields/medan-table-tennis-arena.jpg";
            case "padel" -> "classpath:/images/fields/medan-padel-club.jpg";
            case "squash" -> "classpath:/images/fields/elite-squash-arena.jpg";
            case "swimming" -> "classpath:/images/fields/blue-wave-swimming-pool.jpg";
            case "boxing" -> "classpath:/images/fields/medan-boxing-arena.jpg";
            case "martial arts" -> "classpath:/images/fields/medan-martial-arts-dojo.jpg";
            case "gym & fitness" -> "classpath:/images/fields/prime-fitness-center.jpg";
            case "bowling" -> "classpath:/images/fields/strike-bowling-center.jpg";
            case "archery" -> "classpath:/images/fields/medan-archery-club.jpg";
            default -> "classpath:/images/futsal.jpg";
        };
    }

    /** Prioritas: (1) foto tersimpan/admin, (2) foto bawaan jenis olahraga, (3) null. */
    public static BufferedImage loadImageOrDefault(String path, String type) {
        BufferedImage img = loadImage(path);
        if (img != null) return img;
        return loadImage(defaultPhotoFor(type));
    }

    /** Membaca gambar dari path atau classpath. Mengembalikan null jika tidak valid. */
    public static BufferedImage loadImage(String path) {
        if (path == null || path.isEmpty()) return null;
        try {
            if (path.startsWith("classpath:")) {
                String res = path.substring("classpath:".length());
                try (var in = FieldVisuals.class.getResourceAsStream(res)) {
                    return in == null ? null : ImageIO.read(in);
                }
            }
            File f = com.sportfield.database.AppPaths.photo(path).toFile();
            if (f.isFile()) return ImageIO.read(f);
        } catch (IOException ignored) {
            // file rusak: dianggap tidak ada foto
        }
        return null;
    }

    /** Memotong gambar agar memenuhi ukuran w x h (mode "cover") dengan sudut membulat. */
    public static BufferedImage roundedCover(BufferedImage src, int w, int h, int arc) {
        BufferedImage out =
                new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        drawCover(g, src, 0, 0, out.getWidth(), out.getHeight(), arc, 0.5, 0.5);
        g.dispose();
        return out;
    }

    /** Menggambar crop "cover" membulat dengan titik fokus yang dapat diatur. */
    public static void drawCover(
            Graphics2D graphics,
            BufferedImage src,
            int x,
            int y,
            int w,
            int h,
            int arc,
            double focusX,
            double focusY) {
        Objects.requireNonNull(src, "src");
        if (w <= 0 || h <= 0) return;

        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.clip(new RoundRectangle2D.Float(x, y, w, h, arc, arc));

        double scale = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int dw = (int) Math.ceil(src.getWidth() * scale);
        int dh = (int) Math.ceil(src.getHeight() * scale);
        double cropX = Math.max(0, Math.min(1, focusX));
        double cropY = Math.max(0, Math.min(1, focusY));
        int dx = x + (int) Math.round((w - dw) * cropX);
        int dy = y + (int) Math.round((h - dh) * cropY);
        g.drawImage(src, dx, dy, dw, dh, null);
        g.dispose();
    }

    /**
     * Thumbnail lapangan. Memakai foto jika ada, jika tidak memakai blok warna dengan emoji sesuai
     * jenis olahraga.
     */
    public static Icon thumbnail(String path, String type, int w, int h, int arc) {
        String key = (path == null ? "" : path) + "|" + (type == null ? "" : type) + "|" + w + "x" + h + "|" + arc;
        Icon cached = ICON_CACHE.get(key);
        if (cached != null) return cached;

        BufferedImage photo = loadImageOrDefault(path, type);
        BufferedImage img;
        if (photo != null) {
            img = roundedCover(photo, w, h, arc);
        } else {
            img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(241, 245, 249));
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
            g.setColor(Theme.TEXT_SECONDARY);
            g.setFont(Theme.FONT_SMALL);
            String msg = "Foto tidak tersedia";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(msg, (w - fm.stringWidth(msg)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
        Icon icon = new ImageIcon(img);
        ICON_CACHE.put(key, icon);
        return icon;
    }

    // ── Combo box ──

    /** Gaya combo box yang sama dengan filter di FieldListPanel. */
    public static void styleCombo(JComboBox<String> combo) {
        combo.setFont(Theme.FONT_BODY);
        combo.setBackground(Theme.BG_WHITE);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER, 1),
                        BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        combo.setRenderer(
                new DefaultListCellRenderer() {
                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> list,
                            Object value,
                            int index,
                            boolean isSelected,
                            boolean cellHasFocus) {
                        JLabel label =
                                (JLabel)
                                        super.getListCellRendererComponent(
                                                list, value, index, isSelected, cellHasFocus);
                        label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                        label.setFont(Theme.FONT_BODY);
                        if (isSelected) {
                            label.setBackground(Theme.PRIMARY_LIGHT);
                            label.setForeground(Theme.PRIMARY);
                        } else {
                            label.setBackground(Theme.BG_WHITE);
                            label.setForeground(Theme.TEXT_PRIMARY);
                        }
                        return label;
                    }
                });
    }
}
