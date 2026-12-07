package com.sportfield.ui.customer;

import com.sportfield.model.Payment;
import com.sportfield.model.Reservation;
import com.sportfield.model.SportField;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Menampilkan riwayat reservasi beserta ringkasan, filter, dan aksi yang tersedia. */
public class HistoryPanel extends JPanel {

    private static final Color GREEN_SOFT = new Color(239, 246, 241);
    private static final Color GREEN_PALE = new Color(235, 247, 239);
    private static final Color AMBER_SOFT = new Color(255, 247, 232);
    private static final Color RED_SOFT = new Color(254, 242, 242);
    private static final Color GRAY_SOFT = new Color(243, 244, 246);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH.mm");

    private List<Reservation> reservations = List.of();
    private Map<String, SportField> fieldsById = Map.of();

    private Consumer<String> onPayAction;
    private Consumer<String> onCancelAction;
    private Consumer<String> onReceiptAction;
    private Runnable onFindFields;

    private final JComboBox<String> sortCombo;
    private final JComboBox<String> filterCombo;
    private final JTextField searchField;
    private final JPanel statsPanel;
    private final JPanel listPanel;
    private final CardPanel filterCard;
    private final CardPanel emptyCard;
    private final JLabel emptyTitle;
    private final JLabel emptyMessage;
    private final ActionButton emptyAction;

    public HistoryPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 24, 24, 24));

        ScrollableColumn content = new ScrollableColumn();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JPanel header = buildHeader();
        content.add(header);
        content.add(Box.createVerticalStrut(18));

        statsPanel = new JPanel(new GridLayout(1, 4, 12, 0));
        statsPanel.setOpaque(false);
        statsPanel.setAlignmentX(LEFT_ALIGNMENT);
        statsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        content.add(statsPanel);
        content.add(Box.createVerticalStrut(14));

        filterCard = new CardPanel(16, false, true);
        filterCard.setLayout(new GridBagLayout());
        filterCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        filterCard.setAlignmentX(LEFT_ALIGNMENT);
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        sortCombo = createStyledCombo(
                new String[] {"Terbaru", "Terlama"}, new Dimension(136, 38));
        filterCombo = createStyledCombo(
                new String[] {
                    "Semua Status",
                    "Menunggu Pembayaran",
                    "Dikonfirmasi",
                    "Selesai",
                    "Dibatalkan",
                    "Kedaluwarsa", "Pengajuan pembatalan"
                },
                new Dimension(198, 38));
        searchField = new JTextField();
        searchField.setFont(Theme.FONT_BODY);
        searchField.setToolTipText("Cari berdasarkan nama lapangan");
        searchField.putClientProperty(
                "JTextField.placeholderText", "Cari berdasarkan nama lapangan...");
        searchField.setBorder(new RoundedLineBorder(Theme.BORDER, 10));
        searchField.setPreferredSize(new Dimension(240, 38));

        addFilterLabel(filterCard, "Urutkan:", 0);
        addFilterControl(filterCard, sortCombo, 1);
        addFilterLabel(filterCard, "Status:", 2);
        addFilterControl(filterCard, filterCombo, 3);
        GridBagConstraints searchConstraints = new GridBagConstraints();
        searchConstraints.gridx = 4;
        searchConstraints.gridy = 0;
        searchConstraints.weightx = 1;
        searchConstraints.fill = GridBagConstraints.HORIZONTAL;
        searchConstraints.insets = new Insets(0, 12, 0, 0);
        filterCard.add(searchField, searchConstraints);

        sortCombo.addActionListener(e -> rebuildList());
        filterCombo.addActionListener(e -> rebuildList());
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildList();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildList();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildList();
            }
        });

        content.add(filterCard);
        content.add(Box.createVerticalStrut(14));

        emptyCard = new CardPanel(16, false, true);
        emptyCard.setLayout(new BoxLayout(emptyCard, BoxLayout.Y_AXIS));
        emptyCard.setBorder(new EmptyBorder(22, 18, 22, 18));
        emptyCard.setAlignmentX(LEFT_ALIGNMENT);
        emptyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));

        emptyTitle = new JLabel();
        emptyTitle.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 18f));
        emptyTitle.setForeground(Theme.TEXT_PRIMARY);
        emptyTitle.setAlignmentX(CENTER_ALIGNMENT);
        emptyMessage = new JLabel();
        emptyMessage.setFont(Theme.FONT_BODY);
        emptyMessage.setForeground(Theme.TEXT_SECONDARY);
        emptyMessage.setAlignmentX(CENTER_ALIGNMENT);
        emptyMessage.setBorder(new EmptyBorder(0, 0, 0, 20));
        emptyAction = new ActionButton("Cari Lapangan", Theme.PRIMARY, true);
        emptyAction.setPreferredSize(new Dimension(150, 38));
        emptyAction.setMaximumSize(new Dimension(150, 38));
        emptyAction.setAlignmentX(CENTER_ALIGNMENT);
        emptyAction.addActionListener(e -> {
            if (reservations.isEmpty()) {
                if (onFindFields != null) onFindFields.run();
            } else {
                sortCombo.setSelectedItem("Terbaru");
                filterCombo.setSelectedItem("Semua Status");
                searchField.setText("");
            }
        });
        emptyCard.add(emptyTitle);
        emptyCard.add(Box.createVerticalStrut(5));
        emptyCard.add(emptyMessage);
        emptyCard.add(Box.createVerticalStrut(12));
        emptyCard.add(emptyAction);
        content.add(emptyCard);

        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);
        listPanel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(listPanel);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.getViewport().setBackground(Theme.BG_MAIN);
        scrollPane.setBackground(Theme.BG_MAIN);
        add(scrollPane, BorderLayout.CENTER);

        rebuildList();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Riwayat Reservasi");
        title.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 28f));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Lihat dan kelola semua reservasi Anda.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        subtitle.setBorder(new EmptyBorder(3, 0, 3, 18));

        header.add(title);
        header.add(subtitle);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        return header;
    }

    private void addFilterLabel(JPanel panel, String text, int gridX) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_SECONDARY);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = gridX;
        constraints.gridy = 0;
        constraints.insets = new Insets(0, gridX == 0 ? 0 : 18, 0, 7);
        constraints.anchor = GridBagConstraints.WEST;
        panel.add(label, constraints);
    }

    private void addFilterControl(JPanel panel, JComponent control, int gridX) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = gridX;
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, 0, 0);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        panel.add(control, constraints);
    }

    private JComboBox<String> createStyledCombo(String[] options, Dimension size) {
        JComboBox<String> combo = new JComboBox<>(options);
        combo.setFont(Theme.FONT_BODY);
        combo.setBackground(Color.WHITE);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBorder(new RoundedLineBorder(Theme.BORDER, 10));
        combo.setPreferredSize(size);
        return combo;
    }

    public void setReservations(List<Reservation> data) {
        reservations = data == null ? List.of() : List.copyOf(data);
        rebuildList();
    }

    public void setFields(List<SportField> fields) {
        Map<String, SportField> byId = new HashMap<>();
        if (fields != null) {
            for (SportField field : fields) byId.put(field.id(), field);
        }
        fieldsById = Map.copyOf(byId);
        rebuildList();
    }

    public void setOnPayAction(Consumer<String> onPay) {
        onPayAction = onPay;
    }

    public void setOnCancelAction(Consumer<String> onCancel) {
        onCancelAction = onCancel;
    }

    public void setOnReceiptAction(Consumer<String> onReceipt) {
        onReceiptAction = onReceipt;
    }

    public void setOnFindFields(Runnable onFindFields) {
        this.onFindFields = onFindFields;
    }

    private void rebuildList() {
        updateStats();
        listPanel.removeAll();

        boolean noReservations = reservations.isEmpty();
        filterCard.setVisible(!noReservations);
        List<Reservation> visibleRows = filteredReservations();

        if (noReservations) {
            emptyTitle.setText("Belum ada reservasi");
            emptyMessage.setText("Reservasi lapanganmu akan muncul di sini.");
            emptyAction.setText("Cari Lapangan");
            emptyCard.setVisible(true);
            listPanel.setVisible(false);
        } else if (visibleRows.isEmpty()) {
            emptyTitle.setText("Tidak ada reservasi yang cocok");
            emptyMessage.setText("Coba ubah pencarian atau filter status.");
            emptyAction.setText("Hapus Filter");
            emptyCard.setVisible(true);
            listPanel.setVisible(false);
        } else {
            emptyCard.setVisible(false);
            listPanel.setVisible(true);
            for (int i = 0; i < visibleRows.size(); i++) {
                listPanel.add(createReservationCard(visibleRows.get(i)));
                if (i < visibleRows.size() - 1) {
                    listPanel.add(Box.createVerticalStrut(12));
                }
            }
        }

        revalidate();
        repaint();
    }

    private void updateStats() {
        long confirmed = countStatus(Reservation.Status.DIKONFIRMASI);
        long waiting = countStatus(Reservation.Status.MENUNGGU_PEMBAYARAN);
        long cancelled = countStatus(Reservation.Status.DIBATALKAN);

        statsPanel.removeAll();
        statsPanel.add(createStatCard("Total Reservasi", reservations.size(), GREEN_SOFT));
        statsPanel.add(createStatCard("Dikonfirmasi", confirmed, GREEN_PALE));
        statsPanel.add(createStatCard("Menunggu Pembayaran", waiting, AMBER_SOFT));
        statsPanel.add(createStatCard("Dibatalkan", cancelled, RED_SOFT));
        statsPanel.revalidate();
        statsPanel.repaint();
    }

    private long countStatus(Reservation.Status status) {
        return reservations.stream().filter(row -> row.displayStatus() == status).count();
    }

    private CardPanel createStatCard(String label, long value, Color background) {
        CardPanel card = new CardPanel(16, false, false);
        card.setBackground(background);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(10, 15, 10, 15));

        JLabel title = new JLabel(label);
        title.setFont(Theme.FONT_BODY);
        title.setForeground(Theme.TEXT_SECONDARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        title.setBorder(new EmptyBorder(0, 0, 0, 14));
        JLabel number = new JLabel(Long.toString(value));
        number.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 23f));
        number.setForeground(Theme.TEXT_PRIMARY);
        number.setAlignmentX(LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(1));
        card.add(number);
        return card;
    }

    private List<Reservation> filteredReservations() {
        String filter = String.valueOf(filterCombo.getSelectedItem());
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<Reservation> visible = new ArrayList<>();

        for (Reservation row : reservations) {
            boolean statusMatches =
                    "Semua Status".equals(filter)
                            || statusLabel(row.displayStatus()).equals(filter);
            boolean nameMatches = row.fieldName().toLowerCase(Locale.ROOT).contains(query);
            if (statusMatches && nameMatches) visible.add(row);
        }

        Comparator<Reservation> order =
                Comparator.comparing(Reservation::createdAt).thenComparing(Reservation::id);
        if ("Terbaru".equals(sortCombo.getSelectedItem())) order = order.reversed();
        visible.sort(order);
        return visible;
    }

    private CardPanel createReservationCard(Reservation row) {
        CardPanel card = new CardPanel(18, false, true);
        card.setLayout(new BorderLayout(16, 0));
        card.setBorder(new EmptyBorder(14, 14, 14, 14));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMinimumSize(new Dimension(0, 154));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 176));

        SportField field = fieldsById.get(row.fieldId());
        BufferedImage photo =
                field == null
                        ? null
                        : FieldVisuals.loadImageOrDefault(
                                field.photoPath(), field.type().name());
        PhotoView photoView = new PhotoView(photo, row.fieldName());
        photoView.setPreferredSize(new Dimension(200, 132));
        photoView.setMinimumSize(new Dimension(145, 108));
        card.add(photoView, BorderLayout.WEST);

        JPanel details = new JPanel();
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.setOpaque(false);
        details.setAlignmentX(LEFT_ALIGNMENT);
        details.add(createIdentityRow(row));
        details.add(Box.createVerticalStrut(4));

        JLabel name = new JLabel(row.fieldName());
        name.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 18f));
        name.setForeground(Theme.TEXT_PRIMARY);
        name.setAlignmentX(LEFT_ALIGNMENT);
        name.setToolTipText(row.fieldName());
        details.add(name);
        details.add(Box.createVerticalStrut(6));
        details.add(createScheduleRow(row));
        details.add(Box.createVerticalStrut(6));
        details.add(createPaymentRow(row));
        if (isWaitingForPayment(row)) {
            JLabel deadline = new JLabel(
                    "Batas pembayaran: "
                            + DisplayFormat.date(row.paymentDeadline().toLocalDate())
                            + ", "
                            + TIME_FORMAT.format(row.paymentDeadline()));
            deadline.setFont(Theme.FONT_SMALL.deriveFont(12f));
            deadline.setForeground(Theme.WARNING);
            deadline.setAlignmentX(LEFT_ALIGNMENT);
            deadline.setBorder(new EmptyBorder(0, 0, 0, 16));
            deadline.setToolTipText(deadline.getText());
            details.add(Box.createVerticalStrut(4));
            details.add(deadline);
        }
        card.add(details, BorderLayout.CENTER);
        card.add(createActionPanel(row), BorderLayout.EAST);
        return card;
    }

    private JPanel createIdentityRow(Reservation row) {
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        line.setOpaque(false);
        line.setAlignmentX(LEFT_ALIGNMENT);
        line.add(createStatusBadge(row.displayStatus()));
        line.add(Box.createHorizontalStrut(10));

        String id = row.id();
        String shortId =
                id.length() > 19
                        ? id.substring(0, 8) + "…" + id.substring(id.length() - 6)
                        : id;
        JLabel idLabel = new JLabel("ID: " + shortId);
        idLabel.setFont(Theme.FONT_SMALL.deriveFont(12f));
        idLabel.setForeground(Theme.TEXT_SECONDARY);
        idLabel.setToolTipText("ID reservasi lengkap: " + id);
        idLabel.setBorder(new EmptyBorder(0, 0, 0, 10));
        line.add(idLabel);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, line.getPreferredSize().height));
        return line;
    }

    private JPanel createScheduleRow(Reservation row) {
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        line.setOpaque(false);
        line.setAlignmentX(LEFT_ALIGNMENT);
        line.add(metadata(DisplayFormat.date(row.date())));
        line.add(metadata(TIME_FORMAT.format(row.start()) + "–" + TIME_FORMAT.format(row.end())));
        line.add(metadata("Durasi " + row.duration() + " jam"));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, line.getPreferredSize().height));
        return line;
    }

    private JPanel createPaymentRow(Reservation row) {
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        line.setOpaque(false);
        line.setAlignmentX(LEFT_ALIGNMENT);

        JLabel totalLabel = metadata("Total pembayaran");
        JLabel price = new BadgeLabel(
                "Rp " + DisplayFormat.money(row.total()), GREEN_SOFT, Theme.PRIMARY);
        price.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 15f));

        JLabel payment = new JLabel(paymentLabel(row.payment().status()));
        payment.setFont(Theme.FONT_BODY);
        payment.setForeground(paymentColor(row.payment().status()));
        payment.setBorder(new EmptyBorder(0, 0, 0, 12));

        line.add(totalLabel);
        line.add(price);
        line.add(payment);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, line.getPreferredSize().height));
        return line;
    }

    private JLabel metadata(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_SECONDARY);
        label.setBorder(new EmptyBorder(0, 0, 0, 10));
        return label;
    }

    private JPanel createActionPanel(Reservation row) {
        JPanel actions = new JPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(154, 0));
        actions.setAlignmentX(CENTER_ALIGNMENT);
        actions.add(Box.createVerticalGlue());

        ActionButton receipt = new ActionButton("Lihat Bukti", Theme.PRIMARY, false);
        receipt.addActionListener(e -> {
            if (onReceiptAction != null) onReceiptAction.accept(row.id());
        });
        actions.add(receipt);

        if (isWaitingForPayment(row)) {
            actions.add(Box.createVerticalStrut(8));
            ActionButton payment = new ActionButton("Ubah Pembayaran", Theme.PRIMARY, true);
            payment.addActionListener(e -> {
                if (onPayAction != null) onPayAction.accept(row.id());
            });
            actions.add(payment);
        }

        if (row.canCancel()) {
            actions.add(Box.createVerticalStrut(8));
            ActionButton cancel = new ActionButton("Ajukan Pembatalan", Theme.DANGER, false);
            cancel.addActionListener(e -> {
                if (onCancelAction != null) onCancelAction.accept(row.id());
            });
            actions.add(cancel);
        }

        actions.add(Box.createVerticalGlue());
        return actions;
    }

    private boolean isWaitingForPayment(Reservation row) {
        return row.displayStatus() == Reservation.Status.MENUNGGU_PEMBAYARAN
                && row.payment().status() == Payment.Status.BELUM_DIBAYAR
                && !row.isPaymentExpired();
    }

    private JLabel createStatusBadge(Reservation.Status status) {
        Color background;
        Color foreground;
        switch (status) {
            case MENUNGGU_PEMBAYARAN -> {
                background = AMBER_SOFT;
                foreground = new Color(165, 92, 0);
            }
            case DIKONFIRMASI -> {
                background = GREEN_PALE;
                foreground = Theme.PRIMARY;
            }
            case SELESAI -> {
                background = GREEN_SOFT;
                foreground = Theme.PRIMARY;
            }
            case DIBATALKAN -> {
                background = RED_SOFT;
                foreground = Theme.DANGER;
            }
            case KEDALUWARSA -> {
                background = GRAY_SOFT;
                foreground = Theme.TEXT_SECONDARY;
            }
            case PENGAJUAN_PEMBATALAN -> {
                background = new Color(243, 240, 250);
                foreground = new Color(112, 99, 132);
            }
            default -> throw new IllegalStateException("Status reservasi tidak dikenal: " + status);
        }
        return new BadgeLabel(statusLabel(status), background, foreground);
    }

    private static String statusLabel(Reservation.Status status) {
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> "Menunggu Pembayaran";
            case DIKONFIRMASI -> "Dikonfirmasi";
            case SELESAI -> "Selesai";
            case DIBATALKAN -> "Dibatalkan";
            case KEDALUWARSA -> "Kedaluwarsa";
            case PENGAJUAN_PEMBATALAN -> "Pengajuan pembatalan";
        };
    }

    private static String paymentLabel(Payment.Status status) {
        return switch (status) {
            case BELUM_DIBAYAR -> "Pembayaran belum dibayar";
            case LUNAS -> "Pembayaran lunas";
            case DIBATALKAN -> "Pembayaran dibatalkan";
        };
    }

    private static Color paymentColor(Payment.Status status) {
        return switch (status) {
            case BELUM_DIBAYAR -> new Color(165, 92, 0);
            case LUNAS -> Theme.PRIMARY;
            case DIBATALKAN -> Theme.TEXT_SECONDARY;
        };
    }

    private static class BadgeLabel extends JLabel {
        private final Color background;

        BadgeLabel(String text, Color background, Color foreground) {
            super(text);
            this.background = background;
            setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD, 12f));
            setForeground(foreground);
            setBorder(new EmptyBorder(5, 9, 5, 9));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class PhotoView extends JPanel {
        private final BufferedImage image;
        private final String fieldName;

        PhotoView(BufferedImage image, String fieldName) {
            this.image = image;
            this.fieldName = fieldName;
            setOpaque(false);
            getAccessibleContext().setAccessibleName("Foto " + fieldName);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (image == null) return;
            FieldVisuals.drawCover(
                    (Graphics2D) graphics,
                    image,
                    0,
                    0,
                    getWidth(),
                    getHeight(),
                    14,
                    0.5,
                    0.5);
        }
    }

    private static class ActionButton extends JButton {
        private final Color accent;
        private final boolean filled;

        ActionButton(String text, Color accent, boolean filled) {
            super(text);
            this.accent = accent;
            this.filled = filled;
            setFont(Theme.FONT_BUTTON.deriveFont(Font.BOLD, 12f));
            setForeground(filled ? Color.WHITE : accent);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 10, 8, 10));
            setPreferredSize(new Dimension(154, 34));
            setMaximumSize(new Dimension(154, 34));
            setAlignmentX(CENTER_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(filled ? accent : Color.WHITE);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            if (!filled) {
                g.setColor(accent);
                g.setStroke(new BasicStroke(1.2f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class RoundedLineBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        RoundedLineBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(
                Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.draw(new RoundRectangle2D.Double(
                    x + 0.5, y + 0.5, width - 1.0, height - 1.0, radius, radius));
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(7, 10, 7, 10);
        }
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
