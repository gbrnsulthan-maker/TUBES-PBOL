package com.sportfield.ui.admin;

import com.sportfield.model.Payment;
import com.sportfield.model.Reservation;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.SpinnerDateModel;

/** Admin reservation report with shared filtered data for statistics, charts, table, and export. */
public class ReportPanel extends JPanel {
    private enum PeriodOption {
        ALL("Semua Waktu"),
        TODAY("Hari Ini"),
        LAST_7("7 Hari Terakhir"),
        LAST_30("30 Hari Terakhir"),
        THIS_MONTH("Bulan Ini"),
        CUSTOM("Rentang Tanggal");

        private final String label;

        PeriodOption(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record DateRange(LocalDate from, LocalDate to) {}

    private DefaultTableModel tableModel;
    private JLabel totalReservasi;
    private JLabel totalPendapatan;
    private JLabel avgPerHari;
    private JLabel resultCount;
    private JComboBox<String> statusFilter;
    private JComboBox<PeriodOption> periodeFilter;
    private StatisticsChartPanel chartsPanel;
    private List<Reservation> reservations = List.of();
    private List<Reservation> filteredData = List.of();
    private JTable table;
    private JScrollPane tableScroll;
    private JPanel emptyTable;
    private JPanel tableBody;
    private JLabel rangeDisplay;
    private DateRange customRange;
    private PeriodOption previousPeriod = PeriodOption.ALL;
    private boolean changingPeriod;

    public ReportPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(18, 24, 18, 24));
        buildUI();
    }

    private void buildUI() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel title = new JLabel("Laporan");
        title.setFont(Theme.FONT_TITLE.deriveFont(27f));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title);

        JLabel subtitle =
                new JLabel(
                        "Reservasi dan pendapatan lunas menurut tanggal bermain.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        subtitle.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, subtitle.getPreferredSize().height));
        content.add(subtitle);
        content.add(Box.createVerticalStrut(14));

        JPanel statsRow = new JPanel(new GridLayout(1, 3, 14, 0));
        statsRow.setOpaque(false);
        statsRow.setAlignmentX(LEFT_ALIGNMENT);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        totalReservasi = createStatCard(statsRow, "Total Reservasi", "0", Theme.PRIMARY);
        totalPendapatan = createStatCard(statsRow, "Pendapatan Lunas", "Rp 0", Theme.SUCCESS);
        avgPerHari = createStatCard(statsRow, "Rata-rata per Hari", "0", Theme.INFO);
        content.add(statsRow);
        content.add(Box.createVerticalStrut(14));

        content.add(buildFilterCard());
        content.add(Box.createVerticalStrut(14));

        chartsPanel = new StatisticsChartPanel();
        content.add(chartsPanel);
        content.add(Box.createVerticalStrut(14));
        content.add(buildTableCard());

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        mainScroll.getViewport().setBackground(Theme.BG_MAIN);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScroll, BorderLayout.CENTER);
    }

    private JLabel createStatCard(JPanel parent, String label, String value, Color accent) {
        CardPanel card = new CardPanel();
        card.setBorder(new EmptyBorder(13, 16, 13, 16));
        card.setLayout(new BorderLayout(12, 0));

        JPanel accentBar = new JPanel();
        accentBar.setPreferredSize(new Dimension(4, 0));
        accentBar.setBackground(accent);
        card.add(accentBar, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel caption = new JLabel(label);
        caption.setFont(Theme.FONT_SMALL);
        caption.setForeground(Theme.TEXT_SECONDARY);
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(Theme.FONT_TITLE.deriveFont(23f));
        valueLabel.setForeground(Theme.TEXT_PRIMARY);
        info.add(caption);
        info.add(Box.createVerticalStrut(5));
        info.add(valueLabel);

        card.add(info, BorderLayout.CENTER);
        parent.add(card);
        return valueLabel;
    }

    private CardPanel buildFilterCard() {
        CardPanel filterCard = new CardPanel();
        filterCard.setLayout(new BorderLayout(14, 0));
        filterCard.setBorder(new EmptyBorder(11, 16, 11, 16));
        filterCard.setAlignmentX(LEFT_ALIGNMENT);
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));

        JLabel filterLabel = new JLabel("Filter");
        filterLabel.setFont(Theme.FONT_BODY);
        filterLabel.setForeground(Theme.TEXT_SECONDARY);
        filterCard.add(filterLabel, BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        statusFilter =
                new JComboBox<>(
                        new String[] {
                            "Semua Status",
                            "Menunggu Pembayaran",
                            "Dikonfirmasi",
                            "Selesai",
                            "Dibatalkan",
                            "Kedaluwarsa", "Pengajuan pembatalan"
                        });
        statusFilter.setFont(Theme.FONT_BODY);
        statusFilter.setPreferredSize(new Dimension(190, 36));

        periodeFilter = new JComboBox<>(new DefaultComboBoxModel<>(PeriodOption.values()));
        periodeFilter.setFont(Theme.FONT_BODY);
        periodeFilter.setPreferredSize(new Dimension(160, 36));

        rangeDisplay = new JLabel("Semua tanggal tersedia");
        rangeDisplay.setFont(Theme.FONT_SMALL);
        rangeDisplay.setForeground(Theme.TEXT_SECONDARY);
        rangeDisplay.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER),
                        new EmptyBorder(8, 10, 8, 10)));
        rangeDisplay.setPreferredSize(new Dimension(220, 36));

        RoundedButton exportButton =
                new RoundedButton("Ekspor CSV", RoundedButton.Style.OUTLINE);
        exportButton.setPreferredSize(new Dimension(142, 36));
        controls.add(statusFilter);
        controls.add(periodeFilter);
        controls.add(rangeDisplay);
        controls.add(exportButton);
        filterCard.add(controls, BorderLayout.CENTER);

        statusFilter.addActionListener(event -> refreshReport());
        periodeFilter.addActionListener(this::periodChanged);
        exportButton.addActionListener(event -> exportCsv());
        return filterCard;
    }

    private CardPanel buildTableCard() {
        CardPanel tableCard = new CardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        tableCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel headingLabel = new JLabel("Daftar Reservasi");
        headingLabel.setFont(Theme.FONT_HEADING.deriveFont(16f));
        headingLabel.setForeground(Theme.TEXT_PRIMARY);
        resultCount = new JLabel("0 reservasi");
        resultCount.setFont(Theme.FONT_SMALL);
        resultCount.setForeground(Theme.TEXT_SECONDARY);
        heading.add(headingLabel, BorderLayout.WEST);
        heading.add(resultCount, BorderLayout.EAST);
        tableCard.add(heading, BorderLayout.NORTH);

        String[] columns = {
            "ID Reservasi", "Pelanggan", "Lapangan", "Tanggal Bermain", "Waktu", "Total", "Status", "Pembayaran"
        };
        tableModel =
                new DefaultTableModel(columns, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return false;
                    }
                };
        table = new JTable(tableModel);
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(39);
        table.setShowGrid(false);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Color.WHITE);
        table.setFillsViewportHeight(false);
        table.setAutoCreateRowSorter(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_SMALL.deriveFont(java.awt.Font.BOLD));
        header.setBackground(new Color(247, 248, 246));
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setPreferredSize(new Dimension(0, 34));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable source,
                            Object value,
                            boolean selected,
                            boolean focus,
                            int row,
                            int column) {
                        super.getTableCellRendererComponent(
                                source, value, selected, focus, row, column);
                        setFont(Theme.FONT_SMALL.deriveFont(java.awt.Font.BOLD));
                        setForeground(Theme.TEXT_SECONDARY);
                        setBackground(new Color(247, 248, 246));
                        setHorizontalAlignment(CENTER);
                        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
                        return this;
                    }
                });
        table.setDefaultRenderer(Object.class, new ReportCellRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(120);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(155);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(95);
        table.getColumnModel().getColumn(5).setPreferredWidth(110);
        table.getColumnModel().getColumn(6).setPreferredWidth(145);
        table.getColumnModel().getColumn(7).setPreferredWidth(140);

        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(null);
        tableScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.getVerticalScrollBar().setUnitIncrement(14);

        emptyTable = new JPanel(new BorderLayout());
        emptyTable.setOpaque(false);
        JLabel emptyLabel = new JLabel("Belum ada reservasi pada periode ini", JLabel.CENTER);
        emptyLabel.setFont(Theme.FONT_BODY);
        emptyLabel.setForeground(Theme.TEXT_SECONDARY);
        emptyTable.add(emptyLabel, BorderLayout.CENTER);
        tableBody = new JPanel(new java.awt.CardLayout());
        tableBody.setOpaque(false);
        tableBody.add(tableScroll, "rows");
        tableBody.add(emptyTable, "empty");
        tableCard.add(tableBody, BorderLayout.CENTER);
        return tableCard;
    }

    private void periodChanged(ActionEvent event) {
        if (changingPeriod) return;
        PeriodOption selected = (PeriodOption) periodeFilter.getSelectedItem();
        if (selected == PeriodOption.CUSTOM) {
            if (!chooseDateRange()) {
                changingPeriod = true;
                periodeFilter.setSelectedItem(previousPeriod);
                changingPeriod = false;
                return;
            }
        } else {
            previousPeriod = selected;
        }
        refreshReport();
    }

    private boolean chooseDateRange() {
        LocalDate today = LocalDate.now();
        LocalDate initialFrom = customRange == null ? today.minusDays(6) : customRange.from();
        LocalDate initialTo = customRange == null ? today : customRange.to();
        JSpinner from = dateSpinner(initialFrom);
        JSpinner to = dateSpinner(initialTo);
        JPanel fields = new JPanel(new GridLayout(2, 2, 10, 10));
        fields.add(new JLabel("Dari tanggal"));
        fields.add(from);
        fields.add(new JLabel("Sampai tanggal"));
        fields.add(to);

        int answer =
                JOptionPane.showConfirmDialog(
                        this,
                        fields,
                        "Pilih Rentang Tanggal",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return false;

        LocalDate fromDate = localDate((Date) from.getValue());
        LocalDate toDate = localDate((Date) to.getValue());
        if (fromDate.isAfter(toDate)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Tanggal awal tidak boleh melewati tanggal akhir.",
                    "Rentang tanggal tidak valid",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
        customRange = new DateRange(fromDate, toDate);
        previousPeriod = PeriodOption.CUSTOM;
        return true;
    }

    private static JSpinner dateSpinner(LocalDate value) {
        Date date = Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner spinner = new JSpinner(new SpinnerDateModel(date, null, null, java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd/MM/yyyy"));
        spinner.setPreferredSize(new Dimension(145, 34));
        return spinner;
    }

    private static LocalDate localDate(Date value) {
        return value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public void setStats(int reservasi, long pendapatan, double rataRata) {
        totalReservasi.setText(Integer.toString(reservasi));
        totalPendapatan.setText("Rp " + DisplayFormat.money(pendapatan));
        avgPerHari.setText(String.format(Locale.forLanguageTag("id-ID"), "%.1f", rataRata));
    }

    public void setReportData(List<Reservation> data) {
        reservations = List.copyOf(data);
        refreshReport();
    }

    private void refreshReport() {
        DateRange range = selectedRange();
        filteredData = filteredReservations(range);
        tableModel.setRowCount(0);
        List<Reservation> rows =
                filteredData.stream()
                        .sorted(Comparator.comparing(Reservation::createdAt).reversed())
                        .toList();
        for (Reservation row : rows) {
            tableModel.addRow(
                    new Object[] {
                        DisplayFormat.reservationId(row.id()),
                        row.customerName(),
                        row.fieldName(),
                        DisplayFormat.date(row.date()),
                        row.start() + " - " + row.end(),
                        "Rp " + DisplayFormat.money(row.total()),
                        DisplayFormat.reservationStatus(row.displayStatus()),
                        DisplayFormat.payment(row.payment())
                    });
        }

        long revenue =
                filteredData.stream()
                        .filter(row -> row.payment().status() == Payment.Status.LUNAS)
                        .mapToLong(Reservation::total)
                        .sum();
        long days =
                range.from() == null || range.to() == null
                        ? 0
                        : ChronoUnit.DAYS.between(range.from(), range.to()) + 1;
        setStats(
                filteredData.size(),
                revenue,
                days == 0 ? 0 : (double) filteredData.size() / days);
        resultCount.setText(filteredData.size() + " reservasi");
        updateRangeDisplay(range);
        ((java.awt.CardLayout) tableBody.getLayout())
                .show(tableBody, filteredData.isEmpty() ? "empty" : "rows");
        int visibleRows = Math.min(5, Math.max(1, filteredData.size()));
        tableScroll.setPreferredSize(new Dimension(0, 34 + visibleRows * table.getRowHeight()));
        chartsPanel.setData(filteredData, range.from(), range.to());
        revalidate();
        repaint();
    }

    private void updateRangeDisplay(DateRange range) {
        if (range.from() == null || range.to() == null) {
            rangeDisplay.setText("Tidak ada tanggal tersedia");
        } else if (range.from().equals(range.to())) {
            rangeDisplay.setText(DisplayFormat.date(range.from()));
        } else {
            rangeDisplay.setText(DisplayFormat.date(range.from()) + " – " + DisplayFormat.date(range.to()));
        }
        rangeDisplay.setToolTipText(rangeDisplay.getText());
    }

    private DateRange selectedRange() {
        PeriodOption period = (PeriodOption) periodeFilter.getSelectedItem();
        LocalDate today = LocalDate.now();
        return switch (period == null ? PeriodOption.ALL : period) {
            case TODAY -> new DateRange(today, today);
            case LAST_7 -> new DateRange(today.minusDays(6), today);
            case LAST_30 -> new DateRange(today.minusDays(29), today);
            case THIS_MONTH -> new DateRange(today.withDayOfMonth(1), today);
            case CUSTOM -> customRange == null ? new DateRange(today, today) : customRange;
            case ALL -> allTimeRange();
        };
    }

    private DateRange allTimeRange() {
        if (reservations.isEmpty()) return new DateRange(null, null);
        LocalDate from =
                reservations.stream().map(Reservation::date).min(LocalDate::compareTo).orElseThrow();
        LocalDate to =
                reservations.stream().map(Reservation::date).max(LocalDate::compareTo).orElseThrow();
        return new DateRange(from, to);
    }

    private List<Reservation> filteredReservations(DateRange range) {
        String selectedStatus = (String) statusFilter.getSelectedItem();
        return reservations.stream()
                .filter(
                        row ->
                                "Semua Status".equals(selectedStatus)
                                        || DisplayFormat.reservationStatus(row.displayStatus())
                                                .equals(selectedStatus))
                .filter(
                        row ->
                                range.from() == null
                                        || (!row.date().isBefore(range.from())
                                                && !row.date().isAfter(range.to())))
                .toList();
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Ekspor Laporan Reservasi");
        chooser.setSelectedFile(new java.io.File("laporan-reservasi.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path file = chooser.getSelectedFile().toPath();
        if (Files.exists(file)
                && JOptionPane.showConfirmDialog(
                                this,
                                "Timpa file laporan ini?",
                                "Konfirmasi Ekspor",
                                JOptionPane.YES_NO_OPTION)
                        != JOptionPane.YES_OPTION) return;

        List<Reservation> rows = List.copyOf(filteredData);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                writeCsv(file, rows);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            ReportPanel.this,
                            "Laporan tersimpan di:\n" + file.toAbsolutePath(),
                            "Ekspor Berhasil",
                            JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    showExportError(error);
                } catch (ExecutionException error) {
                    showExportError(error.getCause() == null ? error : error.getCause());
                }
            }
        }.execute();
    }

    private void showExportError(Throwable error) {
        JOptionPane.showMessageDialog(
                ReportPanel.this,
                "Ekspor gagal: " + error.getMessage(),
                "Ekspor Gagal",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void writeCsv(Path file, List<Reservation> rows) throws IOException {
        try (var writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("ID,Pelanggan,Lapangan,Tanggal,Mulai,Selesai,Total,Status,Pembayaran\n");
            for (Reservation row : rows) {
                writer.write(
                        String.join(
                                        ",",
                                        csv(row.id()),
                                        csv(row.customerName()),
                                        csv(row.fieldName()),
                                        csv(row.date().toString()),
                                        csv(row.start().toString()),
                                        csv(row.end().toString()),
                                        Long.toString(row.total()),
                                        csv(DisplayFormat.reservationStatus(row.displayStatus())),
                                        csv(DisplayFormat.payment(row.payment())))
                                + "\n");
            }
        }
    }

    private static String csv(String value) {
        if (value.matches("^[=+@-].*")) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static final class ReportCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            setBorder(new EmptyBorder(0, 9, 0, 9));
            setFont(Theme.FONT_BODY);
            setForeground(Theme.TEXT_PRIMARY);
            setBackground(selected ? Theme.PRIMARY_LIGHT : (row % 2 == 0 ? Color.WHITE : new Color(249, 250, 249)));
            if (column == 6 && value != null) {
                String status = value.toString();
                setForeground(
                        switch (status) {
                            case "Dikonfirmasi" -> Theme.SUCCESS;
                            case "Menunggu Pembayaran" -> Theme.WARNING;
                            case "Dibatalkan" -> Theme.DANGER;
                            case "Selesai" -> Theme.INFO;
                            default -> Theme.TEXT_SECONDARY;
                        });
            }
            return this;
        }
    }
}
