package com.sportfield.ui.admin;

import com.sportfield.model.Reservation;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedTextField;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.RowSorter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ChangeEvent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

public class ReservationPanel extends JPanel {
    private static final int PAGE_SIZE = 5;
    private static final List<Reservation.Status> STATUS_ORDER =
            List.of(
                    Reservation.Status.MENUNGGU_PEMBAYARAN,
                    Reservation.Status.DIKONFIRMASI,
                    Reservation.Status.SELESAI,
                    Reservation.Status.DIBATALKAN,
                    Reservation.Status.KEDALUWARSA);
    private static final Color ROW_ALT = new Color(250, 251, 250);
    private static final Color ROW_SEPARATOR = new Color(238, 240, 238);

    private enum DateFilter {
        ALL("Semua Tanggal"),
        TODAY("Hari Ini"),
        LAST_7_DAYS("7 Hari Terakhir"),
        LAST_30_DAYS("30 Hari Terakhir"),
        RANGE("Rentang Tanggal");

        private final String label;

        DateFilter(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record DateRange(LocalDate from, LocalDate to) {}

    private List<Reservation> reservations = List.of();
    private final List<Reservation> pageRows = new ArrayList<>();
    private Consumer<String> onConfirmPayment;
    private Runnable onCreateReservation;
    private Consumer<Reservation> onViewDetails;
    private Reservation.Status activeStatus;
    private DateFilter dateFilter = DateFilter.ALL;
    private DateRange customDateRange;
    private int currentPage = 1;
    private boolean changingDateFilter;

    private final EnumMap<Reservation.Status, StatusFilterButton> statusButtons =
            new EnumMap<>(Reservation.Status.class);
    private final StatusFilterButton allStatusButton = new StatusFilterButton("");
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[] {"Terbaru", "Terlama"});
    private final JComboBox<DateFilter> dateCombo = new JComboBox<>(DateFilter.values());
    private final RoundedTextField searchField =
            new RoundedTextField("Cari ID, nama pelanggan, atau nama lapangan...");
    private final DefaultTableModel tableModel =
            new DefaultTableModel(
                    new String[] {
                        "ID Reservasi",
                        "Pelanggan",
                        "Lapangan",
                        "Tanggal",
                        "Jam",
                        "Status",
                        "Pembayaran",
                        "Aksi"
                    },
                    0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return column == 7;
                }
            };
    private final JTable table = new ReservationTable(tableModel);
    private TableRowSorter<DefaultTableModel> rowSorter;
    private final CardPanel tableCard = new CardPanel();
    private final JPanel tableBody = new JPanel(new java.awt.CardLayout());
    private final JPanel paginationPages = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
    private final JLabel paginationLabel = new JLabel("Menampilkan 0 dari 0 reservasi");
    private final JLabel emptyTitle = new JLabel("Belum ada reservasi");
    private final JLabel emptyDescription =
            new JLabel("Reservasi pelanggan akan muncul di halaman ini.");
    private final JLabel noResults =
            new JLabel("Tidak ada reservasi yang sesuai.");
    private final JButton previousButton = new PageButton("‹ Sebelumnya");
    private final JButton nextButton = new PageButton("Selanjutnya ›");
    private final JButton detailButton =
            new RoundedButton("Lihat Detail", RoundedButton.Style.OUTLINE);
    private final RoundedButton confirmButton =
            new RoundedButton("Konfirmasi Pembayaran", RoundedButton.Style.PRIMARY);
    private final RoundedButton createButton =
            new RoundedButton("+ Buat Reservasi", RoundedButton.Style.PRIMARY);

    public ReservationPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, 24, 64, 24));

        add(buildTopContent(), BorderLayout.NORTH);
        add(buildTableArea(), BorderLayout.CENTER);
        add(buildActions(), BorderLayout.SOUTH);

        installListeners();
        updateStatusButtons();
        refreshView();
    }

    private JPanel buildTopContent() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("Daftar Reservasi");
        title.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 28f));
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle =
                new JLabel("Kelola seluruh reservasi pelanggan dan konfirmasi pembayaran.");
        subtitle.setFont(Theme.FONT_BODY.deriveFont(14f));
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(subtitle);
        header.add(titleBox, BorderLayout.WEST);

        createButton.setPreferredSize(new Dimension(174, 42));
        createButton.setEnabled(false);
        createButton.addActionListener(
                event -> {
                    if (onCreateReservation != null) onCreateReservation.run();
                });
        header.add(createButton, BorderLayout.EAST);
        header.setAlignmentX(LEFT_ALIGNMENT);
        content.add(header);
        content.add(Box.createVerticalStrut(20));
        content.add(buildStatusFilters());
        content.add(Box.createVerticalStrut(12));
        content.add(buildSearchAndSortRow());
        return content;
    }

    private JPanel buildStatusFilters() {
        JPanel filters = new JPanel(new GridLayout(1, 6, 10, 0));
        filters.setOpaque(false);
        filters.setAlignmentX(LEFT_ALIGNMENT);

        ButtonGroup group = new ButtonGroup();
        allStatusButton.setText("Semua (0)");
        allStatusButton.setSelected(true);
        group.add(allStatusButton);
        filters.add(allStatusButton);
        allStatusButton.addActionListener(
                event -> {
                    activeStatus = null;
                    applyFilters(true);
                });

        for (Reservation.Status status : STATUS_ORDER) {
            StatusFilterButton button = new StatusFilterButton("");
            statusButtons.put(status, button);
            group.add(button);
            filters.add(button);
            button.addActionListener(
                    event -> {
                        activeStatus = status;
                        applyFilters(true);
                    });
        }
        filters.setPreferredSize(new Dimension(0, 40));
        filters.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return filters;
    }

    private JPanel buildSearchAndSortRow() {
        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        controls.setAlignmentX(LEFT_ALIGNMENT);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 8);
        c.anchor = GridBagConstraints.CENTER;

        JLabel sortLabel = controlLabel("Urutkan:");
        c.gridx = 0;
        c.weightx = 0;
        controls.add(sortLabel, c);

        configureCombo(sortCombo, 132);
        c.gridx = 1;
        controls.add(sortCombo, c);

        JLabel dateLabel = controlLabel("Tanggal:");
        c.gridx = 2;
        c.insets = new Insets(0, 12, 0, 8);
        controls.add(dateLabel, c);

        configureCombo(dateCombo, 174);
        c.gridx = 3;
        c.insets = new Insets(0, 0, 0, 12);
        controls.add(dateCombo, c);

        searchField.setGlassStyle(false);
        searchField.setPreferredSize(new Dimension(360, 42));
        searchField.setMinimumSize(new Dimension(230, 42));
        c.gridx = 4;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, 0);
        controls.add(searchField, c);
        controls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        return controls;
    }

    private JLabel controlLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_SECONDARY);
        return label;
    }

    private void configureCombo(JComboBox<?> combo, int width) {
        combo.setFont(Theme.FONT_BODY);
        combo.setForeground(Theme.TEXT_PRIMARY);
        combo.setBackground(Theme.BG_WHITE);
        combo.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER),
                        new EmptyBorder(0, 8, 0, 6)));
        combo.setPreferredSize(new Dimension(width, 42));
        combo.setFocusable(false);
    }

    private JPanel buildTableArea() {
        JPanel area = new JPanel();
        area.setLayout(new BoxLayout(area, BoxLayout.Y_AXIS));
        area.setOpaque(false);
        area.setBorder(new EmptyBorder(12, 0, 0, 0));

        tableCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(buildTableBody(), BorderLayout.CENTER);
        content.add(buildPagination(), BorderLayout.SOUTH);
        tableCard.add(content, BorderLayout.CENTER);
        tableCard.setAlignmentX(LEFT_ALIGNMENT);
        area.add(tableCard);
        area.add(Box.createVerticalGlue());
        return area;
    }

    private JPanel buildTableBody() {
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(44);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Theme.BG_WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(false);
        rowSorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(rowSorter);
        table.setFillsViewportHeight(false);
        table.setRowMargin(0);

        JTableHeader header = table.getTableHeader();
        header.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 13f));
        header.setBackground(new Color(246, 247, 246));
        header.setForeground(Theme.TEXT_PRIMARY);
        header.setBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new TableHeaderRenderer());

        table.setDefaultRenderer(Object.class, new BodyCellRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusCellRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new DetailButtonRenderer());
        table.getColumnModel().getColumn(7).setCellEditor(new DetailButtonEditor());

        int[] widths = {110, 150, 145, 105, 110, 160, 155, 88};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(7).setMinWidth(80);
        table.getColumnModel().getColumn(7).setMaxWidth(100);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Theme.BG_WHITE);
        tableBody.setOpaque(false);
        tableBody.add(scroll, "TABLE");
        tableBody.add(buildEmptyState(), "EMPTY");
        return tableBody;
    }

    private JPanel buildEmptyState() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(Theme.BG_WHITE);
        empty.setOpaque(true);
        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        emptyTitle.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 16f));
        emptyTitle.setForeground(Theme.TEXT_PRIMARY);
        emptyTitle.setAlignmentX(CENTER_ALIGNMENT);
        emptyDescription.setFont(Theme.FONT_BODY);
        emptyDescription.setForeground(Theme.TEXT_SECONDARY);
        emptyDescription.setAlignmentX(CENTER_ALIGNMENT);
        noResults.setFont(Theme.FONT_BODY);
        noResults.setForeground(Theme.TEXT_SECONDARY);
        noResults.setAlignmentX(CENTER_ALIGNMENT);
        text.add(emptyTitle);
        text.add(Box.createVerticalStrut(5));
        text.add(emptyDescription);
        text.add(noResults);
        empty.add(text);
        return empty;
    }

    private JPanel buildPagination() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        paginationLabel.setFont(Theme.FONT_BODY);
        paginationLabel.setForeground(Theme.TEXT_SECONDARY);
        paginationLabel.setPreferredSize(new Dimension(270, 36));
        footer.add(paginationLabel, BorderLayout.WEST);

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        navigation.setOpaque(false);
        previousButton.setPreferredSize(new Dimension(106, 36));
        nextButton.setPreferredSize(new Dimension(106, 36));
        navigation.add(previousButton);
        paginationPages.setOpaque(false);
        navigation.add(paginationPages);
        navigation.add(nextButton);
        footer.add(navigation, BorderLayout.EAST);
        footer.setPreferredSize(new Dimension(0, 38));
        return footer;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(16, 0, 0, 0));

        detailButton.setPreferredSize(new Dimension(158, 42));
        detailButton.setEnabled(false);
        detailButton.addActionListener(event -> openDetails(selectedReservation()));

        confirmButton.setPreferredSize(new Dimension(212, 42));
        confirmButton.setEnabled(false);
        confirmButton.addActionListener(
                event -> {
                    Reservation selected = selectedReservation();
                    if (canConfirmPayment(selected) && onConfirmPayment != null) {
                        onConfirmPayment.accept(selected.id());
                    }
                });

        actions.add(detailButton);
        actions.add(confirmButton);
        return actions;
    }

    private void installListeners() {
        sortCombo.addActionListener(event -> applyFilters(true));
        dateCombo.addActionListener(
                event -> {
                    if (changingDateFilter) return;
                    DateFilter selected = (DateFilter) dateCombo.getSelectedItem();
                    if (selected == DateFilter.RANGE) {
                        DateRange range = chooseDateRange();
                        if (range == null) {
                            changingDateFilter = true;
                            dateCombo.setSelectedItem(dateFilter);
                            changingDateFilter = false;
                            return;
                        }
                        customDateRange = range;
                    }
                    dateFilter = selected;
                    applyFilters(true);
                });
        searchField
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            @Override
                            public void insertUpdate(DocumentEvent event) {
                                applyFilters(true);
                            }

                            @Override
                            public void removeUpdate(DocumentEvent event) {
                                applyFilters(true);
                            }

                            @Override
                            public void changedUpdate(DocumentEvent event) {
                                applyFilters(true);
                            }
                        });

        previousButton.addActionListener(
                event -> {
                    if (currentPage > 1) {
                        currentPage--;
                        refreshView();
                    }
                });
        nextButton.addActionListener(
                event -> {
                    int pageCount = pageCount(filteredReservations().size());
                    if (currentPage < pageCount) {
                        currentPage++;
                        refreshView();
                    }
                });
        table.getSelectionModel()
                .addListSelectionListener(
                        event -> {
                            if (!event.getValueIsAdjusting()) updateActionButtons();
                        });
    }

    private DateRange chooseDateRange() {
        JSpinner from = dateSpinner(customDateRange == null ? LocalDate.now() : customDateRange.from());
        JSpinner to = dateSpinner(customDateRange == null ? LocalDate.now() : customDateRange.to());
        JPanel panel = new JPanel(new GridLayout(2, 2, 8, 8));
        panel.add(new JLabel("Dari tanggal"));
        panel.add(from);
        panel.add(new JLabel("Sampai tanggal"));
        panel.add(to);
        int result =
                JOptionPane.showConfirmDialog(
                        this,
                        panel,
                        "Pilih Rentang Tanggal",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return null;

        LocalDate start = spinnerDate(from);
        LocalDate end = spinnerDate(to);
        if (start.isAfter(end)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Tanggal awal tidak boleh melewati tanggal akhir.",
                    "Rentang Tanggal Tidak Valid",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return new DateRange(start, end);
    }

    private JSpinner dateSpinner(LocalDate date) {
        JSpinner spinner =
                new JSpinner(
                        new SpinnerDateModel(
                                java.util.Date.from(
                                        date.atStartOfDay(ZoneId.systemDefault()).toInstant()),
                                null,
                                null,
                                java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "dd MMM yyyy"));
        return spinner;
    }

    private LocalDate spinnerDate(JSpinner spinner) {
        return ((java.util.Date) spinner.getValue())
                .toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    public void setReservations(List<Reservation> rows) {
        reservations = List.copyOf(rows);
        updateStatusButtons();
        applyFilters(true);
    }

    public void setOnConfirmPayment(Consumer<String> callback) {
        onConfirmPayment = callback;
        updateActionButtons();
    }

    public void setOnConfirmCash(Consumer<String> callback) {
        setOnConfirmPayment(callback);
    }

    public void setOnCreateReservation(Runnable callback) {
        onCreateReservation = callback;
        createButton.setEnabled(callback != null);
    }

    public void setOnViewDetails(Consumer<Reservation> callback) {
        onViewDetails = callback;
    }

    private void updateStatusButtons() {
        allStatusButton.setText("Semua (" + reservations.size() + ")");
        for (Map.Entry<Reservation.Status, StatusFilterButton> entry : statusButtons.entrySet()) {
            long count =
                    reservations.stream()
                            .filter(row -> row.displayStatus() == entry.getKey())
                            .count();
            entry.getValue()
                    .setText(
                            DisplayFormat.reservationStatus(entry.getKey())
                                    + " ("
                                    + count
                                    + ")");
        }
        allStatusButton.setSelected(activeStatus == null);
        statusButtons.forEach(
                (status, button) -> button.setSelected(status == activeStatus));
    }

    private void applyFilters(boolean resetPage) {
        if (resetPage) currentPage = 1;
        refreshView();
    }

    private List<Reservation> filteredReservations() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        LocalDate today = LocalDate.now();
        LocalDate from =
                switch (dateFilter) {
                    case ALL -> null;
                    case TODAY -> today;
                    case LAST_7_DAYS -> today.minusDays(6);
                    case LAST_30_DAYS -> today.minusDays(29);
                    case RANGE -> customDateRange == null ? today : customDateRange.from();
                };
        LocalDate to =
                switch (dateFilter) {
                    case ALL -> null;
                    case TODAY -> today;
                    case LAST_7_DAYS, LAST_30_DAYS -> today;
                    case RANGE -> customDateRange == null ? today : customDateRange.to();
                };

        Comparator<Reservation> order =
                Comparator.comparing(Reservation::createdAt)
                        .thenComparing(Reservation::id);
        if (sortCombo.getSelectedIndex() == 0) order = order.reversed();

        return reservations.stream()
                .filter(row -> activeStatus == null || row.displayStatus() == activeStatus)
                .filter(row -> from == null || (!row.date().isBefore(from) && !row.date().isAfter(to)))
                .filter(
                        row ->
                                query.isEmpty()
                                        || row.id().toLowerCase(Locale.ROOT).contains(query)
                                        || row.customerName().toLowerCase(Locale.ROOT).contains(query)
                                        || row.fieldName().toLowerCase(Locale.ROOT).contains(query))
                .sorted(order)
                .toList();
    }

    private void refreshView() {
        List<Reservation> filtered = filteredReservations();
        int pages = pageCount(filtered.size());
        currentPage = Math.max(1, Math.min(currentPage, pages));
        int start = filtered.isEmpty() ? 0 : (currentPage - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());

        pageRows.clear();
        if (start < end) pageRows.addAll(filtered.subList(start, end));
        table.clearSelection();
        List<? extends RowSorter.SortKey> sortKeys = rowSorter.getSortKeys();
        table.setRowSorter(null);
        tableModel.setRowCount(0);
        for (Reservation row : pageRows) {
            tableModel.addRow(
                    new Object[] {
                        DisplayFormat.reservationId(row.id()),
                        row.customerName(),
                        row.fieldName(),
                        DisplayFormat.date(row.date()),
                        row.start() + " – " + row.end(),
                        DisplayFormat.reservationStatus(row.displayStatus()),
                        DisplayFormat.payment(row.payment()),
                        "Detail"
                    });
        }
        rowSorter = new TableRowSorter<>(tableModel);
        rowSorter.setSortKeys(sortKeys);
        table.setRowSorter(rowSorter);

        boolean hasRows = !filtered.isEmpty();
        ((java.awt.CardLayout) tableBody.getLayout()).show(tableBody, hasRows ? "TABLE" : "EMPTY");
        boolean noReservations = reservations.isEmpty();
        emptyTitle.setVisible(noReservations);
        emptyDescription.setVisible(noReservations);
        noResults.setVisible(!noReservations);
        paginationLabel.setText(
                hasRows
                        ? "Menampilkan "
                                + (start + 1)
                                + "–"
                                + end
                                + " dari "
                                + filtered.size()
                                + " reservasi"
                        : "Menampilkan 0 dari 0 reservasi");
        updatePagination(pages);
        updateActionButtons();
        updateTableCardSize(hasRows);
    }

    private void updatePagination(int pages) {
        previousButton.setEnabled(!pageRows.isEmpty() && currentPage > 1);
        nextButton.setEnabled(!pageRows.isEmpty() && currentPage < pages);
        paginationPages.removeAll();
        if (pages <= 5) {
            for (int page = 1; page <= pages; page++) addPageButton(page);
        } else {
            int first = Math.max(1, Math.min(currentPage - 2, pages - 4));
            for (int page = first; page < first + 5; page++) addPageButton(page);
        }
        paginationPages.revalidate();
        paginationPages.repaint();
    }

    private void addPageButton(int page) {
        PageButton button = new PageButton(Integer.toString(page));
        button.setCurrent(page == currentPage);
        button.setPreferredSize(new Dimension(38, 36));
        button.addActionListener(
                event -> {
                    if (currentPage != page) {
                        currentPage = page;
                        refreshView();
                    }
                });
        paginationPages.add(button);
    }

    private void updateTableCardSize(boolean hasRows) {
        int height = hasRows ? 166 + PAGE_SIZE * table.getRowHeight() : 218;
        Dimension size = new Dimension(0, height);
        tableCard.setPreferredSize(size);
        tableCard.setMinimumSize(size);
        tableCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        tableCard.revalidate();
        revalidate();
        repaint();
    }

    private int pageCount(int rows) {
        return Math.max(1, (rows + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private Reservation selectedReservation() {
        int viewRow = table.getSelectedRow();
        int modelRow = modelRowForView(viewRow);
        return modelRow >= 0 && modelRow < pageRows.size() ? pageRows.get(modelRow) : null;
    }

    private int modelRowForView(int viewRow) {
        if (viewRow < 0 || viewRow >= table.getRowCount()) return -1;
        if (table.getRowSorter() == null) return viewRow;
        if (viewRow >= table.getRowSorter().getViewRowCount()) return -1;
        return table.convertRowIndexToModel(viewRow);
    }

    private boolean canConfirmPayment(Reservation row) {
        return row != null
                && onConfirmPayment != null
                && row.payment().status()
                        == com.sportfield.model.Payment.Status.BELUM_DIBAYAR
                && row.status() == Reservation.Status.MENUNGGU_PEMBAYARAN
                && !row.isPaymentExpired()
                && row.displayStatus() == Reservation.Status.MENUNGGU_PEMBAYARAN;
    }

    private void updateActionButtons() {
        Reservation selected = selectedReservation();
        detailButton.setEnabled(selected != null);
        confirmButton.setEnabled(canConfirmPayment(selected));
    }

    private void openDetails(Reservation row) {
        if (row == null) return;
        if (onViewDetails != null) {
            onViewDetails.accept(row);
            return;
        }
        String message =
                "ID Reservasi: "
                        + row.id()
                        + "\nPelanggan: "
                        + row.customerName()
                        + "\nLapangan: "
                        + row.fieldName()
                        + "\nTanggal: "
                        + DisplayFormat.date(row.date())
                        + "\nJam: "
                        + row.start()
                        + " – "
                        + row.end()
                        + "\nStatus: "
                        + DisplayFormat.reservationStatus(row.displayStatus())
                        + "\nPembayaran: "
                        + DisplayFormat.payment(row.payment())
                        + "\nTotal: Rp "
                        + DisplayFormat.money(row.total());
        JOptionPane.showMessageDialog(
                this, message, "Detail Reservasi", JOptionPane.INFORMATION_MESSAGE);
    }

    private final class ReservationTable extends JTable {
        private ReservationTable(DefaultTableModel model) {
            super(model);
        }

        @Override
        public void editingStopped(ChangeEvent event) {
            // This action cell must not commit its "Detail" label into the reservation model.
            removeEditor();
        }

        @Override
        public String getToolTipText(MouseEvent event) {
            int viewRow = rowAtPoint(event.getPoint());
            int viewColumn = columnAtPoint(event.getPoint());
            if (viewColumn < 0) return null;
            int modelRow = modelRowForView(viewRow);
            if (modelRow < 0 || modelRow >= pageRows.size()) return null;
            Reservation row = pageRows.get(modelRow);
            return switch (convertColumnIndexToModel(viewColumn)) {
                case 0 -> row.id();
                case 1 -> row.customerName();
                case 2 -> row.fieldName();
                default -> null;
            };
        }
    }

    private final class BodyCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            setBorder(new MatteBorder(0, 0, 1, 0, ROW_SEPARATOR));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBackground(
                    selected
                            ? Theme.PRIMARY_LIGHT
                            : (row % 2 == 0 ? Theme.BG_WHITE : ROW_ALT));
            setForeground(Theme.TEXT_PRIMARY);
            setToolTipText(null);
            return this;
        }
    }

    private static final class TableHeaderRenderer extends DefaultTableCellRenderer {
        private TableHeaderRenderer() {
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(
                    BorderFactory.createCompoundBorder(
                            new MatteBorder(0, 0, 1, 0, Theme.BORDER),
                            new EmptyBorder(0, 10, 0, 10)));
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            setBackground(new Color(246, 247, 246));
            setForeground(Theme.TEXT_PRIMARY);
            setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 13f));
            return this;
        }
    }

    private static final class StatusCellRenderer extends JLabel implements TableCellRenderer {
        private Color pillColor = Theme.PRIMARY_LIGHT;
        private Color pillText = Theme.PRIMARY;
        private Color rowColor = Theme.BG_WHITE;

        private StatusCellRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 12f));
            setOpaque(false);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            String label = value == null ? "" : value.toString();
            setText(label);
            rowColor = selected ? Theme.PRIMARY_LIGHT : (row % 2 == 0 ? Theme.BG_WHITE : ROW_ALT);
            switch (label) {
                case "Dikonfirmasi", "Selesai" -> {
                    pillColor = new Color(230, 245, 234);
                    pillText = new Color(21, 112, 62);
                }
                case "Menunggu Pembayaran" -> {
                    pillColor = new Color(255, 242, 222);
                    pillText = new Color(160, 83, 4);
                }
                case "Dibatalkan" -> {
                    pillColor = new Color(254, 235, 233);
                    pillText = new Color(185, 35, 28);
                }
                default -> {
                    pillColor = new Color(239, 241, 240);
                    pillText = new Color(99, 106, 101);
                }
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(rowColor);
            g.fillRect(0, 0, getWidth(), getHeight());
            int width = Math.min(getWidth() - 12, getFontMetrics(getFont()).stringWidth(getText()) + 20);
            int x = (getWidth() - width) / 2;
            int height = 26;
            int y = (getHeight() - height) / 2;
            g.setColor(pillColor);
            g.fillRoundRect(x, y, width, height, 18, 18);
            g.dispose();
            setForeground(pillText);
            super.paintComponent(graphics);
        }
    }

    private final class DetailButtonRenderer extends JPanel implements TableCellRenderer {
        private final RoundedButton button =
                new RoundedButton("Detail", RoundedButton.Style.OUTLINE);

        private DetailButtonRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, 0, 5));
            setOpaque(false);
            button.setPreferredSize(new Dimension(72, 32));
            button.setFont(Theme.FONT_BODY);
            add(button);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            setBackground(
                    selected ? Theme.PRIMARY_LIGHT : (row % 2 == 0 ? Theme.BG_WHITE : ROW_ALT));
            return this;
        }
    }

    private final class DetailButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private final RoundedButton button =
                new RoundedButton("Detail", RoundedButton.Style.OUTLINE);
        private final JPanel editorPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
        private Reservation editingReservation;

        private DetailButtonEditor() {
            button.setPreferredSize(new Dimension(72, 32));
            button.setFont(Theme.FONT_BODY);
            editorPanel.setOpaque(true);
            editorPanel.add(button);
            button.addActionListener(
                    event -> {
                        Reservation selected = editingReservation;
                        fireEditingStopped();
                        openDetails(selected);
                    });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable source, Object value, boolean selected, int row, int column) {
            int modelRow = modelRowForView(row);
            editingReservation =
                    modelRow >= 0 && modelRow < pageRows.size() ? pageRows.get(modelRow) : null;
            editorPanel.setBackground(
                    selected ? Theme.PRIMARY_LIGHT : (row % 2 == 0 ? Theme.BG_WHITE : ROW_ALT));
            return editorPanel;
        }

        @Override
        public Object getCellEditorValue() {
            return "Detail";
        }
    }

    private static final class StatusFilterButton extends javax.swing.JToggleButton {
        private StatusFilterButton(String text) {
            super(text);
            setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 12f));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(0, 40));
            setMinimumSize(new Dimension(0, 40));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g.setColor(Theme.PRIMARY);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                setForeground(Color.WHITE);
            } else {
                g.setColor(Theme.BG_WHITE);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g.setColor(Theme.BORDER);
                g.setStroke(new BasicStroke(1f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
                setForeground(Theme.TEXT_PRIMARY);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class PageButton extends JButton {
        private boolean selected;

        private PageButton(String text) {
            super(text);
            setFont(Theme.FONT_BODY);
            setForeground(Theme.TEXT_PRIMARY);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setOpaque(false);
        }

        private void setCurrent(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g.setColor(Theme.PRIMARY);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                setForeground(Color.WHITE);
            } else {
                g.setColor(Theme.BG_WHITE);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g.setColor(Theme.BORDER);
                g.setStroke(new BasicStroke(1f));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                setForeground(isEnabled() ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
