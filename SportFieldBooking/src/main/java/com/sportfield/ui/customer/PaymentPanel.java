package com.sportfield.ui.customer;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.awt.print.*;
import java.time.format.DateTimeFormatter;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Panel bukti reservasi dan pembayaran (receipt). */
public class PaymentPanel extends JPanel {

    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private CardPanel receiptCard;
    private JLabel titleLabel;
    private JLabel subtitleLabel;
    private JLabel txIdLabel;
    private JLabel customerLabel;
    private JLabel fieldLabel;
    private JLabel dateLabel;
    private JLabel timeLabel;
    private JLabel durationLabel;
    private JLabel methodLabel;
    private JLabel amountLabel;
    private JLabel statusLabel;
    private JLabel timestampLabel;

    private Runnable onViewHistory;
    private Runnable onBackToDashboard;

    public PaymentPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        buildUI();
    }

    private void buildUI() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(16, 16, 16, 16));

        receiptCard = new CardPanel();
        receiptCard.setPreferredSize(new Dimension(560, 580));
        receiptCard.setLayout(new BoxLayout(receiptCard, BoxLayout.Y_AXIS));
        receiptCard.setBorder(new EmptyBorder(24, 30, 24, 30));

        titleLabel = new JLabel("Bukti Reservasi", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(Theme.SUCCESS);
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);
        titleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        receiptCard.add(titleLabel);

        subtitleLabel = new JLabel("Detail reservasi lapangan", SwingConstants.CENTER);
        subtitleLabel.setFont(Theme.FONT_BODY);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(CENTER_ALIGNMENT);
        subtitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        receiptCard.add(subtitleLabel);
        receiptCard.add(Box.createVerticalStrut(14));

        receiptCard.add(separator());
        receiptCard.add(Box.createVerticalStrut(12));

        txIdLabel = addStackedRow(receiptCard, "Kode Reservasi", "-");
        customerLabel = addRow(receiptCard, "Pelanggan", "-");
        fieldLabel = addRow(receiptCard, "Lapangan", "-");
        dateLabel = addRow(receiptCard, "Tanggal", "-");
        timeLabel = addRow(receiptCard, "Jam", "-");
        durationLabel = addRow(receiptCard, "Durasi", "-");
        methodLabel = addStackedRow(receiptCard, "Metode Pembayaran", "-");

        receiptCard.add(Box.createVerticalStrut(4));
        receiptCard.add(separator());
        receiptCard.add(Box.createVerticalStrut(10));

        JPanel totalRow = new JPanel(new BorderLayout(12, 0));
        totalRow.setOpaque(false);
        totalRow.setAlignmentX(CENTER_ALIGNMENT);
        totalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JLabel totalTitle = new JLabel("Total Biaya");
        totalTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        totalTitle.setForeground(Theme.TEXT_PRIMARY);

        amountLabel = new JLabel("Rp 0", SwingConstants.RIGHT);
        amountLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        amountLabel.setForeground(Theme.PRIMARY);
        amountLabel.setBorder(new EmptyBorder(0, 4, 0, 4));

        totalRow.add(totalTitle, BorderLayout.WEST);
        totalRow.add(amountLabel, BorderLayout.EAST);
        receiptCard.add(totalRow);
        receiptCard.add(Box.createVerticalStrut(8));

        JPanel statusRow = new JPanel(new BorderLayout(12, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(CENTER_ALIGNMENT);
        statusRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel statusTitle = new JLabel("Status");
        statusTitle.setFont(Theme.FONT_BODY);
        statusTitle.setForeground(Theme.TEXT_SECONDARY);

        statusLabel = new JLabel("Dikonfirmasi · Lunas");
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusLabel.setForeground(Theme.SUCCESS);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(Theme.PRIMARY_LIGHT);
        statusLabel.setBorder(new EmptyBorder(4, 10, 4, 10));

        statusRow.add(statusTitle, BorderLayout.WEST);
        statusRow.add(statusLabel, BorderLayout.EAST);
        receiptCard.add(statusRow);
        receiptCard.add(Box.createVerticalStrut(8));

        timestampLabel = addRow(receiptCard, "Info Pembayaran", "-");

        receiptCard.add(Box.createVerticalGlue());
        receiptCard.add(Box.createVerticalStrut(14));

        JPanel btnPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        btnPanel.setOpaque(false);
        btnPanel.setAlignmentX(CENTER_ALIGNMENT);
        btnPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        RoundedButton printBtn = new RoundedButton("Cetak", RoundedButton.Style.OUTLINE);
        printBtn.addActionListener(e -> printReceipt());

        RoundedButton historyBtn = new RoundedButton("Riwayat", RoundedButton.Style.PRIMARY);
        historyBtn.addActionListener(e -> {
            if (onViewHistory != null) onViewHistory.run();
        });

        RoundedButton dashBtn = new RoundedButton("Dashboard", RoundedButton.Style.OUTLINE);
        dashBtn.addActionListener(e -> {
            if (onBackToDashboard != null) onBackToDashboard.run();
        });

        btnPanel.add(printBtn);
        btnPanel.add(historyBtn);
        btnPanel.add(dashBtn);
        receiptCard.add(btnPanel);

        wrapper.add(receiptCard);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BG_MAIN);
        add(scroll, BorderLayout.CENTER);
    }

    private static JSeparator separator() {
        JSeparator sep = new JSeparator();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setForeground(Theme.BORDER);
        return sep;
    }

    private void printReceipt() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Bukti Reservasi " + txIdLabel.getText());
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            double scale =
                    Math.min(
                            pageFormat.getImageableWidth() / receiptCard.getWidth(),
                            pageFormat.getImageableHeight() / receiptCard.getHeight());
            if (scale < 1.0) g2.scale(scale, scale);
            receiptCard.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (!job.printDialog()) return;
        try {
            job.print();
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(
                    this, "Gagal mencetak: " + ex.getMessage(), "Cetak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JLabel addRow(JPanel parent, String label, String value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setAlignmentX(CENTER_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY);
        lbl.setForeground(Theme.TEXT_SECONDARY);

        JLabel val = new JLabel(value, SwingConstants.RIGHT);
        val.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        val.setForeground(Theme.TEXT_PRIMARY);

        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        parent.add(row);
        parent.add(Box.createVerticalStrut(6));
        return val;
    }

    private JLabel addStackedRow(JPanel parent, String label, String value) {
        JPanel block = new JPanel();
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setOpaque(false);
        block.setAlignmentX(CENTER_ALIGNMENT);
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_SECONDARY);
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 12));
        val.setForeground(Theme.TEXT_PRIMARY);
        val.setAlignmentX(LEFT_ALIGNMENT);

        block.add(lbl);
        block.add(Box.createVerticalStrut(2));
        block.add(val);
        parent.add(block);
        parent.add(Box.createVerticalStrut(8));
        return val;
    }

    public void setReservation(Reservation r) {
        Reservation.Status st = r.displayStatus();
        boolean paid = r.payment().status() == Payment.Status.LUNAS;
        titleLabel.setText(paid ? "Bukti Pembayaran & Reservasi" : "Bukti Reservasi");
        titleLabel.setForeground(
                st == Reservation.Status.DIBATALKAN || st == Reservation.Status.KEDALUWARSA
                        ? Theme.DANGER
                        : paid ? Theme.SUCCESS : Theme.PRIMARY);
        subtitleLabel.setText(
                paid
                        ? "Pembayaran lunas dan reservasi aktif"
                        : st == Reservation.Status.MENUNGGU_PEMBAYARAN
                                ? "Menunggu pembayaran sebelum batas waktu"
                                : "Status reservasi: " + formatStatus(st));
        txIdLabel.setText(r.id());
        customerLabel.setText(r.customerName());
        fieldLabel.setText(r.fieldName());
        dateLabel.setText(DisplayFormat.date(r.date()));
        timeLabel.setText(r.start() + " - " + r.end());
        durationLabel.setText(r.duration() + " jam");
        methodLabel.setText(r.payment().method().description());
        amountLabel.setText("Rp " + DisplayFormat.money(r.total()));
        statusLabel.setText(formatStatus(st) + " · " + formatPaymentStatus(r.payment().status()));
        if (st == Reservation.Status.DIBATALKAN || st == Reservation.Status.KEDALUWARSA) {
            statusLabel.setForeground(Theme.DANGER);
            statusLabel.setBackground(new Color(254, 226, 226));
        } else if (paid) {
            statusLabel.setForeground(Theme.SUCCESS);
            statusLabel.setBackground(Theme.PRIMARY_LIGHT);
        } else {
            statusLabel.setForeground(Theme.WARNING);
            statusLabel.setBackground(new Color(254, 243, 199));
        }
        if (r.payment().paidAt() != null) {
            timestampLabel.setText("Dibayar " + r.payment().paidAt().format(TS_FMT));
        } else if (st == Reservation.Status.MENUNGGU_PEMBAYARAN) {
            timestampLabel.setText("Batas bayar " + r.paymentDeadline().format(TS_FMT));
        } else {
            timestampLabel.setText("-");
        }
    }

    private static String formatStatus(Reservation.Status st) {
        return switch (st) {
            case MENUNGGU_PEMBAYARAN -> "Menunggu Pembayaran";
            case DIKONFIRMASI -> "Dikonfirmasi";
            case SELESAI -> "Selesai";
            case DIBATALKAN -> "Dibatalkan";
            case KEDALUWARSA -> "Kedaluwarsa";
            case PENGAJUAN_PEMBATALAN -> "Pengajuan pembatalan";
        };
    }

    private static String formatPaymentStatus(Payment.Status st) {
        return switch (st) {
            case BELUM_DIBAYAR -> "Belum Dibayar";
            case LUNAS -> "Lunas";
            case DIBATALKAN -> "Dibatalkan";
        };
    }

    public void setOnViewHistory(Runnable r) {
        this.onViewHistory = r;
    }

    public void setOnBackToDashboard(Runnable r) {
        this.onBackToDashboard = r;
    }
}
