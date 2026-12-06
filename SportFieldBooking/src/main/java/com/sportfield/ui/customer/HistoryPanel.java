package com.sportfield.ui.customer;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Panel untuk menampilkan riwayat reservasi pengguna. Setiap reservasi ditampilkan sebagai card
 * dengan badge status, detail, dan tombol aksi.
 */
public class HistoryPanel extends JPanel {

    // ── Data ──
    private List<Reservation> reservations;

    // ── Callbacks ──
    private Consumer<String> onPayAction;
    private Consumer<String> onCancelAction;
    private Consumer<String> onReceiptAction;

    // ── UI Components ──
    private final JComboBox<String> sortCombo;
    private final JComboBox<String> filterCombo;
    private final JPanel listPanel;
    private final JLabel emptyLabel;
    private final CardPanel emptyCard;

    // ── Status Constants ──
    private static final String STATUS_MENUNGGU = "MENUNGGU_PEMBAYARAN";
    private static final String STATUS_DIKONFIRMASI = "DIKONFIRMASI";
    private static final String STATUS_SELESAI = "SELESAI";
    private static final String STATUS_DIBATALKAN = "DIBATALKAN";
    private static final String STATUS_KEDALUWARSA = "KEDALUWARSA";

    public HistoryPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);
        setBorder(
                new EmptyBorder(
                        Theme.PADDING_LG, Theme.PADDING_LG, Theme.PADDING_LG, Theme.PADDING_LG));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // ── Header ──
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);
        headerPanel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel("Riwayat Reservasi");
        titleLabel.setFont(Theme.FONT_TITLE);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Lihat dan kelola semua reservasi Anda");
        subtitleLabel.setFont(Theme.FONT_BODY);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        subtitleLabel.setBorder(new EmptyBorder(4, 0, 0, 0));

        headerPanel.add(titleLabel);
        headerPanel.add(subtitleLabel);

        content.add(headerPanel);
        content.add(Box.createVerticalStrut(Theme.PADDING));

        // ── Filter Card ──
        CardPanel filterCard = new CardPanel();
        filterCard.setLayout(new BorderLayout());
        filterCard.setBorder(
                new EmptyBorder(Theme.PADDING_SM, Theme.PADDING, Theme.PADDING_SM, Theme.PADDING));
        filterCard.setAlignmentX(LEFT_ALIGNMENT);
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.PADDING_SM, 0));
        filterRow.setOpaque(false);

        JLabel sortLabel = new JLabel("Urutkan:");
        sortLabel.setFont(Theme.FONT_BODY);
        sortLabel.setForeground(Theme.TEXT_SECONDARY);
        filterRow.add(sortLabel);

        sortCombo = createStyledCombo();
        sortCombo.addItem("Terbaru");
        sortCombo.addItem("Terlama");
        sortCombo.addItem("Status");
        sortCombo.setPreferredSize(new Dimension(140, 36));
        filterRow.add(sortCombo);

        filterRow.add(Box.createHorizontalStrut(Theme.PADDING_SM));

        JLabel filterLabel = new JLabel("Status:");
        filterLabel.setFont(Theme.FONT_BODY);
        filterLabel.setForeground(Theme.TEXT_SECONDARY);
        filterRow.add(filterLabel);

        filterCombo = createStyledCombo();
        filterCombo.addItem("Semua Status");
        filterCombo.addItem("Menunggu Pembayaran");
        filterCombo.addItem("Dikonfirmasi");
        filterCombo.addItem("Selesai");
        filterCombo.addItem("Dibatalkan");
        filterCombo.addItem("Kedaluwarsa");
        filterCombo.setPreferredSize(new Dimension(200, 36));
        filterRow.add(filterCombo);

        sortCombo.addActionListener(e -> rebuildList());
        filterCombo.addActionListener(e -> rebuildList());

        filterCard.add(filterRow, BorderLayout.CENTER);
        content.add(filterCard);
        content.add(Box.createVerticalStrut(Theme.PADDING));

        // ── Empty State ──
        emptyCard = new CardPanel();
        emptyCard.setLayout(new BorderLayout());
        emptyCard.setAlignmentX(LEFT_ALIGNMENT);
        emptyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        JPanel emptyInner = new JPanel();
        emptyInner.setLayout(new BoxLayout(emptyInner, BoxLayout.Y_AXIS));
        emptyInner.setOpaque(false);
        emptyInner.setBorder(new EmptyBorder(40, 0, 40, 0));

        JLabel iconLabel = new JLabel("\uD83D\uDCCB");
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 40));
        iconLabel.setAlignmentX(CENTER_ALIGNMENT);

        emptyLabel = new JLabel("Belum ada riwayat reservasi.");
        emptyLabel.setFont(Theme.FONT_BODY);
        emptyLabel.setForeground(Theme.TEXT_SECONDARY);
        emptyLabel.setAlignmentX(CENTER_ALIGNMENT);
        emptyLabel.setBorder(new EmptyBorder(Theme.PADDING_SM, 0, 0, 0));

        emptyInner.add(iconLabel);
        emptyInner.add(emptyLabel);
        emptyCard.add(emptyInner, BorderLayout.CENTER);
        content.add(emptyCard);

        // ── Reservation List ──
        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);
        listPanel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(listPanel);

        // Wrap in scroll
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.getViewport().setBackground(Theme.BG_MAIN);
        scrollPane.setBackground(Theme.BG_MAIN);

        add(scrollPane, BorderLayout.CENTER);
    }

    // ── Public Interface ──

    public void setReservations(List<Reservation> data) {
        this.reservations = data;
        rebuildList();
    }

    public void setOnPayAction(Consumer<String> onPay) {
        this.onPayAction = onPay;
    }

    public void setOnCancelAction(Consumer<String> onCancel) {
        this.onCancelAction = onCancel;
    }

    public void setOnReceiptAction(Consumer<String> onReceipt) {
        this.onReceiptAction = onReceipt;
    }

    // ── Private Helpers ──

    private void rebuildList() {
        listPanel.removeAll();

        if (reservations == null || reservations.size() == 0) {
            emptyCard.setVisible(true);
            listPanel.revalidate();
            listPanel.repaint();
            return;
        }

        List<Reservation> visibleRows = new ArrayList<>();
        String filter = String.valueOf(filterCombo.getSelectedItem());

        for (Reservation row : reservations) {

            String status = row.displayStatus().name();

            boolean matches =
                    "Semua Status".equals(filter)
                            || ("Menunggu Pembayaran".equals(filter)
                                    && STATUS_MENUNGGU.equalsIgnoreCase(status))
                            || ("Dikonfirmasi".equals(filter)
                                    && STATUS_DIKONFIRMASI.equalsIgnoreCase(status))
                            || ("Selesai".equals(filter) && STATUS_SELESAI.equalsIgnoreCase(status))
                            || ("Dibatalkan".equals(filter)
                                    && STATUS_DIBATALKAN.equalsIgnoreCase(status));

            if (matches) visibleRows.add(row);
        }

        String sort = String.valueOf(sortCombo.getSelectedItem());

        if ("Terlama".equals(sort)) {
            // Urutan asli merupakan urutan pembuatan.
        } else if ("Status".equals(sort)) {
            visibleRows.sort(Comparator.comparing(row -> row.displayStatus().name()));
        } else {
            java.util.Collections.reverse(visibleRows);
        }

        if (visibleRows.isEmpty()) {
            emptyCard.setVisible(true);
            emptyLabel.setText(
                    reservations.size() == 0
                            ? "Belum ada riwayat reservasi."
                            : "Tidak ada reservasi untuk status ini.");

            listPanel.revalidate();
            listPanel.repaint();
            return;
        }

        emptyCard.setVisible(false);

        for (Reservation row : visibleRows) {

            String id = row.id();
            String fieldName = row.fieldName();
            String date = DisplayFormat.date(row.date());
            String time = row.start() + " - " + row.end();
            String duration = Integer.toString(row.duration());
            String totalPrice = DisplayFormat.money(row.total());
            String status = row.displayStatus().name();

            CardPanel card = new CardPanel();
            card.setLayout(new BorderLayout(Theme.PADDING, 10));
            card.setBorder(
                    new EmptyBorder(16, 18, 16, 18));
            card.setAlignmentX(LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 155));

            // ── Left: Status Badge ──
            JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            leftPanel.setOpaque(false);
            leftPanel.setPreferredSize(new Dimension(150, 32));

            JLabel badge = createStatusBadge(status);
            leftPanel.add(badge);

            // ── Center: Details ──
            JPanel centerPanel = new JPanel();
            centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
            centerPanel.setOpaque(false);

            JLabel idLabel = new JLabel("ID: " + id);
            idLabel.setFont(Theme.FONT_SMALL);
            idLabel.setForeground(Theme.TEXT_SECONDARY);
            idLabel.setAlignmentX(LEFT_ALIGNMENT);

            JLabel nameLabel = new JLabel(fieldName);
            nameLabel.setFont(Theme.FONT_HEADING);
            nameLabel.setForeground(Theme.TEXT_PRIMARY);
            nameLabel.setAlignmentX(LEFT_ALIGNMENT);

            JLabel dateTimeLabel = new JLabel(date + "  •  " + time);
            dateTimeLabel.setFont(Theme.FONT_BODY);
            dateTimeLabel.setForeground(Theme.TEXT_SECONDARY);
            dateTimeLabel.setAlignmentX(LEFT_ALIGNMENT);
            dateTimeLabel.setBorder(new EmptyBorder(3, 0, 2, 0));

            String paymentStatus =
                    switch (row.payment().status()) {
                        case BELUM_DIBAYAR -> "Belum Dibayar";
                        case LUNAS -> "Lunas";
                        case DIBATALKAN -> "Dibatalkan";
                    };

            JLabel detailLabel =
                    new JLabel(
                            "Durasi: "
                                    + duration
                                    + " jam  |  Total: Rp "
                                    + totalPrice
                                    + "  |  Pembayaran: "
                                    + paymentStatus);
            detailLabel.setFont(Theme.FONT_SMALL);
            detailLabel.setForeground(Theme.TEXT_SECONDARY);
            detailLabel.setAlignmentX(LEFT_ALIGNMENT);

            centerPanel.add(idLabel);
            centerPanel.add(nameLabel);
            centerPanel.add(dateTimeLabel);
            centerPanel.add(detailLabel);

            // ── Bottom-Right: Action Buttons (tidak overflow) ──
            JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actionPanel.setOpaque(false);

            RoundedButton receiptBtn =
                    new RoundedButton("Lihat Bukti", RoundedButton.Style.OUTLINE);
            receiptBtn.setPreferredSize(new Dimension(115, 34));
            receiptBtn.addActionListener(e -> {
                if (onReceiptAction != null) onReceiptAction.accept(id);
            });
            actionPanel.add(receiptBtn);

            if (STATUS_MENUNGGU.equalsIgnoreCase(status)) {
                RoundedButton changeMethodBtn =
                        new RoundedButton("Ubah Pembayaran", RoundedButton.Style.PRIMARY);
                changeMethodBtn.setPreferredSize(new Dimension(155, 34));
                changeMethodBtn.addActionListener(e -> {
                    if (onPayAction != null) onPayAction.accept(id);
                });
                actionPanel.add(changeMethodBtn);

                RoundedButton cancelBtn = new RoundedButton("Batalkan", RoundedButton.Style.DANGER);
                cancelBtn.setPreferredSize(new Dimension(105, 34));
                cancelBtn.addActionListener(e -> {
                    if (onCancelAction != null) onCancelAction.accept(id);
                });
                actionPanel.add(cancelBtn);
            }

            card.add(leftPanel, BorderLayout.WEST);
            card.add(centerPanel, BorderLayout.CENTER);
            card.add(actionPanel, BorderLayout.SOUTH);

            listPanel.add(card);
            listPanel.add(Box.createVerticalStrut(Theme.PADDING_SM));
        }

        listPanel.revalidate();
        listPanel.repaint();
    }

    /** Membuat label badge status berwarna (pill shape). */
    private JLabel createStatusBadge(String status) {
        String displayText;
        Color bgColor;
        Color textColor = Color.WHITE;

        switch (status.toUpperCase()) {
            case STATUS_DIKONFIRMASI:
                displayText = "Dikonfirmasi";
                bgColor = Theme.SUCCESS;
                break;

            case STATUS_MENUNGGU:
                displayText = "Menunggu";
                bgColor = Theme.WARNING;
                break;

            case STATUS_DIBATALKAN:
                displayText = "Dibatalkan";
                bgColor = Theme.DANGER;
                break;

            case STATUS_SELESAI:
                displayText = "Selesai";
                bgColor = new Color(156, 163, 175);
                break;

            case STATUS_KEDALUWARSA:
                displayText = "Kedaluwarsa";
                bgColor = new Color(156, 163, 175);
                break;

            default:
                displayText = status;
                bgColor = Theme.BORDER;
                textColor = Theme.TEXT_PRIMARY;
                break;
        }

        final Color finalBg = bgColor;
        final Color finalFg = textColor;

        JLabel badge =
                new JLabel(displayText, SwingConstants.CENTER) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(finalBg);
                        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                        g2.dispose();
                        super.paintComponent(g);
                    }
                };

        badge.setFont(Theme.FONT_SMALL);
        badge.setForeground(finalFg);
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(130, 28));
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setBorder(new EmptyBorder(4, 12, 4, 12));

        return badge;
    }

    @SuppressWarnings("unchecked")
    private JComboBox<String> createStyledCombo() {
        JComboBox<String> combo = new JComboBox<>();
        combo.setFont(Theme.FONT_BODY);
        combo.setBackground(Color.WHITE);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER, 1),
                        new EmptyBorder(4, 8, 4, 8)));
        return combo;
    }
}
