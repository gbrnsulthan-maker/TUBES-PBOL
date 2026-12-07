package com.sportfield.ui.customer;

import com.sportfield.model.User;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedPasswordField;
import com.sportfield.ui.components.RoundedTextField;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.Locale;
import java.util.function.BiConsumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Panel profil dan pengaturan keamanan akun pengguna. */
public class ProfilePanel extends JPanel {
    @FunctionalInterface
    public interface PasswordHandler {
        void change(String oldPassword, String newPassword, String confirmPassword);
    }

    private static final int CARDS_HEIGHT = 568;
    private static final Color INFO_BACKGROUND = new Color(245, 247, 245);

    private final RoundedTextField nameField = new RoundedTextField("Masukkan nama lengkap");
    private final RoundedTextField phoneField = new RoundedTextField("Contoh: 081234567890");
    private final JLabel emailValue = new JLabel("-");
    private final JLabel roleValue = new JLabel("-");
    private final JLabel nameValue = new JLabel("Nama Pengguna");
    private final JLabel headerRoleValue = new JLabel("Pelanggan");
    private final InitialsAvatar avatar = new InitialsAvatar();

    private final RoundedPasswordField oldPasswordField =
            new RoundedPasswordField("Masukkan password lama");
    private final RoundedPasswordField newPasswordField =
            new RoundedPasswordField("Minimal 6 karakter");
    private final RoundedPasswordField confirmPasswordField =
            new RoundedPasswordField("Ulangi password baru");

    private BiConsumer<String, String> onSaveProfile;
    private PasswordHandler onChangePassword;

    public ProfilePanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(24, 24, 24, 24));

        ScrollableColumn content = new ScrollableColumn();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JPanel pageHeader = new JPanel();
        pageHeader.setLayout(new BoxLayout(pageHeader, BoxLayout.Y_AXIS));
        pageHeader.setOpaque(false);
        pageHeader.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Profil & Pengaturan Akun");
        title.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 28f));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea subtitle = DisplayFormat.text(
                "Kelola informasi akun dan keamanan untuk pengalaman reservasi yang lebih aman.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setRows(2);
        subtitle.setColumns(80);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        subtitle.setBorder(new EmptyBorder(3, 0, 0, 12));
        subtitle.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, subtitle.getPreferredSize().height));

        pageHeader.add(title);
        pageHeader.add(subtitle);
        pageHeader.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, pageHeader.getPreferredSize().height));
        content.add(pageHeader);
        content.add(Box.createVerticalStrut(18));

        JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        columns.setAlignmentX(LEFT_ALIGNMENT);
        columns.setPreferredSize(new Dimension(0, CARDS_HEIGHT));
        columns.setMaximumSize(new Dimension(Integer.MAX_VALUE, CARDS_HEIGHT));

        CardPanel profileCard = buildProfileCard();
        JPanel rightColumn = buildRightColumn();
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 1;
        left.weighty = 1;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 0, 12);
        columns.add(profileCard, left);

        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 1;
        right.gridy = 0;
        right.weightx = 1;
        right.weighty = 1;
        right.fill = GridBagConstraints.BOTH;
        right.insets = new Insets(0, 12, 0, 0);
        columns.add(rightColumn, right);
        content.add(columns);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getViewport().setBackground(Theme.BG_MAIN);
        scroll.setBackground(Theme.BG_MAIN);
        add(scroll, BorderLayout.CENTER);

        oldPasswordField.setToolTipText("Klik ikon di kanan untuk menampilkan atau menyembunyikan password.");
        newPasswordField.setToolTipText("Klik ikon di kanan untuk menampilkan atau menyembunyikan password.");
        confirmPasswordField.setToolTipText(
                "Klik ikon di kanan untuk menampilkan atau menyembunyikan password.");
    }

    private CardPanel buildProfileCard() {
        CardPanel card = new CardPanel(18, false, true);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(0, 0, 0, 0));
        card.setPreferredSize(new Dimension(0, CARDS_HEIGHT));
        card.setMinimumSize(new Dimension(0, 520));

        ProfileHero hero = new ProfileHero();
        hero.setLayout(new GridBagLayout());
        hero.setBorder(new EmptyBorder(20, 28, 28, 28));

        avatar.setPreferredSize(new Dimension(104, 104));
        GridBagConstraints avatarConstraints = new GridBagConstraints();
        avatarConstraints.gridx = 0;
        avatarConstraints.gridy = 0;
        avatarConstraints.insets = new Insets(0, 0, 0, 20);
        avatarConstraints.anchor = GridBagConstraints.WEST;
        hero.add(avatar, avatarConstraints);

        JPanel accountText = new JPanel();
        accountText.setLayout(new BoxLayout(accountText, BoxLayout.Y_AXIS));
        accountText.setOpaque(false);
        accountText.setAlignmentX(LEFT_ALIGNMENT);

        nameValue.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 23f));
        nameValue.setForeground(Theme.TEXT_PRIMARY);
        nameValue.setAlignmentX(LEFT_ALIGNMENT);
        headerRoleValue.setFont(Theme.FONT_SUBTITLE.deriveFont(16f));
        headerRoleValue.setForeground(Theme.TEXT_SECONDARY);
        headerRoleValue.setAlignmentX(LEFT_ALIGNMENT);
        accountText.add(nameValue);
        accountText.add(Box.createVerticalStrut(5));
        accountText.add(headerRoleValue);

        GridBagConstraints accountConstraints = new GridBagConstraints();
        accountConstraints.gridx = 1;
        accountConstraints.gridy = 0;
        accountConstraints.weightx = 1;
        accountConstraints.fill = GridBagConstraints.HORIZONTAL;
        accountConstraints.anchor = GridBagConstraints.WEST;
        hero.add(accountText, accountConstraints);
        hero.setPreferredSize(new Dimension(0, 168));
        card.add(hero, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(18, 22, 20, 22));

        JLabel heading = sectionHeading("Informasi Profil");
        body.add(heading);
        body.add(Box.createVerticalStrut(12));
        body.add(createProfileRow("Email", emailValue));
        body.add(Box.createVerticalStrut(8));
        body.add(createProfileRow("Peran", roleValue));
        body.add(Box.createVerticalStrut(8));
        body.add(createProfileRow("Nama Lengkap", nameField));
        body.add(Box.createVerticalStrut(8));
        body.add(createProfileRow("Nomor HP", phoneField));
        body.add(Box.createVerticalGlue());

        RoundedButton saveProfileButton =
                new RoundedButton("Simpan Perubahan", RoundedButton.Style.PRIMARY);
        saveProfileButton.setPreferredSize(new Dimension(200, 44));
        saveProfileButton.addActionListener(e -> {
            if (onSaveProfile != null) {
                onSaveProfile.accept(nameField.getText(), phoneField.getText());
            }
        });
        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        saveRow.setOpaque(false);
        saveRow.setAlignmentX(LEFT_ALIGNMENT);
        saveRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        saveRow.add(saveProfileButton);
        body.add(saveRow);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRightColumn() {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.setPreferredSize(new Dimension(0, CARDS_HEIGHT));
        column.setMaximumSize(new Dimension(Integer.MAX_VALUE, CARDS_HEIGHT));
        column.setAlignmentX(LEFT_ALIGNMENT);

        column.add(buildSecurityCard());
        column.add(Box.createVerticalStrut(16));
        column.add(buildReservationInfoCard());
        return column;
    }

    private CardPanel buildSecurityCard() {
        CardPanel card = new CardPanel(18, false, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 16, 20));
        card.setPreferredSize(new Dimension(0, 300));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        card.setAlignmentX(LEFT_ALIGNMENT);

        card.add(sectionHeading("Keamanan Akun"));
        card.add(Box.createVerticalStrut(2));
        JTextArea description =
                DisplayFormat.text("Kelola password untuk menjaga keamanan akun Anda.");
        description.setFont(Theme.FONT_BODY);
        description.setForeground(Theme.TEXT_SECONDARY);
        description.setRows(2);
        description.setColumns(48);
        description.setAlignmentX(LEFT_ALIGNMENT);
        description.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, description.getPreferredSize().height));
        card.add(description);
        card.add(Box.createVerticalStrut(10));

        configurePasswordField(oldPasswordField);
        configurePasswordField(newPasswordField);
        configurePasswordField(confirmPasswordField);
        card.add(createPasswordRow("Password Lama", oldPasswordField));
        card.add(Box.createVerticalStrut(6));
        card.add(createPasswordRow("Password Baru", newPasswordField));
        card.add(Box.createVerticalStrut(6));
        card.add(createPasswordRow("Konfirmasi Password", confirmPasswordField));
        card.add(Box.createVerticalGlue());

        RoundedButton changePasswordButton =
                new RoundedButton("Ubah Password", RoundedButton.Style.OUTLINE);
        changePasswordButton.setPreferredSize(new Dimension(170, 40));
        changePasswordButton.addActionListener(e -> {
            if (onChangePassword != null) {
                onChangePassword.change(
                        new String(oldPasswordField.getPassword()),
                        new String(newPasswordField.getPassword()),
                        new String(confirmPasswordField.getPassword()));
            }
        });
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttonRow.setOpaque(false);
        buttonRow.setAlignmentX(LEFT_ALIGNMENT);
        buttonRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        buttonRow.add(changePasswordButton);
        card.add(buttonRow);
        return card;
    }

    private CardPanel buildReservationInfoCard() {
        CardPanel card = new CardPanel(18, false, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));
        card.setPreferredSize(new Dimension(0, 252));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 252));
        card.setAlignmentX(LEFT_ALIGNMENT);

        card.add(sectionHeading("Informasi Reservasi"));
        card.add(Box.createVerticalStrut(8));
        card.add(createInfoItem(
                "Riwayat Reservasi",
                "Seluruh data pemesanan dan status reservasi Anda dapat dilihat melalui menu Riwayat."));
        card.add(Box.createVerticalStrut(8));
        card.add(createInfoItem(
                "Bukti Reservasi",
                "Detail dan bukti reservasi dapat dilihat setelah pemesanan berhasil dibuat melalui menu Riwayat."));
        return card;
    }

    private JPanel createProfileRow(String label, JComponent value) {
        CardPanel row = new CardPanel(12, false, false);
        row.setLayout(new GridBagLayout());
        row.setBackground(INFO_BACKGROUND);
        row.setBorder(new EmptyBorder(4, 14, 4, 10));
        row.setPreferredSize(new Dimension(0, 48));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        row.setAlignmentX(LEFT_ALIGNMENT);

        JLabel name = rowLabel(label);
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = 0;
        labelConstraints.weightx = 0.36;
        labelConstraints.fill = GridBagConstraints.HORIZONTAL;
        labelConstraints.anchor = GridBagConstraints.WEST;
        row.add(name, labelConstraints);

        if (value instanceof JLabel text) {
            text.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 13f));
            text.setForeground(Theme.TEXT_PRIMARY);
            text.setHorizontalAlignment(SwingConstants.LEFT);
            text.setToolTipText(text.getText());
        } else if (value instanceof RoundedTextField field) {
            field.setFont(Theme.FONT_BODY);
            field.setPreferredSize(new Dimension(280, 40));
            field.setMinimumSize(new Dimension(140, 40));
            field.setGlassStyle(false);
        }

        GridBagConstraints valueConstraints = new GridBagConstraints();
        valueConstraints.gridx = 1;
        valueConstraints.gridy = 0;
        valueConstraints.weightx = 0.64;
        valueConstraints.fill = GridBagConstraints.HORIZONTAL;
        row.add(value, valueConstraints);
        return row;
    }

    private JPanel createPasswordRow(String label, RoundedPasswordField field) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(0, 42));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JLabel name = rowLabel(label);
        name.setPreferredSize(new Dimension(150, 42));
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = 0;
        labelConstraints.weightx = 0;
        labelConstraints.fill = GridBagConstraints.HORIZONTAL;
        labelConstraints.insets = new Insets(0, 0, 0, 10);
        row.add(name, labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = 0;
        fieldConstraints.weightx = 1;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        field.setPreferredSize(new Dimension(260, 42));
        field.setMinimumSize(new Dimension(150, 42));
        field.setGlassStyle(false);
        row.add(field, fieldConstraints);
        return row;
    }

    private CardPanel createInfoItem(String title, String text) {
        CardPanel item = new CardPanel(12, false, false);
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));
        item.setBackground(INFO_BACKGROUND);
        item.setBorder(new EmptyBorder(10, 13, 10, 13));
        item.setAlignmentX(LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));

        JLabel heading = new JLabel(title);
        heading.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 14f));
        heading.setForeground(Theme.TEXT_PRIMARY);
        heading.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea description = DisplayFormat.text(text);
        description.setFont(Theme.FONT_BODY);
        description.setForeground(Theme.TEXT_SECONDARY);
        description.setRows(3);
        description.setColumns(40);
        description.setAlignmentX(LEFT_ALIGNMENT);
        description.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, description.getPreferredSize().height));

        item.add(heading);
        item.add(Box.createVerticalStrut(3));
        item.add(description);
        return item;
    }

    private static JLabel sectionHeading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 19f));
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return label;
    }

    private static JLabel rowLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY);
        label.setForeground(Theme.TEXT_SECONDARY);
        return label;
    }

    private static void configurePasswordField(RoundedPasswordField field) {
        field.setFont(Theme.FONT_BODY);
        field.setToolTipText("Klik ikon di kanan untuk menampilkan atau menyembunyikan password.");
    }

    public void setUser(User user) {
        if (user == null) {
            nameField.setText("");
            phoneField.setText("");
            emailValue.setText("-");
            roleValue.setText("-");
            nameValue.setText("Nama Pengguna");
            headerRoleValue.setText("-");
            avatar.setInitials("");
            clearPasswordFields();
            return;
        }

        String role = user.isAdmin() ? "Administrator" : "Pelanggan";
        nameField.setText(user.name());
        phoneField.setText(user.phone());
        emailValue.setText(user.email());
        roleValue.setText(role);
        nameValue.setText(user.name());
        headerRoleValue.setText(role);
        avatar.setInitials(initials(user.name()));
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) return "";
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        if (parts.length == 1) return first.toUpperCase(Locale.ROOT);
        return (first + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    public void clearPasswordFields() {
        oldPasswordField.setText("");
        newPasswordField.setText("");
        confirmPasswordField.setText("");
    }

    public void setOnSaveProfile(BiConsumer<String, String> callback) {
        onSaveProfile = callback;
    }

    public void setOnChangePassword(PasswordHandler callback) {
        onChangePassword = callback;
    }

    private static class InitialsAvatar extends JLabel {
        InitialsAvatar() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setVerticalAlignment(SwingConstants.CENTER);
            setForeground(Color.WHITE);
            setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 30f));
            setOpaque(false);
        }

        void setInitials(String initials) {
            setText(initials);
            setToolTipText(initials.isBlank() ? null : "Inisial " + initials);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.PRIMARY);
            g.fillOval(0, 0, getWidth(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class ProfileHero extends JPanel {
        private ProfileHero() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) return;

            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Path2D.Float shape = new Path2D.Float();
            shape.moveTo(20, 0);
            shape.quadTo(0, 0, 0, 20);
            shape.lineTo(0, height - 34);
            shape.curveTo(
                    width * 0.24f,
                    height - 5,
                    width * 0.38f,
                    height - 54,
                    width * 0.62f,
                    height - 42);
            shape.curveTo(
                    width * 0.79f,
                    height - 34,
                    width * 0.84f,
                    height - 62,
                    width - 18,
                    height - 52);
            shape.lineTo(width, height - 50);
            shape.lineTo(width, 20);
            shape.quadTo(width, 0, width - 20, 0);
            shape.closePath();

            g.setColor(new Color(239, 247, 242));
            g.fill(shape);
            g.clip(shape);
            Path2D.Float wave = new Path2D.Float();
            wave.moveTo(0, height - 30);
            wave.curveTo(
                    width * 0.26f,
                    height - 2,
                    width * 0.43f,
                    height - 48,
                    width * 0.66f,
                    height - 35);
            wave.curveTo(
                    width * 0.82f,
                    height - 27,
                    width * 0.88f,
                    height - 54,
                    width,
                    height - 43);
            wave.lineTo(width, height);
            wave.lineTo(0, height);
            wave.closePath();
            g.setColor(new Color(215, 237, 226, 175));
            g.fill(wave);
            g.dispose();
        }
    }

    private static class ScrollableColumn extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 72;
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
