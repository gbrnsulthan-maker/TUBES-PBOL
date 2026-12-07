package com.sportfield.ui.customer;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;

/** Ringkasan akun dan rekomendasi dari data aktual. Aksi diteruskan ke MainFrame. */
public class CustomerDashboard extends JPanel {
    private final JLabel greetingLabel = label("", Theme.FONT_TITLE, Theme.TEXT_PRIMARY);
    private final JLabel lblAktif = new JLabel("0");
    private final JLabel lblTotal = new JLabel("0");
    private final JLabel lblBayar = new JLabel("0");
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JPanel recentContent = new JPanel(new BorderLayout());
    private final JPanel emptyState = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 16));
    private final JScrollPane tableScroll;
    private final RecommendationGrid recommendedGrid = new RecommendationGrid();
    private final JScrollPane mainScroll;
    private IntConsumer onAction;
    private Consumer<String> onBookField;

    public CustomerDashboard(String userName) {
        super(new BorderLayout());
        setBackground(Theme.BG_MAIN);
        JPanel content = new ScrollableColumn();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(32, 32, 32, 32));

        JPanel header = row();
        JPanel welcome = new JPanel();
        welcome.setLayout(new BoxLayout(welcome, BoxLayout.Y_AXIS));
        welcome.setOpaque(false);
        setUserName(userName);
        welcome.add(greetingLabel);
        welcome.add(Box.createVerticalStrut(6));
        welcome.add(label(LocalDate.now().format(DateTimeFormatter.ofPattern(
                "EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))), Theme.FONT_BODY, Theme.TEXT_SECONDARY));
        header.add(welcome, BorderLayout.CENTER);
        RoundedButton book = new RoundedButton("Pesan Lapangan");
        book.setPreferredSize(new Dimension(160, 40));
        book.addActionListener(e -> fireAction(2));
        JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        action.setOpaque(false);
        action.add(book);
        header.add(action, BorderLayout.EAST);
        addSection(content, header, 24);

        JPanel stats = new JPanel(new GridLayout(1, 3, 20, 0));
        stats.setOpaque(false);
        stats.add(stat("Reservasi aktif", lblAktif));
        stats.add(stat("Total reservasi", lblTotal));
        stats.add(stat("Menunggu pembayaran", lblBayar));
        addSection(content, stats, 32);
        addSection(content, sectionHeader("Rekomendasi lapangan", "Lihat semua", 0), 16);
        addSection(content, recommendedGrid, 32);
        addSection(content, sectionHeader("Reservasi terbaru", "Semua riwayat", 3), 12);

        tableModel = new DefaultTableModel(new String[]{"Kode", "Lapangan", "Tanggal", "Jam", "Total", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(tableModel);
        styleTable();
        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(null);
        tableScroll.setOpaque(false);
        tableScroll.getViewport().setBackground(Theme.BG_MAIN);
        tableScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);

        emptyState.setOpaque(false);
        emptyState.add(label("Belum ada reservasi", Theme.FONT_BODY, Theme.TEXT_SECONDARY));
        emptyState.add(Box.createHorizontalStrut(24));
        emptyState.add(textAction("Jelajahi lapangan", () -> fireAction(0)));
        recentContent.setOpaque(false);
        addSection(content, recentContent, 0);
        setRecentReservations(List.of());

        mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        mainScroll.getViewport().setBackground(Theme.BG_MAIN);
        mainScroll.getVerticalScrollBar().setUnitIncrement(24);
        add(mainScroll);
    }

    private static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    private static JPanel row() {
        JPanel panel = new JPanel(new BorderLayout(16, 0));
        panel.setOpaque(false);
        return panel;
    }

    private static JButton textAction(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(Theme.FONT_BODY);
        button.setForeground(Theme.PRIMARY);
        button.setContentAreaFilled(false);
        button.setBorder(new EmptyBorder(4, 0, 4, 0));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> action.run());
        return button;
    }

    private JPanel sectionHeader(String title, String link, int index) {
        JPanel panel = row();
        panel.add(label(title, Theme.FONT_SUBTITLE, Theme.TEXT_PRIMARY));
        panel.add(textAction(link, () -> fireAction(index)), BorderLayout.EAST);
        return panel;
    }

    private static void addSection(JPanel content, JPanel section, int gap) {
        section.setAlignmentX(LEFT_ALIGNMENT);
        if (!(section instanceof RecommendationGrid))
            section.setMaximumSize(new Dimension(Integer.MAX_VALUE, section.getPreferredSize().height));
        content.add(section);
        if (gap > 0) content.add(Box.createVerticalStrut(gap));
    }

    private static JPanel stat(String title, JLabel value) {
        CardPanel panel = new CardPanel(16, false, false);
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));
        panel.setLayout(new BorderLayout(0, 10));
        panel.add(label(title, Theme.FONT_SMALL, Theme.TEXT_SECONDARY), BorderLayout.NORTH);
        value.setFont(Theme.FONT_SUBTITLE);
        value.setForeground(Theme.TEXT_PRIMARY);
        panel.add(value);
        return panel;
    }

    public void setUserName(String name) {
        String clean = name == null || name.isBlank() ? "Pelanggan" : name.trim();
        greetingLabel.setText("Halo, " + clean);
        greetingLabel.setToolTipText(clean);
    }

    public void setStats(int aktif, int total, int menunggu) {
        lblAktif.setText(String.valueOf(aktif));
        lblTotal.setText(String.valueOf(total));
        lblBayar.setText(String.valueOf(menunggu));
    }

    public void setRecentReservations(List<Reservation> data) {
        tableModel.setRowCount(0);
        if (data != null) for (Reservation r : data.stream().limit(5).toList()) {
            tableModel.addRow(new Object[]{r.id(), r.fieldName(), DisplayFormat.date(r.date()),
                    r.start() + " - " + r.end(), "Rp " + DisplayFormat.money(r.total()), formatStatus(r.displayStatus())});
        }
        recentContent.removeAll();
        if (tableModel.getRowCount() == 0) recentContent.add(emptyState);
        else {
            int height = table.getRowCount() * table.getRowHeight() + table.getTableHeader().getPreferredSize().height;
            tableScroll.setPreferredSize(new Dimension(0, height + 16));
            recentContent.add(tableScroll);
        }
        recentContent.setMaximumSize(new Dimension(Integer.MAX_VALUE, recentContent.getPreferredSize().height));
        recentContent.revalidate();
        recentContent.repaint();
    }

    public void setRecommendedFields(List<SportField> fields) {
        recommendedGrid.removeAll();
        if (fields != null) fields.stream().limit(2).forEach(f -> recommendedGrid.add(createFieldCard(f)));
        if (recommendedGrid.getComponentCount() == 0)
            recommendedGrid.add(label("Belum ada lapangan tersedia", Theme.FONT_BODY, Theme.TEXT_SECONDARY));
        recommendedGrid.revalidate();
        recommendedGrid.repaint();
    }

    private JPanel createFieldCard(SportField field) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setOpaque(false);
        card.add(new FieldPhoto(field), BorderLayout.CENTER);
        
        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.setBorder(new EmptyBorder(0, 0, 0, 0));
        
        JLabel name = label(field.name(), Theme.FONT_HEADING.deriveFont(15f), Theme.TEXT_PRIMARY);
        name.setToolTipText(field.name());
        name.setAlignmentX(LEFT_ALIGNMENT);
        details.add(name);
        
        details.add(Box.createVerticalStrut(4));
        JLabel info = label(FieldVisuals.capitalize(field.type().name()) + "  ·  " + field.opening() + "–" + field.closing(),
                Theme.FONT_SMALL, Theme.TEXT_SECONDARY);
        info.setAlignmentX(LEFT_ALIGNMENT);
        details.add(info);
        
        details.add(Box.createVerticalStrut(8));
        JPanel priceRow = new JPanel(new BorderLayout(16, 0));
        priceRow.setOpaque(false);
        priceRow.setAlignmentX(LEFT_ALIGNMENT);
        JLabel price = label("Rp " + DisplayFormat.money(field.hourlyRate()) + " / jam", Theme.FONT_BODY, Theme.TEXT_PRIMARY);
        price.setAlignmentX(LEFT_ALIGNMENT);
        priceRow.add(price, BorderLayout.WEST);
        priceRow.add(textAction("Pesan", () -> {
            if (onBookField != null) onBookField.accept(field.id());
            else fireAction(2);
        }), BorderLayout.EAST);
        details.add(priceRow);
        
        card.add(details, BorderLayout.SOUTH);
        return card;
    }

    public void scrollToTop() { SwingUtilities.invokeLater(() -> mainScroll.getVerticalScrollBar().setValue(0)); }
    public void setOnAction(IntConsumer action) { onAction = action; }
    public void setOnBookField(Consumer<String> action) { onBookField = action; }
    private void fireAction(int index) { if (onAction != null) onAction.accept(index); }

    private static String formatStatus(Reservation.Status status) {
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> "Menunggu pembayaran";
            case DIKONFIRMASI -> "Dikonfirmasi";
            case SELESAI -> "Selesai";
            case DIBATALKAN -> "Dibatalkan";
            case KEDALUWARSA -> "Kedaluwarsa";
            case PENGAJUAN_PEMBATALAN -> "Pengajuan pembatalan";
        };
    }

    private void styleTable() {
        table.setFont(Theme.FONT_BODY);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Theme.BG_MAIN);
        table.setRowHeight(44);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
        DefaultTableCellRenderer headings = new DefaultTableCellRenderer();
        headings.setFont(Theme.FONT_SMALL);
        headings.setForeground(Theme.TEXT_SECONDARY);
        headings.setBackground(Theme.BG_MAIN);
        headings.setBorder(new EmptyBorder(0, 0, 8, 16));
        table.getTableHeader().setDefaultRenderer(headings);
        int[] widths = {140, 210, 135, 115, 130, 170};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean selected, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, selected, focus, row, col);
                setBorder(new EmptyBorder(0, 0, 0, 16));
                setBackground(selected ? Theme.PRIMARY_LIGHT : Theme.BG_MAIN);
                setForeground(col == 5 ? Theme.TEXT_SECONDARY : Theme.TEXT_PRIMARY);
                setToolTipText(v == null ? null : v.toString());
                return this;
            }
        });
    }

    /** Grid foto responsif: 3-4 kolom sesuai lebar; aspect ratio 16:10. */
    private static final class RecommendationGrid extends JPanel {
        RecommendationGrid() {
            super(new GridLayout(0, 3, 24, 24));
            setOpaque(false);
            addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) { revalidate(); }
            });
        }
        @Override public Dimension getPreferredSize() {
            int width = getParent() == null ? 1000 : getParent().getWidth() - 64;
            width = Math.max(1, width);
            int columns = width < 700 ? 1 : (width < 1000 ? 2 : 3);
            ((GridLayout) getLayout()).setColumns(columns);
            int rows = Math.max(1, (getComponentCount() + columns - 1) / columns);
            int cardWidth = (width - (columns - 1) * 24) / columns;
            int photoHeight = cardWidth * 10 / 16;
            int height = getComponentCount() == 1 && getComponent(0) instanceof JLabel ? 48
                    : rows * (photoHeight + 108) + (rows - 1) * 24;
            return new Dimension(width, height);
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override public Dimension getMinimumSize() { return new Dimension(0, getPreferredSize().height); }
    }

    /** Decode sekali; cache hanya crop ukuran terbaru, tanpa I/O saat repaint. */
    private static final class FieldPhoto extends JPanel {
        private final BufferedImage original;
        private BufferedImage crop;
        FieldPhoto(SportField field) {
            setOpaque(false);
            original = FieldVisuals.loadImageOrDefault(field.photoPath(), field.type().name());
            getAccessibleContext().setAccessibleName("Foto " + field.name());
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (original == null) {
                g.setColor(Theme.TEXT_SECONDARY);
                g.drawString("Foto tidak tersedia", 16, 32);
                return;
            }
            if (crop == null || crop.getWidth() != w || crop.getHeight() != h)
                crop = FieldVisuals.roundedCover(original, w, h, 16);
            g.drawImage(crop, 0, 0, null);
        }
    }

    private static final class ScrollableColumn extends JPanel implements Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(24, r.height - 32); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
