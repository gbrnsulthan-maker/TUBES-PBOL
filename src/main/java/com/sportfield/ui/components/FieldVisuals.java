package com.sportfield.ui.components;

import com.sportfield.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Helper visual untuk lapangan: warna dan ikon per jenis olahraga,
 * pemuat foto, thumbnail, serta styling combo box yang dipakai
 * ManageFieldPanel dan AddFieldPanel.
 */
public final class FieldVisuals {

    private static final Map<String, Icon> ICON_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Optional<BufferedImage>> IMAGE_CACHE = new ConcurrentHashMap<>();

    private FieldVisuals() {}

    // ── Warna & ikon per jenis (sama dengan FieldListPanel) ──

    public static Color colorFor(String type) {
        if (type == null) return Theme.PRIMARY;
        switch (type.toLowerCase(Locale.ROOT)) {
            case "badminton":  return new Color(59, 130, 246);
            case "futsal":     return new Color(34, 197, 94);
            case "basketball": return new Color(249, 115, 22);
            case "tennis":     return new Color(139, 92, 246);
            default:           return Theme.PRIMARY;
        }
    }

    public static IconManager.Name iconFor(String type) {
        if (type == null) return IconManager.Name.FIELD;
        switch (type.toLowerCase(Locale.ROOT)) {
            case "badminton":  return IconManager.Name.BADMINTON;
            case "futsal":     return IconManager.Name.SOCCER;
            case "basketball": return IconManager.Name.BASKETBALL;
            case "tennis":     return IconManager.Name.TENNIS;
            default:           return IconManager.Name.FIELD;
        }
    }

    /** Mengubah "BADMINTON" menjadi "Badminton". */
    public static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return s.substring(0, 1).toUpperCase(Locale.ROOT)
                + s.substring(1).toLowerCase(Locale.ROOT);
    }

    // ── Foto ──

    /** Membaca gambar dari path. Mengembalikan null jika path kosong atau file tidak valid. */
    public static BufferedImage loadImage(String path) {
        if (path == null || path.isBlank()) return null;
        return IMAGE_CACHE.computeIfAbsent(path, FieldVisuals::readImage).orElse(null);
    }

    public static void invalidateImage(String path) {
        if (path != null) {
            IMAGE_CACHE.remove(path);
            ICON_CACHE.keySet().removeIf(key -> key.startsWith(path + "|"));
        }
    }

    private static Optional<BufferedImage> readImage(String path) {
        try {
            Path imagePath = Path.of(path);
            if (!imagePath.isAbsolute()) {
                imagePath = Path.of(System.getProperty("user.dir")).resolve(imagePath).normalize();
            }
            if (!Files.isRegularFile(imagePath)) return Optional.empty();
            BufferedImage image = ImageIO.read(imagePath.toFile());
            return Optional.ofNullable(image);
        } catch (IOException | SecurityException | InvalidPathException ex) {
            return Optional.empty();
        }
    }

    /**
     * Memotong gambar agar memenuhi ukuran w x h (mode "cover") dengan sudut membulat.
     */
    public static BufferedImage roundedCover(BufferedImage src, int w, int h, int arc) {
        BufferedImage out = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
        g.setComposite(AlphaComposite.SrcIn);

        double scale = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int dw = (int) Math.ceil(src.getWidth() * scale);
        int dh = (int) Math.ceil(src.getHeight() * scale);
        Image scaled = src.getScaledInstance(dw, dh, Image.SCALE_SMOOTH);
        g.drawImage(scaled, (w - dw) / 2, (h - dh) / 2, null);
        g.dispose();
        return out;
    }

    public static JComponent photoView(String path, String type, int arc) {
        return new JComponent() {
            private BufferedImage source = loadImage(path);
            private BufferedImage rendered;
            private int renderedWidth = -1;
            private int renderedHeight = -1;

            {
                setOpaque(false);
                setPreferredSize(new Dimension(320, 180));
                setMinimumSize(new Dimension(0, 150));
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                int width = getWidth();
                int height = getHeight();
                if (width <= 0 || height <= 0) return;
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                if (source == null) {
                    thumbnail(null, type, width, height, arc)
                            .paintIcon(this, g, 0, 0);
                } else {
                    if (rendered == null || renderedWidth != width || renderedHeight != height) {
                        rendered = roundedCover(source, width, height, arc);
                        renderedWidth = width;
                        renderedHeight = height;
                    }
                    g.drawImage(rendered, 0, 0, null);
                }
                g.setColor(Theme.BORDER);
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, width - 1, height - 1, arc, arc));
                g.dispose();
            }
        };
    }

    private static Color fallbackColor(String type) {
        if (type == null) return new Color(231, 243, 235);
        String key = type.toLowerCase(Locale.ROOT);
        if (key.contains("badminton")) return new Color(232, 242, 255);
        if (key.contains("basket")) return new Color(255, 238, 221);
        if (key.contains("tennis") || key.contains("padel")) return new Color(236, 242, 215);
        if (key.contains("swimming")) return new Color(220, 244, 248);
        if (key.contains("boxing") || key.contains("martial")) return new Color(248, 230, 230);
        if (key.contains("bowling")) return new Color(238, 233, 248);
        if (key.contains("gym") || key.contains("fitness")) return new Color(232, 238, 234);
        if (key.contains("archery")) return new Color(242, 237, 220);
        return new Color(231, 243, 235);
    }

    /**
     * Thumbnail lapangan. Memakai foto jika ada, atau ilustrasi kategori saat foto belum tersedia.
     */
    public static Icon thumbnail(String path, String type, int w, int h, int arc) {
        String key = path + "|" + type + "|" + w + "x" + h;
        Icon cached = ICON_CACHE.get(key);
        if (cached != null) return cached;

        BufferedImage photo = loadImage(path);
        BufferedImage img;
        if (photo != null) {
            img = roundedCover(photo, w, h, arc);
        } else {
            img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color background = fallbackColor(type);
            g.setColor(background);
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));
            paintFallback(g, type, w, h);
            g.dispose();
        }
        Icon icon = new ImageIcon(img);
        ICON_CACHE.put(key, icon);
        return icon;
    }

    private static void paintFallback(Graphics2D g, String type, int width, int height) {
        String key = type == null ? "" : type.toLowerCase(Locale.ROOT);
        g.setStroke(new BasicStroke(Math.max(1.5f, width / 120f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.PRIMARY);

        if (key.contains("swimming")) {
            g.drawRoundRect(width / 8, height / 5, width * 3 / 4, height * 3 / 5, 18, 18);
            for (int x = width / 3; x < width * 3 / 4; x += width / 5) {
                g.drawLine(x, height / 5, x, height * 4 / 5);
            }
            for (int y = height / 3; y < height * 3 / 4; y += height / 5) {
                g.drawArc(width / 4, y - 6, width / 6, 12, 0, 180);
                g.drawArc(width / 2, y - 6, width / 6, 12, 0, 180);
            }
        } else if (key.contains("boxing") || key.contains("martial")) {
            g.drawRect(width / 5, height / 4, width * 3 / 5, height / 2);
            g.drawLine(width / 5, height / 3, width * 4 / 5, height / 3);
            g.drawLine(width / 5, height / 2, width * 4 / 5, height / 2);
            g.drawLine(width / 5, height * 2 / 3, width * 4 / 5, height * 2 / 3);
            g.drawLine(width / 4, height / 4, width / 3, height / 6);
            g.drawLine(width * 3 / 4, height / 4, width * 2 / 3, height / 6);
        } else if (key.contains("bowling")) {
            g.drawRoundRect(width / 3, height / 8, width / 3, height * 3 / 4, 18, 18);
            g.drawLine(width / 2, height / 4, width / 2, height * 3 / 4);
            for (int i = -1; i <= 1; i++) {
                g.drawOval(width / 2 + i * width / 12 - 5, height / 5, 10, 14);
            }
            g.drawOval(width / 2 - 10, height * 2 / 3, 20, 20);
        } else if (key.contains("archery")) {
            g.drawOval(width / 2 - height / 3, height / 2 - height / 3,
                    height * 2 / 3, height * 2 / 3);
            g.drawOval(width / 2 - height / 5, height / 2 - height / 5,
                    height * 2 / 5, height * 2 / 5);
            g.drawOval(width / 2 - height / 14, height / 2 - height / 14,
                    height / 7, height / 7);
            g.drawLine(width / 8, height / 2, width / 2, height / 2);
        } else if (key.contains("gym") || key.contains("fitness")) {
            g.drawLine(width / 4, height / 2, width * 3 / 4, height / 2);
            g.drawRoundRect(width / 5, height / 3, width / 10, height / 3, 6, 6);
            g.drawRoundRect(width * 13 / 20, height / 3, width / 10, height / 3, 6, 6);
            g.drawLine(width / 3, height / 4, width / 3, height * 3 / 4);
            g.drawLine(width * 2 / 3, height / 4, width * 2 / 3, height * 3 / 4);
        } else if (key.contains("basket")) {
            drawCourt(g, width, height);
            g.drawArc(width / 10, height / 3, width / 5, height / 3, -90, 180);
            g.drawArc(width * 7 / 10, height / 3, width / 5, height / 3, 90, 180);
            g.drawLine(width / 10, height / 3, width / 10, height * 2 / 3);
            g.drawLine(width * 9 / 10, height / 3, width * 9 / 10, height * 2 / 3);
        } else if (key.contains("badminton")) {
            g.drawRoundRect(width / 6, height / 8, width * 2 / 3, height * 3 / 4, 6, 6);
            g.drawLine(width / 2, height / 8, width / 2, height * 7 / 8);
            g.drawLine(width / 6, height / 2, width * 5 / 6, height / 2);
            g.drawLine(width / 3, height / 8, width / 3, height * 7 / 8);
            g.drawLine(width * 2 / 3, height / 8, width * 2 / 3, height * 7 / 8);
            g.drawLine(width / 2, height / 3, width * 3 / 5, height / 5);
            g.drawLine(width * 3 / 5, height / 5, width * 7 / 10, height / 4);
        } else if (key.contains("table tennis")) {
            g.drawRoundRect(width / 5, height / 3, width * 3 / 5, height / 3, 8, 8);
            g.drawLine(width / 2, height / 3, width / 2, height * 2 / 3);
            g.drawLine(width / 5, height / 2, width * 4 / 5, height / 2);
            g.drawLine(width / 4, height * 2 / 3, width / 4, height * 3 / 4);
            g.drawLine(width * 3 / 4, height * 2 / 3, width * 3 / 4, height * 3 / 4);
        } else if (key.contains("tennis") || key.contains("padel") || key.contains("squash")
                || key.contains("volleyball")) {
            g.drawRoundRect(width / 8, height / 8, width * 3 / 4, height * 3 / 4, 6, 6);
            g.drawLine(width / 2, height / 8, width / 2, height * 7 / 8);
            g.drawLine(width / 8, height / 2, width * 7 / 8, height / 2);
            if (key.contains("volleyball")) {
                g.drawLine(width / 8, height * 2 / 5, width * 7 / 8, height * 2 / 5);
                g.drawLine(width / 8, height * 3 / 5, width * 7 / 8, height * 3 / 5);
            } else if (key.contains("squash")) {
                g.drawLine(width / 8, height / 4, width * 7 / 8, height / 4);
            } else {
                g.drawLine(width / 8, height / 2 - 3, width * 7 / 8, height / 2 - 3);
            }
        } else if (key.contains("futsal") || key.contains("soccer") || key.contains("mini soccer")) {
            drawCourt(g, width, height);
            g.drawRect(width / 10, height / 3, width / 8, height / 3);
            g.drawRect(width * 31 / 40, height / 3, width / 8, height / 3);
        } else {
            drawCourt(g, width, height);
        }

        g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(11, height / 12)));
        g.setColor(new Color(16, 61, 43, 150));
        String label = type == null || type.isBlank() ? "SPORTFIELD" : type.toUpperCase(Locale.ROOT);
        FontMetrics metrics = g.getFontMetrics();
        int textWidth = Math.min(metrics.stringWidth(label), width - 20);
        if (textWidth > 0) g.drawString(label, (width - metrics.stringWidth(label)) / 2,
                height - Math.max(12, height / 14));
    }

    private static void drawCourt(Graphics2D g, int width, int height) {
        g.drawRoundRect(width / 10, height / 8, width * 4 / 5, height * 3 / 4, 12, 12);
        g.drawLine(width / 2, height / 8, width / 2, height * 7 / 8);
        g.drawOval(width / 2 - height / 6, height / 2 - height / 6,
                height / 3, height / 3);
        g.drawRect(width / 10, height / 3, width / 8, height / 3);
        g.drawRect(width * 31 / 40, height / 3, width / 8, height / 3);
    }

    // ── Combo box ──

    /** Gaya combo box yang sama dengan filter di FieldListPanel. */
    public static void styleCombo(JComboBox<String> combo) {
        combo.setFont(Theme.FONT_BODY);
        combo.setBackground(Theme.BG_WHITE);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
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
