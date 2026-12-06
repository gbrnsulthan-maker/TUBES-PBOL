package com.sportfield.ui.admin;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/** Panel laporan reservasi dan transaksi untuk admin. */
public class ReportPanel extends JPanel {

    private DefaultTableModel tableModel;
    private JLabel totalReservasi;
    private JLabel totalPendapatan;
    private JLabel avgPerHari;
    private JComboBox<String> statusFilter;
    private JComboBox<String> periodeFilter;
    private StatisticsChartPanel chartsPanel;
    private List<Reservation> reservations = List.of();

    public ReportPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(Theme.PADDING, Theme.PADDING, Theme.PADDING, Theme.PADDING));
        buildUI();
    }

    private void buildUI() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // ── Title ──
        JLabel title = new JLabel("Laporan");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title);

        JLabel subtitle = new JLabel("Ringkasan reservasi dan pendapatan");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(subtitle);
        content.add(Box.createVerticalStrut(20));

        // ── Stats cards ──
        JPanel statsRow = new JPanel(new GridLayout(1, 3, 16, 0));
        statsRow.setOpaque(false);
        statsRow.setAlignmentX(LEFT_ALIGNMENT);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        totalReservasi = createStatCard(statsRow, "Total Seluruh Reservasi", "0", Theme.PRIMARY);
        totalPendapatan = createStatCard(statsRow, "Total Pendapatan", "Rp 0", Theme.SUCCESS);
        avgPerHari = createStatCard(statsRow, "Rata-rata/Hari", "0", Theme.INFO);

        content.add(statsRow);
        content.add(Box.createVerticalStrut(20));

        // ── Filter row ──
        CardPanel filterCard = new CardPanel();
        filterCard.setBorder(new EmptyBorder(14, 20, 14, 20));
        filterCard.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 0));
        filterCard.setAlignmentX(LEFT_ALIGNMENT);
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(Theme.FONT_BODY);
        filterLabel.setForeground(Theme.TEXT_SECONDARY);

        statusFilter =
                new JComboBox<>(
                        new String[] {
                            "Semua Status",
                            "Menunggu Pembayaran",
                            "Dikonfirmasi",
                            "Selesai",
                            "Dibatalkan",
                            "Kedaluwarsa"
                        });
        statusFilter.setFont(Theme.FONT_BODY);

        periodeFilter =
                new JComboBox<>(
                        new String[] {
                            "Semua Waktu",
                            "Hari Ini",
                            "7 Hari Terakhir",
                            "30 Hari Terakhir",
                            "Bulan Ini"
                        });
        periodeFilter.setFont(Theme.FONT_BODY);

        RoundedButton exportBtn = new RoundedButton("Ekspor CSV", RoundedButton.Style.OUTLINE);
        exportBtn.setPreferredSize(new Dimension(150, 36));

        filterCard.add(filterLabel);
        filterCard.add(statusFilter);
        filterCard.add(periodeFilter);
        filterCard.add(Box.createHorizontalStrut(20));
        filterCard.add(exportBtn);
        statusFilter.addActionListener(e -> refreshReport());
        periodeFilter.addActionListener(e -> refreshReport());
        exportBtn.addActionListener(e -> exportCsv());

        content.add(filterCard);
        content.add(Box.createVerticalStrut(16));

        chartsPanel = new StatisticsChartPanel();
        content.add(chartsPanel);
        content.add(Box.createVerticalStrut(16));

        // ── Table ──
        CardPanel tableCard = new CardPanel();
        tableCard.setBorder(new EmptyBorder(16, 16, 16, 16));
        tableCard.setLayout(new BorderLayout());
        tableCard.setAlignmentX(LEFT_ALIGNMENT);

        String[] columns = {
            "No", "ID", "Pelanggan", "Lapangan", "Tanggal", "Jam", "Total", "Status"
        };
        tableModel =
                new DefaultTableModel(columns, 0) {
                    @Override
                    public boolean isCellEditable(int r, int c) {
                        return false;
                    }
                };

        JTable table = new JTable(tableModel);
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(44);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setBackground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(Theme.BG_MAIN);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setPreferredSize(new Dimension(0, 40));

        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean sel, boolean focus, int row, int col) {
                        Component c =
                                super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                        if (!sel)
                            c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
                        setBorder(new EmptyBorder(0, 10, 0, 10));

                        if (col == 7 && v != null) {
                            String s = v.toString();
                            switch (s) {
                                case "DIKONFIRMASI":
                                    setForeground(Theme.SUCCESS);
                                    break;
                                case "MENUNGGU_PEMBAYARAN":
                                    setForeground(Theme.WARNING);
                                    break;
                                case "DIBATALKAN":
                                    setForeground(Theme.DANGER);
                                    break;
                                case "SELESAI":
                                    setForeground(Theme.INFO);
                                    break;
                                default:
                                    setForeground(Theme.TEXT_SECONDARY);
                            }
                        } else {
                            setForeground(Theme.TEXT_PRIMARY);
                        }
                        return c;
                    }
                });

        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(80);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(Color.WHITE);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        content.add(tableCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getViewport().setBackground(Theme.BG_MAIN);
        add(mainScroll, BorderLayout.CENTER);
    }

    private JLabel createStatCard(
            JPanel parent, String label, String value, Color accent) {
        CardPanel card = new CardPanel();
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.setLayout(new BorderLayout());

        // Color strip at left
        JPanel strip = new JPanel();
        strip.setPreferredSize(new Dimension(4, 0));
        strip.setBackground(accent);
        card.add(strip, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        info.setBorder(new EmptyBorder(0, 12, 0, 0));

        JLabel iconLabel = new JLabel(label);
        iconLabel.setFont(Theme.FONT_SMALL);
        iconLabel.setForeground(Theme.TEXT_SECONDARY);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valueLabel.setForeground(Theme.TEXT_PRIMARY);

        info.add(iconLabel);
        info.add(Box.createVerticalStrut(4));
        info.add(valueLabel);

        card.add(info, BorderLayout.CENTER);
        parent.add(card);
        return valueLabel;
    }

    // ── Public API ──

    public void setStats(int reservasi, long pendapatan, double rataRata) {
        totalReservasi.setText(String.valueOf(reservasi));
        totalPendapatan.setText("Rp " + DisplayFormat.money(pendapatan));
        avgPerHari.setText(String.format("%.1f", rataRata));
    }

    public void setReportData(List<Reservation> data) {
        reservations = List.copyOf(data);
        refreshReport();
    }

    private void refreshReport() {
        List<Reservation> data = filteredReservations();
        tableModel.setRowCount(0);
        for (Reservation r : data)
            tableModel.addRow(
                    new Object[] {
                        tableModel.getRowCount() + 1,
                        r.id(),
                        r.customerName(),
                        r.fieldName(),
                        DisplayFormat.date(r.date()),
                        r.start() + " - " + r.end(),
                        "Rp " + DisplayFormat.money(r.total()),
                        r.displayStatus().name()
                    });
        long revenue =
                data.stream()
                        .filter(r -> r.payment().status() == Payment.Status.LUNAS)
                        .mapToLong(Reservation::total)
                        .sum();
        long days = data.stream().map(Reservation::date).distinct().count();
        setStats(data.size(), revenue, days == 0 ? 0 : (double) data.size() / days);
        chartsPanel.setData(data);
    }

    private List<Reservation> filteredReservations() {
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate from =
                switch (periodeFilter.getSelectedIndex()) {
                    case 1 -> today;
                    case 2 -> today.minusDays(6);
                    case 3 -> today.minusDays(29);
                    case 4 -> today.withDayOfMonth(1);
                    default -> java.time.LocalDate.MIN;
                };
        String selected =
                statusFilter
                        .getSelectedItem()
                        .toString()
                        .toUpperCase(java.util.Locale.ROOT)
                        .replace(' ', '_');
        return reservations.stream()
                .filter(r ->
                        statusFilter.getSelectedIndex() == 0
                                || r.displayStatus().name().equals(selected))
                .filter(r ->
                        periodeFilter.getSelectedIndex() == 0
                                || (!r.date().isBefore(from) && !r.date().isAfter(today)))
                .toList();
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("laporan-reservasi.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.nio.file.Path file = chooser.getSelectedFile().toPath();
        if (java.nio.file.Files.exists(file)
                && JOptionPane.showConfirmDialog(
                                this,
                                "Timpa file laporan ini?",
                                "Ekspor",
                                JOptionPane.YES_NO_OPTION)
                        != JOptionPane.YES_OPTION) return;
        List<Reservation> rows = filteredReservations();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                writeCsv(file, rows);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(ReportPanel.this, "Laporan tersimpan.");
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(
                            ReportPanel.this, "Ekspor gagal: " + e.getMessage());
                }
            }
        }.execute();
    }

    public static void writeCsv(java.nio.file.Path file, List<Reservation> rows)
            throws java.io.IOException {
        try (var writer =
                java.nio.file.Files.newBufferedWriter(
                        file, java.nio.charset.StandardCharsets.UTF_8)) {
            writer.write("ID,Pelanggan,Lapangan,Tanggal,Mulai,Selesai,Total,Status,Pembayaran\n");
            for (Reservation r : rows)
                writer.write(
                        String.join(
                                        ",",
                                        csv(r.id()),
                                        csv(r.customerName()),
                                        csv(r.fieldName()),
                                        csv(r.date().toString()),
                                        csv(r.start().toString()),
                                        csv(r.end().toString()),
                                        Long.toString(r.total()),
                                        csv(r.displayStatus().name()),
                                        csv(r.payment().status().name()))
                                + "\n");
        }
    }

    private static String csv(String value) {
        if (value.matches("^[=+@-].*")) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
