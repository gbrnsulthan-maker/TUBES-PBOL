package com.sportfield.ui.customer;

import com.sportfield.model.SportField;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Halaman detail lapangan dengan galeri foto, informasi, dan aksi reservasi. */
public class FieldDetailPanel extends JPanel {

    private static final Color PRIMARY = new Color(23, 99, 62);
    private static final Color RESERVATION_BG = new Color(239, 246, 241);
    private static final Color INFO_BG = new Color(245, 247, 245);
    private static final Color TEXT_PRIMARY = new Color(32, 36, 32);
    private static final Color TEXT_SECONDARY = new Color(104, 113, 107);
    private static final Color BORDER = new Color(227, 231, 228);
    private static final DateTimeFormatter HOUR_FORMAT =
            DateTimeFormatter.ofPattern("HH.mm");
    private static final Pattern DIMENSIONS =
            Pattern.compile("(?i)(\\d+(?:[.,]\\d+)?)\\s*[x×]\\s*(\\d+(?:[.,]\\d+)?)\\s*(?:m|meter)?\\b");

    private final ScrollableColumn content;
    private final JScrollPane scrollPane;
    private SportField field;
    private BufferedImage photo;
    private List<SportField> catalogFields = List.of();
    private JPanel recommendationCards;
    private Runnable onBack;
    private Runnable onBook;

    public FieldDetailPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);

        content = new ScrollableColumn();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(10, 28, 18, 28));

        scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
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
        render();
        SwingUtilities.invokeLater(() -> scrollPane.getVerticalScrollBar().setValue(0));
    }

    public void setCatalogFields(List<SportField> fields) {
        catalogFields = List.copyOf(fields);
    }

    private void render() {
        content.removeAll();
        recommendationCards = null;

        if (field == null) {
            JLabel empty = new JLabel("Detail lapangan tidak tersedia.");
            empty.setFont(Theme.FONT_BODY);
            empty.setForeground(TEXT_SECONDARY);
            content.add(empty);
        } else {
            content.add(buildHeader());
            content.add(Box.createVerticalStrut(8));
            content.add(buildPhotoGallery());
            content.add(Box.createVerticalStrut(16));
            content.add(buildMainContent());

            JPanel recommendations = buildRecommendations();
            if (recommendations != null) {
                content.add(Box.createVerticalStrut(12));
                content.add(recommendations);
            }
        }

        content.revalidate();
        content.repaint();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);

        JButton backButton = new JButton("← Kembali ke katalog");
        backButton.setFont(Theme.FONT_BODY);
        backButton.setForeground(PRIMARY);
        backButton.setContentAreaFilled(false);
        backButton.setBorderPainted(false);
        backButton.setFocusPainted(false);
        backButton.setBorder(new EmptyBorder(0, 0, 4, 0));
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.setAlignmentX(LEFT_ALIGNMENT);
        backButton.addActionListener(e -> {
            if (onBack != null) onBack.run();
        });
        header.add(backButton);

        JLabel name = new JLabel(field.name());
        name.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 28f));
        name.setForeground(TEXT_PRIMARY);
        name.setAlignmentX(LEFT_ALIGNMENT);
        header.add(name);
        header.add(Box.createVerticalStrut(4));

        String metadata =
                FieldVisuals.capitalize(field.type().name())
                        + "  ·  "
                        + sizeText(field.description())
                        + "  ·  "
                        + operatingHours(field);
        JLabel subtitle = new JLabel(metadata);
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        header.add(subtitle);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        return header;
    }

    private JPanel buildPhotoGallery() {
        JPanel gallery = new JPanel(new GridBagLayout());
        gallery.setOpaque(false);
        gallery.setAlignmentX(LEFT_ALIGNMENT);
        gallery.setPreferredSize(new Dimension(0, 180));
        gallery.setMinimumSize(new Dimension(0, 160));
        gallery.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

        PhotoView mainPhoto = new PhotoView(photo, 0.5, 0.53, 14);
        PhotoView upperDetail = new PhotoView(photo, 0.68, 0.27, 14);
        PhotoView lowerDetail = new PhotoView(photo, 0.64, 0.73, 14);

        JPanel detailPhotos = new JPanel(new GridLayout(2, 1, 0, 10));
        detailPhotos.setOpaque(false);
        detailPhotos.add(upperDetail);
        detailPhotos.add(lowerDetail);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.gridx = 0;
        gbc.weightx = 0.68;
        gbc.insets = new Insets(0, 0, 0, 10);
        gallery.add(mainPhoto, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.32;
        gbc.insets = new Insets(0, 0, 0, 0);
        gallery.add(detailPhotos, gbc);
        return gallery;
    }

    private JPanel buildMainContent() {
        JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        columns.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        JPanel leftColumn = buildLeftColumn();
        Dimension leftSize = leftColumn.getPreferredSize();
        leftColumn.setPreferredSize(new Dimension(0, leftSize.height));
        leftColumn.setMinimumSize(new Dimension(0, 0));

        CardPanel reservationCard = buildReservationCard();
        Dimension reservationSize = reservationCard.getPreferredSize();
        reservationCard.setPreferredSize(new Dimension(0, reservationSize.height));
        reservationCard.setMinimumSize(new Dimension(0, 0));

        gbc.gridx = 0;
        gbc.weightx = 0.63;
        gbc.insets = new Insets(0, 0, 0, 20);
        columns.add(leftColumn, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.37;
        gbc.insets = new Insets(0, 0, 0, 0);
        columns.add(reservationCard, gbc);
        return columns;
    }

    private JPanel buildLeftColumn() {
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);
        left.setAlignmentX(LEFT_ALIGNMENT);

        CardPanel about = sectionCard("Tentang lapangan");
        JTextArea description = DisplayFormat.text(aboutText(field));
        description.setFont(Theme.FONT_BODY);
        description.setForeground(TEXT_SECONDARY);
        description.setAlignmentX(LEFT_ALIGNMENT);
        description.setRows(
                wrappedRows(
                        description.getText(),
                        description.getFontMetrics(description.getFont()),
                        descriptionTextWidth()));
        description.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, description.getPreferredSize().height));
        about.add(description);
        left.add(about);
        left.add(Box.createVerticalStrut(10));

        CardPanel information = sectionCard("Informasi lapangan");
        information.setBorder(new EmptyBorder(10, 16, 10, 16));
        CardPanel infoGrid = new CardPanel(12, false, false);
        infoGrid.setBackground(INFO_BG);
        infoGrid.setLayout(new GridLayout(3, 2, 12, 6));
        infoGrid.setBorder(new EmptyBorder(7, 10, 7, 10));
        infoGrid.setAlignmentX(LEFT_ALIGNMENT);
        infoGrid.add(createInfoItem("Jenis olahraga", FieldVisuals.capitalize(field.type().name())));
        infoGrid.add(createInfoItem("Lokasi", field.location() == null || field.location().isBlank() ? "Belum dicantumkan" : field.location()));
        infoGrid.add(createInfoItem("Area", field.surface() == null || field.surface().isBlank() ? "INDOOR" : field.surface()));
        infoGrid.add(createInfoItem("Fasilitas", field.facilities() == null || field.facilities().isBlank() ? "Belum dicantumkan" : field.facilities()));
        infoGrid.add(createInfoItem("Jam operasional", operatingHours(field)));
        infoGrid.add(createInfoItem("Durasi sewa", "1–3 jam"));
        information.add(infoGrid);
        left.add(information);
        left.add(Box.createVerticalStrut(10));

        CardPanel rules = sectionCard("Ketentuan reservasi");
        rules.add(createRule("Pilih slot sesuai ketersediaan."));
        rules.add(createRule("Maksimal 3 jam berurutan per reservasi."));
        rules.add(createRule("Pembayaran tunai atau transfer bank."));
        rules.add(createRule(
                "Reservasi belum lunas kedaluwarsa setelah 30 menit atau saat jadwal dimulai, mana yang lebih dahulu."));
        left.add(rules);
        return left;
    }

    private CardPanel sectionCard(String title) {
        CardPanel card = new CardPanel(14, false, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(8, 16, 8, 16));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 17f));
        heading.setForeground(TEXT_PRIMARY);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(5));
        return card;
    }

    private JPanel createInfoItem(String label, String value) {
        JPanel item = new JPanel(new GridBagLayout());
        item.setOpaque(false);

        JLabel labelText = new JLabel(label);
        labelText.setFont(Theme.FONT_SMALL);
        labelText.setForeground(TEXT_SECONDARY);

        JLabel valueText = new JLabel(value, SwingConstants.RIGHT);
        valueText.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 13f));
        valueText.setForeground(TEXT_PRIMARY);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 5);
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        item.add(labelText, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(0, 0, 0, 0);
        item.add(valueText, gbc);
        return item;
    }

    private JLabel createRule(String text) {
        JLabel rule = new JLabel("•  " + text);
        rule.setFont(Theme.FONT_BODY.deriveFont(12f));
        rule.setForeground(TEXT_PRIMARY);
        rule.setAlignmentX(LEFT_ALIGNMENT);
        rule.setMaximumSize(new Dimension(Integer.MAX_VALUE, 17));
        return rule;
    }

    private CardPanel buildReservationCard() {
        CardPanel card = new CardPanel(16, false, true);
        card.setBackground(RESERVATION_BG);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(17, 17, 17, 17));
        card.setAlignmentX(LEFT_ALIGNMENT);

        JLabel caption = new JLabel("Mulai dari");
        caption.setFont(Theme.FONT_BODY);
        caption.setForeground(TEXT_SECONDARY);
        caption.setAlignmentX(LEFT_ALIGNMENT);
        card.add(caption);
        card.add(Box.createVerticalStrut(3));

        JPanel priceRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        priceRow.setOpaque(false);
        priceRow.setAlignmentX(LEFT_ALIGNMENT);
        priceRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JLabel price = new JLabel("Rp " + DisplayFormat.money(field.hourlyRate()));
        price.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 28f));
        price.setForeground(PRIMARY);
        priceRow.add(price);
        priceRow.add(Box.createHorizontalStrut(6));

        JLabel perHour = new JLabel("/ jam");
        perHour.setFont(Theme.FONT_BODY);
        perHour.setForeground(TEXT_SECONDARY);
        priceRow.add(perHour);
        card.add(priceRow);
        card.add(Box.createVerticalStrut(6));

        JLabel status = new JLabel(
                field.active() ? "Tersedia untuk reservasi" : "Lapangan sedang nonaktif");
        status.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 13f));
        status.setForeground(field.active() ? PRIMARY : Theme.DANGER);
        status.setAlignmentX(LEFT_ALIGNMENT);
        card.add(status);
        card.add(Box.createVerticalStrut(8));

        JButton bookButton = new JButton("Pesan Lapangan");
        bookButton.setFont(Theme.FONT_BUTTON.deriveFont(Font.BOLD, 14f));
        bookButton.setForeground(Color.WHITE);
        bookButton.setBackground(PRIMARY);
        bookButton.setOpaque(true);
        bookButton.setContentAreaFilled(true);
        bookButton.setBorderPainted(false);
        bookButton.setFocusPainted(false);
        bookButton.setBorder(new EmptyBorder(11, 14, 11, 14));
        bookButton.putClientProperty("JButton.buttonType", "roundRect");
        bookButton.putClientProperty("JComponent.arc", 10);
        bookButton.putClientProperty("JComponent.hoverBackground", new Color(18, 82, 51));
        bookButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bookButton.setAlignmentX(LEFT_ALIGNMENT);
        bookButton.setPreferredSize(new Dimension(0, 42));
        bookButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        bookButton.setEnabled(field.active());
        bookButton.addActionListener(e -> {
            if (onBook != null) onBook.run();
        });
        card.add(bookButton);
        card.add(Box.createVerticalStrut(6));

        JTextArea note = DisplayFormat.text(
                "Pilih tanggal dan jam bermain pada tahap berikutnya.");
        note.setRows(1);
        note.setFont(Theme.FONT_SMALL);
        note.setForeground(TEXT_SECONDARY);
        note.setAlignmentX(LEFT_ALIGNMENT);
        note.setMaximumSize(new Dimension(Integer.MAX_VALUE, note.getPreferredSize().height));
        card.add(note);
        card.add(Box.createVerticalStrut(8));

        CardPanel terms = new CardPanel(12, false, true);
        terms.setLayout(new BoxLayout(terms, BoxLayout.Y_AXIS));
        terms.setBorder(new EmptyBorder(7, 11, 7, 11));
        terms.setAlignmentX(LEFT_ALIGNMENT);
        terms.add(createSummaryRow("Durasi minimum", "1 jam"));
        terms.add(createSummaryDivider());
        terms.add(createSummaryRow("Durasi maksimum", "3 jam"));
        terms.add(createSummaryDivider());
        terms.add(createSummaryRow("Metode pembayaran", "Tunai atau transfer bank"));
        terms.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, terms.getPreferredSize().height));
        card.add(terms);
        return card;
    }

    private JPanel createSummaryRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27));

        JLabel labelText = new JLabel(label);
        labelText.setFont(Theme.FONT_SMALL);
        labelText.setForeground(TEXT_SECONDARY);

        JLabel valueText = new JLabel(value, SwingConstants.RIGHT);
        valueText.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD, 12f));
        valueText.setForeground(TEXT_PRIMARY);

        row.add(labelText, BorderLayout.WEST);
        row.add(valueText, BorderLayout.EAST);
        return row;
    }

    private JSeparator createSummaryDivider() {
        JSeparator separator = new JSeparator();
        separator.setForeground(BORDER);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return separator;
    }

    private JPanel buildRecommendations() {
        List<SportField> recommended =
                catalogFields.stream()
                        .filter(SportField::active)
                        .filter(candidate -> !candidate.id().equals(field.id()))
                        .limit(3)
                        .toList();
        if (recommended.isEmpty()) return null;

        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setOpaque(false);
        section.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Lapangan lainnya");
        title.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 18f));
        title.setForeground(TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        section.add(title);
        section.add(Box.createVerticalStrut(7));

        recommendationCards = new JPanel(new GridLayout(1, recommended.size(), 12, 0));
        recommendationCards.setOpaque(false);
        recommendationCards.setAlignmentX(LEFT_ALIGNMENT);
        recommendationCards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        for (SportField recommendation : recommended) {
            recommendationCards.add(createRecommendationCard(recommendation));
        }
        section.add(recommendationCards);
        return section;
    }

    private CardPanel createRecommendationCard(SportField recommendation) {
        CardPanel card = new CardPanel(12, false, true);
        card.setLayout(new BorderLayout(9, 0));
        card.setBorder(new EmptyBorder(8, 8, 8, 8));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setToolTipText("Buka detail " + recommendation.name());

        BufferedImage thumbnail = FieldVisuals.loadImageOrDefault(
                recommendation.photoPath(), recommendation.type().name());
        PhotoView image = new PhotoView(thumbnail, 0.5, 0.5, 10);
        image.setPreferredSize(new Dimension(128, 74));
        card.add(image, BorderLayout.WEST);

        JPanel details = new JPanel();
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.setOpaque(false);

        JLabel name = new JLabel(recommendation.name());
        name.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 13f));
        name.setForeground(TEXT_PRIMARY);
        name.setAlignmentX(LEFT_ALIGNMENT);
        name.setToolTipText(recommendation.name());
        details.add(name);

        JLabel type = new JLabel(FieldVisuals.capitalize(recommendation.type().name()));
        type.setFont(Theme.FONT_SMALL);
        type.setForeground(TEXT_SECONDARY);
        type.setAlignmentX(LEFT_ALIGNMENT);
        details.add(type);

        JLabel price = new JLabel(
                "Rp " + DisplayFormat.money(recommendation.hourlyRate()) + " / jam");
        price.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 12f));
        price.setForeground(PRIMARY);
        price.setAlignmentX(LEFT_ALIGNMENT);
        details.add(price);
        card.add(details, BorderLayout.CENTER);

        JButton open = new JButton("›");
        open.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        open.setForeground(TEXT_SECONDARY);
        open.setContentAreaFilled(false);
        open.setBorderPainted(false);
        open.setFocusPainted(false);
        open.setToolTipText("Buka detail " + recommendation.name());
        open.getAccessibleContext().setAccessibleName("Buka detail " + recommendation.name());
        open.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        open.addActionListener(e -> setField(recommendation));
        card.add(open, BorderLayout.EAST);
        return card;
    }

    private static String aboutText(SportField field) {
        String description = field.description().trim();
        String type = FieldVisuals.capitalize(field.type().name());
        String text;

        Matcher dimensions = DIMENSIONS.matcher(description);
        if (description.regionMatches(true, 0, "Ukuran", 0, "Ukuran".length())
                && dimensions.find()) {
            String extra = description.substring(dimensions.end()).replaceFirst("^[,;\\s]+", "");
            text = field.name() + " berukuran " + formatDimensions(dimensions);
            if (!extra.isBlank()) text += ", " + lowercaseFirst(extra);
            text += ".";
        } else if (description.isBlank()) {
            text = field.name() + " merupakan lapangan " + type + ".";
        } else if (description.regionMatches(true, 0, "Lapangan", 0, "Lapangan".length())) {
            text = endSentence(description);
        } else {
            text = field.name() + " memiliki keterangan: " + lowercaseFirst(description);
            text = endSentence(text);
        }

        return text + " Jam operasional " + operatingHours(field) + ".";
    }

    private static String sizeText(String description) {
        Matcher matcher = DIMENSIONS.matcher(description);
        return matcher.find() ? formatDimensions(matcher) : "Tidak dicantumkan";
    }

    private int descriptionTextWidth() {
        int panelWidth = getWidth() > 0
                ? getWidth()
                : Theme.WINDOW_WIDTH - Theme.SIDEBAR_WIDTH;
        int contentWidth = Math.max(0, panelWidth - 56);
        return Math.max(280, (int) ((contentWidth - 20) * 0.63) - 32);
    }

    private static int wrappedRows(String text, FontMetrics metrics, int width) {
        int rows = 1;
        int lineWidth = 0;
        int spaceWidth = metrics.stringWidth(" ");
        for (String word : text.split("\\s+")) {
            int wordWidth = metrics.stringWidth(word);
            int nextWidth = lineWidth == 0 ? wordWidth : lineWidth + spaceWidth + wordWidth;
            if (lineWidth > 0 && nextWidth > width) {
                rows++;
                lineWidth = wordWidth;
            } else {
                lineWidth = nextWidth;
            }
        }
        return rows;
    }

    private static String formatDimensions(Matcher matcher) {
        return matcher.group(1).replace(',', '.')
                + " × "
                + matcher.group(2).replace(',', '.')
                + " meter";
    }

    private static String operatingHours(SportField field) {
        return HOUR_FORMAT.format(field.opening()) + "–" + HOUR_FORMAT.format(field.closing());
    }

    private static String lowercaseFirst(String text) {
        if (text.isEmpty()) return text;
        return text.substring(0, 1).toLowerCase(Locale.ROOT) + text.substring(1);
    }

    private static String endSentence(String text) {
        String trimmed = text.trim();
        if (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")) {
            return trimmed;
        }
        return trimmed + ".";
    }

    private static class PhotoView extends JPanel {
        private final BufferedImage image;
        private final double focusX;
        private final double focusY;
        private final int radius;

        private PhotoView(BufferedImage image, double focusX, double focusY, int radius) {
            this.image = image;
            this.focusX = focusX;
            this.focusY = focusY;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (image == null) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(TEXT_SECONDARY);
                g.setFont(Theme.FONT_BODY);
                String message = "Foto lapangan tidak tersedia";
                FontMetrics metrics = g.getFontMetrics();
                g.drawString(
                        message,
                        Math.max(0, (getWidth() - metrics.stringWidth(message)) / 2),
                        (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
                g.dispose();
                return;
            }
            FieldVisuals.drawCover(
                    (Graphics2D) graphics,
                    image,
                    0,
                    0,
                    getWidth(),
                    getHeight(),
                    radius,
                    focusX,
                    focusY);
        }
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
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 72;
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
