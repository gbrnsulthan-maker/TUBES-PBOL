package com.sportfield.ui.components;

import com.sportfield.ui.Theme;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Navigasi teks dengan kelompok akun sederhana. */
public class Sidebar extends JPanel {
    private final List<JButton> items = new ArrayList<>();

    public Sidebar() {
        super(new BorderLayout());
        setPreferredSize(new Dimension(Theme.SIDEBAR_WIDTH, 0));
        setBackground(Theme.BG_SIDEBAR);
    }

    public void build(String role, String userName,
            java.util.function.IntConsumer onNavigate, Runnable onLogout) {
        removeAll();
        items.clear();
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(28, 20, 24, 20));

        JLabel wordmark = new JLabel("SportField");
        wordmark.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        wordmark.setForeground(Theme.TEXT_PRIMARY);
        wordmark.setBorder(new EmptyBorder(0, 0, 32, 0));
        wordmark.setAlignmentX(LEFT_ALIGNMENT);
        top.add(wordmark);

        String[] labels = "ADMIN".equals(role)
                ? new String[]{"Dashboard", "Kelola Lapangan", "Kelola Jadwal", "Reservasi", "Laporan", "Administrasi"}
                : new String[]{"Dashboard", "Lapangan", "Cari Jadwal", "Riwayat", "Profil"};
        for (int i = 0; i < labels.length; i++) {
            JButton item = new JButton(labels[i]);
            item.setFont(Theme.FONT_SIDEBAR);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.setAlignmentX(LEFT_ALIGNMENT);
            item.setBorder(new EmptyBorder(10, 12, 10, 12));
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            int index = i;
            item.addActionListener(e -> {
                setSelected(index);
                onNavigate.accept(index);
            });
            items.add(item);
            top.add(item);
            top.add(Box.createVerticalStrut(6));
        }
        add(top, BorderLayout.NORTH);

        JPanel account = new JPanel();
        account.setLayout(new BoxLayout(account, BoxLayout.Y_AXIS));
        account.setOpaque(false);
        account.setBorder(new EmptyBorder(32, 20, 32, 20));
        JLabel name = new JLabel(userName);
        name.setFont(Theme.FONT_BODY);
        name.setForeground(Theme.TEXT_PRIMARY);
        name.setToolTipText(userName);
        name.setAlignmentX(LEFT_ALIGNMENT);
        name.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH - 40, 20));
        JLabel roleLabel = new JLabel("ADMIN".equals(role) ? "Administrator" : "Pelanggan");
        roleLabel.setFont(Theme.FONT_SMALL);
        roleLabel.setForeground(Theme.TEXT_SECONDARY);
        roleLabel.setAlignmentX(LEFT_ALIGNMENT);
        JButton logout = new JButton("Keluar");
        logout.setFont(Theme.FONT_BODY);
        logout.setForeground(Theme.PRIMARY);
        logout.setContentAreaFilled(false);
        logout.setBorder(new EmptyBorder(4, 0, 4, 0));
        logout.setAlignmentX(LEFT_ALIGNMENT);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.addActionListener(e -> { if (onLogout != null) onLogout.run(); });
        account.add(name);
        account.add(Box.createVerticalStrut(6));
        account.add(roleLabel);
        account.add(Box.createVerticalStrut(14));
        account.add(logout);
        add(account, BorderLayout.SOUTH);
        setSelected(0);
        revalidate();
        repaint();
    }

    public void setSelected(int index) {
        for (int i = 0; i < items.size(); i++) {
            JButton item = items.get(i);
            boolean active = i == index;
            Color background = active ? Theme.PRIMARY_LIGHT : Theme.BG_SIDEBAR;
            item.setBackground(background);
            item.setForeground(active ? Theme.PRIMARY : Theme.TEXT_SIDEBAR);
            item.putClientProperty("JComponent.arc", "16");
            item.putClientProperty("JComponent.background", active ? "#E7EBE6" : null);
            item.putClientProperty("JComponent.hoverBackground", "#E7EBE6");
            item.putClientProperty("JComponent.pressedBackground", "#DFE6DF");
        }
    }
}
