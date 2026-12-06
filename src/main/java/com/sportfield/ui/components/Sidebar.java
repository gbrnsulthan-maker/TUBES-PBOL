package com.sportfield.ui.components;

import com.sportfield.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class Sidebar extends JPanel {

    private final List<NavItem> items = new ArrayList<>();
    private int selectedIndex = 0;

    public Sidebar() {
        Dimension sidebarSize = new Dimension(Theme.SIDEBAR_WIDTH, 0);
        setPreferredSize(sidebarSize);
        setMinimumSize(sidebarSize);
        setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, Integer.MAX_VALUE));
        setBackground(Theme.BG_SIDEBAR);
        setLayout(new BorderLayout());
        setOpaque(false);
    }

    public void build(String role, String userName, java.util.function.IntConsumer onNavigate, Runnable onLogout) {
        removeAll();

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setOpaque(false);
        topPanel.setBorder(new EmptyBorder(22, 0, 0, 0));

        JPanel logoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        logoPanel.setOpaque(false);
        logoPanel.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, 62));

        JLabel logoIcon = IconManager.label(IconManager.Name.BALL, Theme.PRIMARY, 27);

        JLabel logoText = new JLabel("SportField");
        logoText.setFont(new Font("Segoe UI", Font.BOLD, 23));
        logoText.setForeground(Theme.PRIMARY);

        logoPanel.add(logoIcon);
        logoPanel.add(logoText);
        topPanel.add(logoPanel);
        topPanel.add(Box.createVerticalStrut(12));

        JLabel menuLabel = new JLabel("   MENU UTAMA");
        menuLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        menuLabel.setForeground(Theme.TEXT_SECONDARY);
        menuLabel.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, 20));
        topPanel.add(menuLabel);
        topPanel.add(Box.createVerticalStrut(8));

        items.clear();
        String[] menuLabels;
        IconManager.Name[] menuIcons;
        if (role.equals("ADMIN")) {
            menuLabels = new String[] {
                "Dashboard", "Kelola Lapangan", "Kategori Olahraga", "Kelola Jadwal",
                "Reservasi", "Verifikasi Pembayaran", "Kelola Pengguna", "Laporan"
            };
            menuIcons = new IconManager.Name[] {
                IconManager.Name.DASHBOARD, IconManager.Name.FIELD, IconManager.Name.TAG,
                IconManager.Name.CALENDAR, IconManager.Name.BOOKING, IconManager.Name.PAYMENT,
                IconManager.Name.USERS, IconManager.Name.CHART
            };
        } else {
            menuLabels = new String[] {"Home", "Pilih Lapangan", "My Booking"};
            menuIcons = new IconManager.Name[] {
                IconManager.Name.HOME, IconManager.Name.FIELD, IconManager.Name.BOOKING
            };
        }

        for (int i = 0; i < menuLabels.length; i++) {
            NavItem item = new NavItem(menuIcons[i], menuLabels[i]);
            final int idx = i;
            item.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setSelected(idx);
                    onNavigate.accept(idx);
                }
            });
            items.add(item);
            topPanel.add(item);
        }

        add(topPanel, BorderLayout.NORTH);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(0, 0, 12, 0));

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.BORDER_GLASS);
        sep.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, 1));
        bottomPanel.add(sep);
        bottomPanel.add(Box.createVerticalStrut(12));

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 4));
        userPanel.setOpaque(false);
        userPanel.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, 52));

        JLabel avatar = createAvatarLabel(userName);
        userPanel.add(avatar);

        JPanel userInfo = new JPanel();
        userInfo.setLayout(new BoxLayout(userInfo, BoxLayout.Y_AXIS));
        userInfo.setOpaque(false);

        JLabel nameLabel = new JLabel(userName);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nameLabel.setForeground(Theme.TEXT_PRIMARY);

        JLabel roleLabel = new JLabel(role.equals("ADMIN") ? "Administrator" : "Pelanggan");
        roleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        roleLabel.setForeground(Theme.TEXT_SECONDARY);

        userInfo.add(nameLabel);
        userInfo.add(roleLabel);
        userPanel.add(userInfo);
        bottomPanel.add(userPanel);
        bottomPanel.add(Box.createVerticalStrut(8));

        JPanel logoutPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 8));
        logoutPanel.setOpaque(false);
        logoutPanel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutPanel.setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, 40));

        JLabel logoutIcon = IconManager.label(IconManager.Name.LOGOUT, Theme.DANGER, 17);
        JLabel logoutLabel = new JLabel("Keluar");
        logoutLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        logoutLabel.setForeground(Theme.DANGER);

        logoutPanel.add(logoutIcon);
        logoutPanel.add(logoutLabel);

        logoutPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onLogout != null) onLogout.run();
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                logoutPanel.setOpaque(true);
                logoutPanel.setBackground(new Color(254, 226, 226));
                logoutPanel.repaint();
            }
            @Override
            public void mouseExited(MouseEvent e) {
                logoutPanel.setOpaque(false);
                logoutPanel.repaint();
            }
        });

        bottomPanel.add(logoutPanel);
        add(bottomPanel, BorderLayout.SOUTH);

        setSelected(0);
        revalidate();
        repaint();
    }

    private JLabel createAvatarLabel(String name) {
        String initial = name.isEmpty() ? "U" : name.substring(0, 1).toUpperCase();
        JLabel avatar = new JLabel(initial, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.PRIMARY_LIGHT);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        avatar.setForeground(Theme.PRIMARY);
        avatar.setPreferredSize(new Dimension(36, 36));
        return avatar;
    }

    public void setSelected(int index) {
        this.selectedIndex = index;
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setActive(i == index);
        }
    }

    // ── Inner class: NavItem ──
    private static class NavItem extends JPanel {
        private final JLabel textLabel;
        private final JLabel iconLabel;
        private final IconManager.Name iconName;
        private boolean active = false;

        NavItem(IconManager.Name iconName, String text) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Theme.SIDEBAR_WIDTH, 48));
            setBorder(new EmptyBorder(2, 12, 2, 12));
            this.iconName = iconName;

            JPanel inner = new JPanel(new FlowLayout(FlowLayout.LEFT, 13, 10));
            inner.setOpaque(false);

            iconLabel = IconManager.label(iconName, Theme.TEXT_SECONDARY, 18);

            textLabel = new JLabel(text);
            textLabel.setFont(Theme.FONT_SIDEBAR);
            textLabel.setForeground(Theme.TEXT_SECONDARY);

            inner.add(iconLabel);
            inner.add(textLabel);
            add(inner, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (!active) {
                        inner.setOpaque(true);
                        inner.setBackground(Theme.BG_MAIN);
                        inner.repaint();
                    }
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    if (!active) {
                        inner.setOpaque(false);
                        inner.repaint();
                    }
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            JPanel inner = (JPanel) getComponent(0);
            if (active) {
                inner.setOpaque(true);
                inner.setBackground(Theme.PRIMARY_LIGHT);
                textLabel.setForeground(Theme.PRIMARY);
                iconLabel.setIcon(IconManager.get(iconName, Theme.PRIMARY, 18));
                textLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            } else {
                inner.setOpaque(false);
                textLabel.setForeground(Theme.TEXT_SECONDARY);
                iconLabel.setIcon(IconManager.get(iconName, Theme.TEXT_SECONDARY, 18));
                textLabel.setFont(Theme.FONT_SIDEBAR);
            }
            repaint();
        }
    }
}
