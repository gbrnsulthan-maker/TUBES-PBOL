package com.sportfield.ui.admin;

import com.sportfield.model.*;
import com.sportfield.ui.*;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

public class ReservationPanel extends JPanel {
    private List<Reservation> reservations = List.of();
    private Consumer<String> onConfirmCash;
    private Runnable onCreateReservation;
    private final DefaultTableModel model =
            new DefaultTableModel(
                    new String[] {
                        "ID", "Pelanggan", "Lapangan", "Tanggal", "Jam", "Status", "Pembayaran"
                    },
                    0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);
    private final RoundedButton confirm =
            new RoundedButton("Konfirmasi Tunai", RoundedButton.Style.PRIMARY);

    public ReservationPanel() {
        setLayout(new BorderLayout(0, Theme.PADDING_SM + 4));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(Theme.PADDING, Theme.PADDING_LG, Theme.PADDING, Theme.PADDING_LG));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("Daftar Reservasi");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Kelola seluruh reservasi pelanggan dan konfirmasi tunai");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);
        headerRow.add(titleBox, BorderLayout.WEST);

        RoundedButton createBtn =
                new RoundedButton("+ Buat Reservasi", RoundedButton.Style.PRIMARY);
        createBtn.setPreferredSize(new Dimension(170, 38));
        createBtn.addActionListener(e -> {
            if (onCreateReservation != null) onCreateReservation.run();
        });
        headerRow.add(createBtn, BorderLayout.EAST);
        add(headerRow, BorderLayout.NORTH);

        CardPanel tableCard = new CardPanel();
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(new EmptyBorder(12, 12, 12, 12));

        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(40);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Theme.BG_WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(Theme.BG_MAIN);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);

        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object v, boolean sel, boolean focus, int row, int col) {
                        Component c =
                                super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                        if (!sel)
                            c.setBackground(
                                    row % 2 == 0 ? Theme.BG_WHITE : new Color(248, 250, 252));
                        setBorder(new EmptyBorder(0, 10, 0, 10));
                        setForeground(Theme.TEXT_PRIMARY);
                        if (col == 5 && v != null) {
                            switch (v.toString()) {
                                case "DIKONFIRMASI" -> setForeground(Theme.SUCCESS);
                                case "MENUNGGU_PEMBAYARAN" -> setForeground(Theme.WARNING);
                                case "DIBATALKAN", "KEDALUWARSA" -> setForeground(Theme.DANGER);
                                case "SELESAI" -> setForeground(Theme.INFO);
                                default -> setForeground(Theme.TEXT_SECONDARY);
                            }
                        }
                        return c;
                    }
                });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BG_WHITE);
        tableCard.add(scroll, BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        RoundedButton detail = new RoundedButton("Lihat Detail", RoundedButton.Style.OUTLINE);
        detail.setPreferredSize(new Dimension(130, 38));
        detail.addActionListener(e -> {
            Reservation r = selected();
            if (r != null)
                JOptionPane.showMessageDialog(
                        this,
                        "Kode: "
                                + r.id()
                                + "\nPelanggan: "
                                + r.customerName()
                                + "\nLapangan: "
                                + r.fieldName()
                                + "\nJadwal: "
                                + DisplayFormat.date(r.date())
                                + " "
                                + r.start()
                                + " - "
                                + r.end()
                                + "\nTotal: Rp "
                                + DisplayFormat.money(r.total())
                                + "\n"
                                + r.payment().method().description(),
                        "Detail Reservasi",
                        JOptionPane.INFORMATION_MESSAGE);
        });

        confirm.setPreferredSize(new Dimension(165, 38));
        confirm.setEnabled(false);
        table.getSelectionModel()
                .addListSelectionListener(e -> {
                    if (e.getValueIsAdjusting()) return;
                    Reservation r = selected();
                    confirm.setEnabled(
                            r != null
                                    && r.payment().method() == PaymentMethod.TUNAI
                                    && r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN);
                });
        confirm.addActionListener(e -> {
            Reservation r = selected();
            if (r != null && onConfirmCash != null) onConfirmCash.accept(r.id());
        });

        actions.add(detail);
        actions.add(confirm);
        add(actions, BorderLayout.SOUTH);
    }

    private Reservation selected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= table.getRowCount()) return null;
        int modelRow = table.convertRowIndexToModel(row);
        return modelRow < 0 || modelRow >= reservations.size()
                ? null
                : reservations.get(modelRow);
    }

    public void setReservations(List<Reservation> rows) {
        ListSelectionModel sel = table.getSelectionModel();
        sel.clearSelection();
        sel.setAnchorSelectionIndex(-1);
        sel.setLeadSelectionIndex(-1);
        confirm.setEnabled(false);
        reservations = List.copyOf(rows);
        model.setRowCount(0);
        for (Reservation r : rows)
            model.addRow(
                    new Object[] {
                        r.id(),
                        r.customerName(),
                        r.fieldName(),
                        DisplayFormat.date(r.date()),
                        r.start() + " - " + r.end(),
                        r.displayStatus(),
                        r.payment().method() + " / " + r.payment().status()
                    });
    }

    public void setOnConfirmCash(Consumer<String> callback) {
        onConfirmCash = callback;
    }

    public void setOnCreateReservation(Runnable callback) {
        onCreateReservation = callback;
    }
}
