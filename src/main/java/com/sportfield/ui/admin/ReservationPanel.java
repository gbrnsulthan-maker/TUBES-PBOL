package com.sportfield.ui.admin;

import com.sportfield.ui.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ReservationPanel extends JPanel {
    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel countLabel = new JLabel("0 reservasi");
    private java.util.function.Consumer<String> onApproveCancellation;

    public ReservationPanel() {
        setLayout(new BorderLayout(0, 18));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(28, 30, 28, 30));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Manajemen Reservasi");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel sub = new JLabel("Pantau seluruh pemesanan yang dibuat pelanggan.");
        sub.setFont(Theme.FONT_BODY);
        sub.setForeground(Theme.TEXT_SECONDARY);
        heading.add(title); heading.add(Box.createVerticalStrut(5)); heading.add(sub);
        add(heading, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1),
            new EmptyBorder(20, 20, 20, 20)));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel label = new JLabel("Semua Reservasi");
        label.setFont(Theme.FONT_SUBTITLE);
        label.setForeground(Theme.TEXT_PRIMARY);
        countLabel.setFont(Theme.FONT_SMALL);
        countLabel.setForeground(Theme.TEXT_SECONDARY);
        top.add(label, BorderLayout.WEST); top.add(countLabel, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        String[] cols={"ID Reservasi","Pelanggan","Lapangan","Tanggal","Waktu","Durasi","Total","Status Reservasi","Pembayaran"};
        model=new DefaultTableModel(cols,0){ public boolean isCellEditable(int r,int c){return false;} };
        table=new JTable(model);
        table.setRowHeight(42); table.setFont(Theme.FONT_BODY);
        table.setShowGrid(false); table.setIntercellSpacing(new Dimension(0,1));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        table.getTableHeader().setBackground(new Color(246,248,251));
        table.getTableHeader().setForeground(Theme.TEXT_SECONDARY);
        table.getTableHeader().setPreferredSize(new Dimension(0,42));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        JScrollPane scroll=new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll,BorderLayout.CENTER);
        JButton approveCancellation = new JButton("Setujui Pembatalan");
        approveCancellation.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this,"Pilih reservasi terlebih dahulu.");
                return;
            }
            String code = String.valueOf(model.getValueAt(row,0));
            String status = String.valueOf(model.getValueAt(row,7));
            if (!"CANCELLATION_REQUESTED".equals(status)) {
                JOptionPane.showMessageDialog(this,"Reservasi ini tidak menunggu persetujuan pembatalan.");
                return;
            }
            int confirm=JOptionPane.showConfirmDialog(this,
                    "Setujui pembatalan "+code+"?",
                    "Konfirmasi",JOptionPane.YES_NO_OPTION);
            if(confirm==JOptionPane.YES_OPTION && onApproveCancellation!=null) {
                onApproveCancellation.accept(code);
            }
        });
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);actions.add(approveCancellation);
        card.add(actions,BorderLayout.SOUTH);
        add(card,BorderLayout.CENTER);
    }

    public void setReservations(String[][] rows) {
        model.setRowCount(0);
        if(rows!=null) for(String[] row:rows) model.addRow(row);
        countLabel.setText(model.getRowCount()+" reservasi");
    }

    public void setOnApproveCancellation(java.util.function.Consumer<String> callback) {
        onApproveCancellation=callback;
    }
}
