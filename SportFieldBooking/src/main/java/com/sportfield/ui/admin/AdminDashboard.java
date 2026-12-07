package com.sportfield.ui.admin;

import com.sportfield.model.Payment;
import com.sportfield.model.PaymentMethod;
import com.sportfield.model.Reservation;
import com.sportfield.model.SportField;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;

public class AdminDashboard extends JPanel {
    private static final List<Reservation.Status> STATUS_ORDER =
            List.of(
                    Reservation.Status.DIKONFIRMASI,
                    Reservation.Status.MENUNGGU_PEMBAYARAN,
                    Reservation.Status.SELESAI,
                    Reservation.Status.DIBATALKAN,
                    Reservation.Status.KEDALUWARSA,
                    Reservation.Status.PENGAJUAN_PEMBATALAN);
    private static final Locale INDONESIAN_LOCALE = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter RANGE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", INDONESIAN_LOCALE);
    private static final DateTimeFormatter DAILY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM", INDONESIAN_LOCALE);
    private static final DateTimeFormatter MONTHLY_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM yy", INDONESIAN_LOCALE);
    private static final EnumMap<Reservation.Status, Color> STATUS_COLORS =
            new EnumMap<>(Reservation.Status.class);

    static {
        STATUS_COLORS.put(Reservation.Status.DIKONFIRMASI, new Color(22, 163, 74));
        STATUS_COLORS.put(Reservation.Status.MENUNGGU_PEMBAYARAN, new Color(217, 119, 6));
        STATUS_COLORS.put(Reservation.Status.SELESAI, new Color(59, 130, 246));
        STATUS_COLORS.put(Reservation.Status.DIBATALKAN, new Color(220, 38, 38));
        STATUS_COLORS.put(Reservation.Status.KEDALUWARSA, new Color(148, 163, 184));
        STATUS_COLORS.put(Reservation.Status.PENGAJUAN_PEMBATALAN, new Color(112, 99, 132));
    }

    private final JLabel lblTotalLapangan = new JLabel("0");
    private final JLabel lblReservasiHariIni = new JLabel("0");
    private final JLabel lblMenungguKonfirmasi = new JLabel("0");
    private final JLabel lblPendapatan = new JLabel("Rp 0");
    private final JLabel dateLabel = new JLabel();

    private final DefaultTableModel reservationTableModel;
    private final JTable reservationTable;
    private final List<Reservation> recentData = new ArrayList<>();
    private final CardPanel reservationCard;
    private final CardPanel activityCard;
    private final JPanel reservationTableHost;
    private final CardLayout reservationTableLayout;
    private final JPanel activityListPanel;
    private final ReservationLineChart reservationChart = new ReservationLineChart();
    private final StatusDistributionPanel statusChart = new StatusDistributionPanel();
    private final List<Reservation> dashboardReservations = new ArrayList<>();
    private JLabel reservationChartHeading;
    private JLabel reservationRangeLabel;
    private RoundedButton chooseReservationRangeButton;
    private RoundedButton resetReservationRangeButton;
    private LocalDate customRangeStart;
    private LocalDate customRangeEnd;

    public AdminDashboard() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);

        ScrollableContent content = new ScrollableContent();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(24, 24, 24, 24));

        content.add(buildHeader());
        content.add(Box.createVerticalStrut(16));
        content.add(buildStatsRow());
        content.add(Box.createVerticalStrut(16));
        content.add(buildChartsRow());
        content.add(Box.createVerticalStrut(16));

        String[] columns = {"ID Reservasi", "Pelanggan", "Lapangan", "Tanggal", "Status", "Aksi"};
        reservationTableModel =
                new DefaultTableModel(columns, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return column == 5;
                    }
                };
        reservationTable = new JTable(reservationTableModel);
        styleTable(reservationTable);
        reservationTable.setAutoCreateRowSorter(true);
        reservationTable.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());
        reservationTable.getColumnModel().getColumn(5).setCellRenderer(new ActionButtonRenderer());
        reservationTable.getColumnModel().getColumn(5).setCellEditor(new ActionButtonEditor());

        JScrollPane tableScroll = new JScrollPane(reservationTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Theme.BG_WHITE);
        reservationTableLayout = new CardLayout();
        reservationTableHost = new JPanel(reservationTableLayout);
        reservationTableHost.setOpaque(false);
        reservationTableHost.add(tableScroll, "TABLE");
        reservationTableHost.add(emptyState("Belum ada reservasi."), "EMPTY");

        reservationCard = createReservationCard(reservationTableHost);
        activityListPanel = new JPanel();
        activityListPanel.setLayout(new BoxLayout(activityListPanel, BoxLayout.Y_AXIS));
        activityListPanel.setOpaque(false);
        activityCard = createActivityCard(activityListPanel);

        content.add(buildBottomRow());

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(BorderFactory.createEmptyBorder());
        mainScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        mainScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        mainScroll.getViewport().setBackground(Theme.BG_MAIN);
        add(mainScroll, BorderLayout.CENTER);

        setDashboardData(List.of(), List.of());
    }

    private JPanel buildHeader() {
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setOpaque(false);
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        topBar.setAlignmentX(LEFT_ALIGNMENT);

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Dashboard Admin");
        title.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 28f));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Dashboard SportField");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(3));
        titlePanel.add(subtitle);

        dateLabel.setFont(Theme.FONT_BODY);
        dateLabel.setForeground(Theme.TEXT_PRIMARY);
        dateLabel.setOpaque(true);
        dateLabel.setBackground(Theme.BG_WHITE);
        dateLabel.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER_GLASS),
                        new EmptyBorder(8, 12, 8, 12)));

        topBar.add(titlePanel, BorderLayout.WEST);
        topBar.add(dateLabel, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildStatsRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 84));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        row.setAlignmentX(LEFT_ALIGNMENT);

        row.add(
                createStatCard(
                        "Total Lapangan",
                        lblTotalLapangan,
                        new Color(237, 247, 241),
                        "Menghitung lapangan aktif dan tersedia."));
        row.add(
                createStatCard(
                        "Reservasi Hari Ini",
                        lblReservasiHariIni,
                        new Color(238, 247, 241),
                        "Berdasarkan tanggal bermain; batal dan kedaluwarsa dikecualikan."));
        row.add(
                createStatCard(
                        "Menunggu Konfirmasi",
                        lblMenungguKonfirmasi,
                        new Color(255, 246, 232),
                        "Pembayaran tunai belum dibayar dan belum kedaluwarsa."));
        row.add(
                createStatCard(
                        "Total Pendapatan",
                        lblPendapatan,
                        new Color(245, 241, 250),
                        "Jumlah total pembayaran dengan status lunas."));
        return row;
    }

    private CardPanel createStatCard(String title, JLabel value, Color background, String tooltip) {
        CardPanel card = new CardPanel(16, false, false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(background);
        card.setBorder(new EmptyBorder(14, 18, 12, 16));
        card.setToolTipText(tooltip);

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.FONT_BODY.deriveFont(12f));
        heading.setForeground(Theme.TEXT_SECONDARY);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        heading.setToolTipText(tooltip);

        value.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 24f));
        value.setForeground(Theme.TEXT_PRIMARY);
        value.setAlignmentX(LEFT_ALIGNMENT);
        value.setToolTipText(tooltip);

        card.add(heading);
        card.add(Box.createVerticalStrut(6));
        card.add(value);
        return card;
    }

    private JPanel buildChartsRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 238));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 238));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(createReservationChartCard());
        row.add(
                createChartCard(
                        "Status Reservasi",
                        "Jumlah reservasi menurut status terkini.",
                        statusChart));
        return row;
    }

    private CardPanel createReservationChartCard() {
        CardPanel card = new CardPanel(16, false, true);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 12, 16));
        card.setBackground(Theme.BG_WHITE);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        reservationChartHeading = new JLabel("Statistik Reservasi (7 Hari Terakhir)");
        reservationChartHeading.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 17f));
        reservationChartHeading.setForeground(Theme.TEXT_PRIMARY);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.TRAILING, 5, 0));
        controls.setOpaque(false);
        chooseReservationRangeButton =
                new RoundedButton("Tanggal", RoundedButton.Style.OUTLINE);
        chooseReservationRangeButton.setPreferredSize(new Dimension(76, 29));
        chooseReservationRangeButton.setToolTipText("Pilih rentang tanggal reservasi");
        chooseReservationRangeButton.addActionListener(e -> showReservationRangeDialog());
        resetReservationRangeButton = new RoundedButton("7 Hari", RoundedButton.Style.OUTLINE);
        resetReservationRangeButton.setPreferredSize(new Dimension(68, 29));
        resetReservationRangeButton.setToolTipText("Kembali ke 7 hari terakhir");
        resetReservationRangeButton.addActionListener(e -> resetReservationDateRange());
        controls.add(chooseReservationRangeButton);
        controls.add(resetReservationRangeButton);
        titleRow.add(reservationChartHeading, BorderLayout.CENTER);
        titleRow.add(controls, BorderLayout.EAST);

        JPanel descriptionRow = new JPanel(new BorderLayout(8, 0));
        descriptionRow.setOpaque(false);
        JLabel description = new JLabel("Semua status menurut tanggal bermain.");
        description.setFont(Theme.FONT_SMALL);
        description.setForeground(Theme.TEXT_SECONDARY);
        reservationRangeLabel = new JLabel();
        reservationRangeLabel.setFont(Theme.FONT_SMALL);
        reservationRangeLabel.setForeground(Theme.TEXT_SECONDARY);
        reservationRangeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        descriptionRow.add(description, BorderLayout.CENTER);
        descriptionRow.add(reservationRangeLabel, BorderLayout.EAST);

        header.add(titleRow);
        header.add(Box.createVerticalStrut(2));
        header.add(descriptionRow);
        card.add(header, BorderLayout.NORTH);
        card.add(reservationChart, BorderLayout.CENTER);
        return card;
    }

    private CardPanel createChartCard(String title, String note, JComponent chart) {
        CardPanel card = new CardPanel(16, false, true);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 12, 16));
        card.setBackground(Theme.BG_WHITE);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 17f));
        heading.setForeground(Theme.TEXT_PRIMARY);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        JLabel description = new JLabel(note);
        description.setFont(Theme.FONT_SMALL);
        description.setForeground(Theme.TEXT_SECONDARY);
        description.setAlignmentX(LEFT_ALIGNMENT);
        header.add(heading);
        header.add(Box.createVerticalStrut(2));
        header.add(description);

        card.add(header, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBottomRow() {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);

        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 0.66;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 8);
        row.add(reservationCard, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 0.34;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        right.insets = new Insets(0, 8, 0, 0);
        row.add(activityCard, right);
        return row;
    }

    private CardPanel createReservationCard(JComponent content) {
        CardPanel card = new CardPanel(16, false, true);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setBackground(Theme.BG_WHITE);
        JLabel title = new JLabel("Reservasi Terbaru");
        title.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 17f));
        title.setForeground(Theme.TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private CardPanel createActivityCard(JComponent content) {
        CardPanel card = new CardPanel(16, false, true);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setBackground(Theme.BG_WHITE);
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        JLabel title = new JLabel("Ringkasan Reservasi Terbaru");
        title.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 17f));
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Status terkini; urut waktu dibuat.");
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);
        card.add(header, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.getViewport().setBackground(Theme.BG_WHITE);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    public void setDashboardData(List<SportField> fields, List<Reservation> reservations) {
        List<SportField> fieldRows = List.copyOf(fields);
        List<Reservation> rows = List.copyOf(reservations);
        LocalDate today = LocalDate.now();
        dateLabel.setText(
                today.format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy", INDONESIAN_LOCALE)));

        long activeFields = fieldRows.stream().filter(SportField::active).count();
        long todayReservations =
                rows.stream()
                        .filter(r -> r.date().equals(today))
                        .filter(
                                r -> {
                                    Reservation.Status status = r.displayStatus();
                                    return status != Reservation.Status.DIBATALKAN
                                            && status != Reservation.Status.KEDALUWARSA;
                                })
                        .count();
        long awaitingConfirmation =
                rows.stream()
                        .filter(
                                r ->
                                        r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN
                                                && r.payment().method() == PaymentMethod.TUNAI
                                                && r.payment().status()
                                                        == Payment.Status.BELUM_DIBAYAR
                                                && !r.isPaymentExpired())
                        .count();
        long revenue =
                rows.stream()
                        .filter(r -> r.payment().status() == Payment.Status.LUNAS)
                        .mapToLong(Reservation::total)
                        .sum();

        lblTotalLapangan.setText(Long.toString(activeFields));
        lblReservasiHariIni.setText(Long.toString(todayReservations));
        lblMenungguKonfirmasi.setText(Long.toString(awaitingConfirmation));
        lblPendapatan.setText("Rp " + DisplayFormat.money(revenue));

        dashboardReservations.clear();
        dashboardReservations.addAll(rows);
        EnumMap<Reservation.Status, Integer> statusCounts = new EnumMap<>(Reservation.Status.class);
        for (Reservation.Status status : STATUS_ORDER) statusCounts.put(status, 0);
        for (Reservation reservation : rows) {
            statusCounts.merge(reservation.displayStatus(), 1, Integer::sum);
        }

        updateReservationChart(today);
        statusChart.setCounts(statusCounts);

        recentData.clear();
        recentData.addAll(
                rows.stream()
                        .sorted(
                                Comparator.comparing(Reservation::createdAt)
                                        .reversed()
                                        .thenComparing(Reservation::id))
                        .limit(5)
                        .toList());
        reservationTableModel.setRowCount(0);
        activityListPanel.removeAll();

        for (Reservation reservation : recentData) {
            reservationTableModel.addRow(
                    new Object[] {
                        shortId(reservation.id()),
                        reservation.customerName(),
                        reservation.fieldName(),
                        DisplayFormat.date(reservation.date()),
                        statusLabel(reservation.displayStatus()),
                        ""
                    });
        }

        if (recentData.isEmpty()) {
            activityListPanel.add(emptyState("Belum ada reservasi."));
            reservationTableLayout.show(reservationTableHost, "EMPTY");
        } else {
            reservationTableLayout.show(reservationTableHost, "TABLE");
            for (int i = 0; i < Math.min(3, recentData.size()); i++) {
                addReservationSummary(recentData.get(i));
            }
        }

        int rowCount = recentData.size();
        int cardHeight = Math.max(120, 103 + rowCount * reservationTable.getRowHeight());
        Dimension cardSize = new Dimension(0, cardHeight);
        reservationCard.setPreferredSize(cardSize);
        reservationCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, cardHeight));
        activityCard.setPreferredSize(cardSize);
        activityCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, cardHeight));
        activityListPanel.revalidate();
        activityListPanel.repaint();
    }

    private void showReservationRangeDialog() {
        LocalDate today = LocalDate.now();
        LocalDate defaultStart = today.minusDays(6);
        LocalDate start = customRangeStart == null ? defaultStart : customRangeStart;
        LocalDate end = customRangeEnd == null ? today : customRangeEnd;

        JSpinner startSpinner = createDateSpinner(start);
        JSpinner endSpinner = createDateSpinner(end);
        JPanel form = new JPanel(new GridLayout(2, 2, 10, 10));
        form.add(new JLabel("Dari tanggal"));
        form.add(startSpinner);
        form.add(new JLabel("Sampai tanggal"));
        form.add(endSpinner);

        int result =
                JOptionPane.showConfirmDialog(
                        this,
                        form,
                        "Pilih Rentang Tanggal Reservasi",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        LocalDate selectedStart = spinnerDate(startSpinner);
        LocalDate selectedEnd = spinnerDate(endSpinner);
        if (selectedStart.isAfter(selectedEnd)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Tanggal awal harus sama dengan atau sebelum tanggal akhir.",
                    "Rentang Tanggal Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        setReservationDateRange(selectedStart, selectedEnd);
    }

    private static JSpinner createDateSpinner(LocalDate date) {
        java.util.Date value =
                java.util.Date.from(date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        JSpinner spinner =
                new JSpinner(
                        new SpinnerDateModel(
                                value, null, null, java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd/MM/yyyy"));
        return spinner;
    }

    private static LocalDate spinnerDate(JSpinner spinner) {
        java.util.Date value = (java.util.Date) spinner.getValue();
        return value.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
    }

    void setReservationDateRange(LocalDate start, LocalDate end) {
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
        customRangeStart = start;
        customRangeEnd = end;
        updateReservationChart(LocalDate.now());
    }

    void resetReservationDateRange() {
        customRangeStart = null;
        customRangeEnd = null;
        updateReservationChart(LocalDate.now());
    }

    private void updateReservationChart(LocalDate today) {
        LocalDate start = customRangeStart == null ? today.minusDays(6) : customRangeStart;
        LocalDate end = customRangeEnd == null ? today : customRangeEnd;
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        boolean daily = days <= 14;
        boolean weekly = days > 14 && days <= 90;

        List<LocalDate> bucketDates = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        if (daily) {
            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                bucketDates.add(date);
                labels.add(date.format(DAILY_DATE_FORMAT));
            }
        } else if (weekly) {
            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(7)) {
                bucketDates.add(date);
                labels.add(date.format(DAILY_DATE_FORMAT));
            }
        } else {
            for (LocalDate date = start.withDayOfMonth(1);
                    !date.isAfter(end);
                    date = date.plusMonths(1)) {
                bucketDates.add(date);
                labels.add(date.format(MONTHLY_DATE_FORMAT));
            }
        }

        Map<LocalDate, Integer> bucketCounts = new LinkedHashMap<>();
        for (LocalDate date : bucketDates) bucketCounts.put(date, 0);
        for (Reservation reservation : dashboardReservations) {
            LocalDate date = reservation.date();
            if (date.isBefore(start) || date.isAfter(end)) continue;
            LocalDate bucket;
            if (daily) {
                bucket = date;
            } else if (weekly) {
                long offset = ChronoUnit.DAYS.between(start, date);
                bucket = start.plusDays((offset / 7) * 7);
            } else {
                bucket = date.withDayOfMonth(1);
            }
            bucketCounts.merge(bucket, 1, Integer::sum);
        }

        List<Integer> counts = bucketDates.stream().map(bucketCounts::get).toList();
        reservationChart.setData(bucketDates, counts, labels);
        reservationChartHeading.setText(
                customRangeStart == null
                        ? "Statistik Reservasi (7 Hari Terakhir)"
                        : "Statistik Reservasi (Rentang Tanggal)");
        reservationRangeLabel.setText(
                start.format(RANGE_DATE_FORMAT)
                        + " – "
                        + end.format(RANGE_DATE_FORMAT));
        String grouping = daily ? "Harian" : weekly ? "Mingguan" : "Bulanan";
        if (!daily) {
            reservationRangeLabel.setText(
                    reservationRangeLabel.getText()
                            + " · "
                            + grouping.toLowerCase(INDONESIAN_LOCALE));
        }
        reservationRangeLabel.setToolTipText(
                reservationRangeLabel.getText());
        reservationChart.setToolTipText(
                "Jumlah reservasi menurut tanggal bermain, ditampilkan "
                        + grouping.toLowerCase(INDONESIAN_LOCALE)
                        + ".");
        resetReservationRangeButton.setEnabled(customRangeStart != null);
        revalidate();
        repaint();
    }

    private void addReservationSummary(Reservation reservation) {
        JPanel item = new JPanel(new BorderLayout(8, 1));
        item.setOpaque(false);
        item.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_GLASS),
                        new EmptyBorder(7, 0, 7, 0)));
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

        JLabel customer = new JLabel(reservation.customerName());
        customer.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD));
        customer.setForeground(Theme.TEXT_PRIMARY);
        customer.setToolTipText(reservation.customerName());
        JLabel created = new JLabel(DisplayFormat.date(reservation.createdAt().toLocalDate()));
        created.setFont(Theme.FONT_SMALL);
        created.setForeground(Theme.TEXT_SECONDARY);
        created.setToolTipText("Dibuat " + reservation.createdAt());

        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.add(customer, BorderLayout.CENTER);
        heading.add(created, BorderLayout.EAST);

        JLabel detail =
                new JLabel(
                        reservation.fieldName()
                                + " — "
                                + statusLabel(reservation.displayStatus()));
        detail.setFont(Theme.FONT_SMALL);
        detail.setForeground(Theme.TEXT_SECONDARY);
        detail.setToolTipText(detail.getText());
        item.add(heading, BorderLayout.NORTH);
        item.add(detail, BorderLayout.CENTER);
        activityListPanel.add(item);
    }

    private static String shortId(String id) {
        return id.length() > 12 ? id.substring(0, 11) + "…" : id;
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

    private static JPanel emptyState(String message) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        JLabel label = new JLabel(message);
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_SECONDARY);
        panel.add(label);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(Theme.BG_WHITE);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD));
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBackground(new Color(246, 247, 246));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_GLASS));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer renderer =
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable target,
                            Object value,
                            boolean selected,
                            boolean focused,
                            int row,
                            int column) {
                        super.getTableCellRendererComponent(
                                target, value, selected, focused, row, column);
                        setBorder(new EmptyBorder(0, 8, 0, 8));
                        setToolTipText(value == null ? null : value.toString());
                        return this;
                    }
                };
        for (int column = 0; column < table.getColumnCount(); column++) {
            if (column != 4 && column != 5) {
                table.getColumnModel().getColumn(column).setCellRenderer(renderer);
            }
        }

        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(0).setPreferredWidth(95);
        columns.getColumn(1).setPreferredWidth(120);
        columns.getColumn(2).setPreferredWidth(140);
        columns.getColumn(3).setPreferredWidth(90);
        columns.getColumn(4).setPreferredWidth(145);
        columns.getColumn(5).setPreferredWidth(74);
    }

    private static class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            JLabel label =
                    (JLabel)
                            super.getTableCellRendererComponent(
                                    table, value, selected, focused, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD, 10.5f));
            label.setOpaque(true);
            label.setBorder(new EmptyBorder(0, 0, 0, 0));
            if (!selected) {
                String status = value == null ? "" : value.toString();
                if ("Dikonfirmasi".equals(status)) {
                    label.setForeground(new Color(21, 128, 61));
                    label.setBackground(new Color(220, 252, 231));
                } else if ("Menunggu Pembayaran".equals(status)) {
                    label.setForeground(new Color(161, 98, 7));
                    label.setBackground(new Color(254, 243, 199));
                } else if ("Selesai".equals(status)) {
                    label.setForeground(new Color(29, 78, 216));
                    label.setBackground(new Color(219, 234, 254));
                } else if ("Dibatalkan".equals(status)) {
                    label.setForeground(new Color(185, 28, 28));
                    label.setBackground(new Color(254, 226, 226));
                } else if ("Kedaluwarsa".equals(status)) {
                    label.setForeground(new Color(71, 85, 105));
                    label.setBackground(new Color(241, 245, 249));
                } else {
                    label.setForeground(Theme.TEXT_SECONDARY);
                    label.setBackground(Theme.BG_WHITE);
                }
            }
            return label;
        }
    }

    private static class ActionButtonRenderer extends JPanel implements TableCellRenderer {
        private final RoundedButton button = new RoundedButton("Detail", RoundedButton.Style.OUTLINE);

        ActionButtonRenderer() {
            setLayout(new GridBagLayout());
            setOpaque(true);
            button.setPreferredSize(new Dimension(60, 28));
            button.setFont(Theme.FONT_SMALL);
            add(button);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            setBackground(selected ? Theme.PRIMARY_LIGHT : Theme.BG_WHITE);
            return this;
        }
    }

    private class ActionButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private final RoundedButton button = new RoundedButton("Detail", RoundedButton.Style.OUTLINE);

        ActionButtonEditor() {
            panel.setOpaque(true);
            button.setPreferredSize(new Dimension(60, 28));
            button.setFont(Theme.FONT_SMALL);
            button.addActionListener(
                    event -> {
                        int viewRow = reservationTable.getEditingRow();
                        if (viewRow >= 0) {
                            int modelRow = reservationTable.convertRowIndexToModel(viewRow);
                            if (modelRow >= 0 && modelRow < recentData.size()) {
                                showReservationDetail(recentData.get(modelRow));
                            }
                        }
                        fireEditingStopped();
                    });
            panel.add(button);
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean selected, int row, int column) {
            panel.setBackground(Theme.PRIMARY_LIGHT);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }

    private void showReservationDetail(Reservation reservation) {
        String details =
                "ID Reservasi: "
                        + reservation.id()
                        + "\nPelanggan: "
                        + reservation.customerName()
                        + "\nLapangan: "
                        + reservation.fieldName()
                        + "\nTanggal bermain: "
                        + DisplayFormat.date(reservation.date())
                        + "\nJam: "
                        + reservation.start()
                        + " - "
                        + reservation.end()
                        + "\nTotal: Rp "
                        + DisplayFormat.money(reservation.total())
                        + "\nStatus: "
                        + statusLabel(reservation.displayStatus());
        JOptionPane.showMessageDialog(
                this, details, "Detail Reservasi", JOptionPane.INFORMATION_MESSAGE);
    }

    private static final class ReservationLineChart extends JComponent {
        private List<LocalDate> dates = List.of();
        private List<Integer> counts = List.of();
        private List<String> labels = List.of();

        ReservationLineChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(0, 160));
        }

        void setData(List<LocalDate> dates, List<Integer> counts) {
            List<String> defaultLabels =
                    dates.stream().map(date -> date.format(DAILY_DATE_FORMAT)).toList();
            setData(dates, counts, defaultLabels);
        }

        void setData(List<LocalDate> dates, List<Integer> counts, List<String> labels) {
            this.dates = List.copyOf(dates);
            this.counts = List.copyOf(counts);
            this.labels = List.copyOf(labels);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int left = 34;
            int right = 10;
            int top = 8;
            int bottom = 28;
            int plotWidth = Math.max(1, width - left - right);
            int plotHeight = Math.max(1, height - top - bottom);
            int maximum = counts.stream().mapToInt(Integer::intValue).max().orElse(0);
            int step = maximum <= 4 ? 1 : Math.max(1, (maximum + 3) / 4);
            int axisMaximum = maximum <= 4 ? Math.max(1, maximum) : step * 4;

            g.setFont(Theme.FONT_SMALL);
            FontMetrics metrics = g.getFontMetrics();
            for (int value = 0; value <= axisMaximum; value += step) {
                int y = top + plotHeight - (int) Math.round((double) value / axisMaximum * plotHeight);
                g.setColor(new Color(229, 231, 235));
                g.drawLine(left, y, left + plotWidth, y);
                String label = Integer.toString(value);
                g.setColor(Theme.TEXT_SECONDARY);
                g.drawString(label, left - metrics.stringWidth(label) - 7, y + metrics.getAscent() / 2 - 1);
            }

            if (dates.isEmpty()) {
                g.dispose();
                return;
            }

            Path2D line = new Path2D.Double();
            Path2D area = new Path2D.Double();
            int labelStride = Math.max(1, (dates.size() + 7) / 8);
            for (int index = 0; index < dates.size(); index++) {
                double x =
                        dates.size() == 1
                                ? left + plotWidth / 2.0
                                : left + (double) index * plotWidth / (dates.size() - 1);
                double y =
                        top
                                + plotHeight
                                - (double) counts.get(index) / axisMaximum * plotHeight;
                if (index == 0) {
                    line.moveTo(x, y);
                    area.moveTo(x, top + plotHeight);
                    area.lineTo(x, y);
                } else {
                    line.lineTo(x, y);
                    area.lineTo(x, y);
                }
            }
            double lastX = left + plotWidth;
            area.lineTo(lastX, top + plotHeight);
            area.closePath();

            g.setColor(new Color(22, 163, 74, 34));
            g.fill(area);
            g.setColor(Theme.SUCCESS);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(line);

            for (int index = 0; index < dates.size(); index++) {
                double x =
                        dates.size() == 1
                                ? left + plotWidth / 2.0
                                : left + (double) index * plotWidth / (dates.size() - 1);
                double y =
                        top
                                + plotHeight
                                - (double) counts.get(index) / axisMaximum * plotHeight;
                g.setColor(Theme.SUCCESS);
                g.fill(new Ellipse2D.Double(x - 4, y - 4, 8, 8));
                if (index % labelStride != 0 && index != dates.size() - 1) continue;
                String label = labels.get(index);
                int labelX = (int) Math.round(x - metrics.stringWidth(label) / 2.0);
                labelX = Math.max(left - 8, Math.min(labelX, width - right - metrics.stringWidth(label)));
                g.setColor(Theme.TEXT_SECONDARY);
                g.drawString(label, labelX, height - 5);
            }
            g.dispose();
        }
    }

    private static final class StatusDistributionPanel extends JPanel {
        private final DonutChart donut = new DonutChart();
        private final JPanel legend = new JPanel();
        private EnumMap<Reservation.Status, Integer> statusCounts = emptyCounts();
        private int total;

        StatusDistributionPanel() {
            setOpaque(false);
            setLayout(new BorderLayout(12, 0));
            donut.setPreferredSize(new Dimension(154, 160));
            add(donut, BorderLayout.WEST);

            legend.setOpaque(false);
            legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
            add(legend, BorderLayout.CENTER);
            setCounts(statusCounts);
        }

        void setCounts(EnumMap<Reservation.Status, Integer> counts) {
            statusCounts = new EnumMap<>(counts);
            total = statusCounts.values().stream().mapToInt(Integer::intValue).sum();
            donut.setCounts(statusCounts, total);
            legend.removeAll();
            for (Reservation.Status status : STATUS_ORDER) {
                int count = statusCounts.getOrDefault(status, 0);
                int percent = total == 0 ? 0 : (int) Math.round(count * 100.0 / total);
                legend.add(createLegendRow(statusLabel(status), count, percent, STATUS_COLORS.get(status)));
                if (status != STATUS_ORDER.get(STATUS_ORDER.size() - 1)) {
                    legend.add(Box.createVerticalStrut(7));
                }
            }
            revalidate();
            repaint();
        }

        private JPanel createLegendRow(String title, int count, int percent, Color color) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

            JPanel labelPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
            labelPanel.setOpaque(false);
            JLabel swatch = new JLabel();
            swatch.setOpaque(true);
            swatch.setBackground(color);
            swatch.setPreferredSize(new Dimension(10, 10));
            labelPanel.add(swatch);
            labelPanel.add(Box.createHorizontalStrut(7));
            JLabel label = new JLabel(title);
            label.setFont(Theme.FONT_SMALL);
            label.setForeground(Theme.TEXT_PRIMARY);
            label.setToolTipText(title);
            labelPanel.add(label);

            JLabel value = new JLabel(count + "  (" + percent + "%)");
            value.setFont(Theme.FONT_SMALL);
            value.setForeground(Theme.TEXT_SECONDARY);
            value.setHorizontalAlignment(SwingConstants.RIGHT);
            row.add(labelPanel, BorderLayout.CENTER);
            row.add(value, BorderLayout.EAST);
            return row;
        }

        private static EnumMap<Reservation.Status, Integer> emptyCounts() {
            EnumMap<Reservation.Status, Integer> counts = new EnumMap<>(Reservation.Status.class);
            for (Reservation.Status status : STATUS_ORDER) counts.put(status, 0);
            return counts;
        }
    }

    private static final class DonutChart extends JComponent {
        private EnumMap<Reservation.Status, Integer> counts =
                StatusDistributionPanel.emptyCounts();
        private int total;

        DonutChart() {
            setOpaque(false);
        }

        void setCounts(EnumMap<Reservation.Status, Integer> counts, int total) {
            this.counts = new EnumMap<>(counts);
            this.total = total;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double diameter = Math.max(20, Math.min(getWidth(), getHeight()) - 18);
            double x = (getWidth() - diameter) / 2;
            double y = (getHeight() - diameter) / 2;
            double angle = 90;
            if (total == 0) {
                g.setColor(new Color(229, 231, 235));
                g.fill(new Ellipse2D.Double(x, y, diameter, diameter));
            } else {
                for (Reservation.Status status : STATUS_ORDER) {
                    int count = counts.getOrDefault(status, 0);
                    if (count == 0) continue;
                    double extent = 360.0 * count / total;
                    g.setColor(STATUS_COLORS.get(status));
                    g.fill(
                            new Arc2D.Double(
                                    x, y, diameter, diameter, angle, -extent, Arc2D.PIE));
                    angle -= extent;
                }
            }

            double hole = diameter * 0.62;
            double holeX = x + (diameter - hole) / 2;
            double holeY = y + (diameter - hole) / 2;
            g.setColor(Theme.BG_WHITE);
            g.fill(new Ellipse2D.Double(holeX, holeY, hole, hole));

            FontMetrics metrics;
            if (total == 0) {
                g.setFont(Theme.FONT_SMALL);
                g.setColor(Theme.TEXT_SECONDARY);
                metrics = g.getFontMetrics();
                drawCentered(g, "Belum ada", metrics, getWidth() / 2, getHeight() / 2 - 2);
                drawCentered(g, "reservasi", metrics, getWidth() / 2, getHeight() / 2 + 13);
            } else {
                g.setFont(Theme.FONT_SMALL);
                g.setColor(Theme.TEXT_SECONDARY);
                metrics = g.getFontMetrics();
                drawCentered(g, "Total", metrics, getWidth() / 2, getHeight() / 2 - 20);
                g.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 23f));
                g.setColor(Theme.TEXT_PRIMARY);
                metrics = g.getFontMetrics();
                drawCentered(g, Integer.toString(total), metrics, getWidth() / 2, getHeight() / 2 + 5);
                g.setFont(Theme.FONT_SMALL);
                g.setColor(Theme.TEXT_SECONDARY);
                metrics = g.getFontMetrics();
                drawCentered(g, "Reservasi", metrics, getWidth() / 2, getHeight() / 2 + 24);
            }
            g.dispose();
        }

        private static void drawCentered(Graphics2D g, String text, FontMetrics metrics, int centerX, int y) {
            g.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
        }
    }

    private static final class ScrollableContent extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(32, visibleRect.height - 16);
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
