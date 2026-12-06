package com.sportfield.ui.customer;

import com.sportfield.model.User;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedPasswordField;
import com.sportfield.ui.components.RoundedTextField;

import java.awt.*;
import java.util.function.BiConsumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Panel profil dan pengaturan password akun pengguna. */
public class ProfilePanel extends JPanel {
    @FunctionalInterface
    public interface PasswordHandler {
        void change(String oldPassword, String newPassword, String confirmPassword);
    }

    private final RoundedTextField nameField = new RoundedTextField("Masukkan nama lengkap");
    private final RoundedTextField phoneField = new RoundedTextField("Contoh: 081234567890");
    private final JLabel emailValue = new JLabel("-");
    private final JLabel roleValue = new JLabel("-");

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
        setBorder(new EmptyBorder(Theme.PADDING, Theme.PADDING, Theme.PADDING, Theme.PADDING));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel title = new JLabel("Profil & Pengaturan Akun");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title);

        JLabel subtitle = new JLabel("Kelola informasi akun dan kata sandi Anda");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(subtitle);
        content.add(Box.createVerticalStrut(20));

        CardPanel profileCard = new CardPanel();
        profileCard.setLayout(new GridBagLayout());
        profileCard.setBorder(new EmptyBorder(20, 24, 20, 24));
        profileCard.setAlignmentX(LEFT_ALIGNMENT);
        profileCard.setMaximumSize(new Dimension(620, 290));

        GridBagConstraints g = gbc();
        addSectionTitle(profileCard, g, 0, "Informasi Profil");
        addReadOnlyRow(profileCard, g, 1, "Email", emailValue);
        addReadOnlyRow(profileCard, g, 2, "Peran", roleValue);
        addInputRow(profileCard, g, 3, "Nama Lengkap", nameField);
        addInputRow(profileCard, g, 4, "Nomor HP", phoneField);

        RoundedButton saveProfileBtn =
                new RoundedButton("Simpan Profil", RoundedButton.Style.PRIMARY);
        saveProfileBtn.setPreferredSize(new Dimension(160, 38));
        saveProfileBtn.addActionListener(e -> {
            if (onSaveProfile != null)
                onSaveProfile.accept(nameField.getText(), phoneField.getText());
        });
        g.gridx = 1;
        g.gridy = 5;
        g.anchor = GridBagConstraints.EAST;
        g.fill = GridBagConstraints.NONE;
        profileCard.add(saveProfileBtn, g);

        content.add(profileCard);
        content.add(Box.createVerticalStrut(18));

        CardPanel passwordCard = new CardPanel();
        passwordCard.setLayout(new GridBagLayout());
        passwordCard.setBorder(new EmptyBorder(20, 24, 20, 24));
        passwordCard.setAlignmentX(LEFT_ALIGNMENT);
        passwordCard.setMaximumSize(new Dimension(620, 250));

        GridBagConstraints pg = gbc();
        addSectionTitle(passwordCard, pg, 0, "Ubah Password");
        addInputRow(passwordCard, pg, 1, "Password Lama", oldPasswordField);
        addInputRow(passwordCard, pg, 2, "Password Baru", newPasswordField);
        addInputRow(passwordCard, pg, 3, "Konfirmasi Password", confirmPasswordField);

        RoundedButton changePassBtn =
                new RoundedButton("Ubah Password", RoundedButton.Style.OUTLINE);
        changePassBtn.setPreferredSize(new Dimension(160, 38));
        changePassBtn.addActionListener(e -> {
            if (onChangePassword != null)
                onChangePassword.change(
                        new String(oldPasswordField.getPassword()),
                        new String(newPasswordField.getPassword()),
                        new String(confirmPasswordField.getPassword()));
        });
        pg.gridx = 1;
        pg.gridy = 4;
        pg.anchor = GridBagConstraints.EAST;
        pg.fill = GridBagConstraints.NONE;
        passwordCard.add(changePassBtn, pg);

        content.add(passwordCard);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BG_MAIN);
        add(scroll, BorderLayout.CENTER);
    }

    private static GridBagConstraints gbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        return g;
    }

    private static void addSectionTitle(JPanel panel, GridBagConstraints g, int row, String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_HEADING);
        label.setForeground(Theme.TEXT_PRIMARY);
        g.gridx = 0;
        g.gridy = row;
        g.gridwidth = 2;
        g.weightx = 1;
        panel.add(label, g);
        g.gridwidth = 1;
    }

    private static void addReadOnlyRow(
            JPanel panel, GridBagConstraints g, int row, String label, JLabel value) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY);
        lbl.setForeground(Theme.TEXT_SECONDARY);
        g.gridx = 0;
        g.gridy = row;
        g.weightx = 0.3;
        panel.add(lbl, g);

        value.setFont(Theme.FONT_BODY);
        value.setForeground(Theme.TEXT_PRIMARY);
        g.gridx = 1;
        g.weightx = 0.7;
        panel.add(value, g);
    }

    private static void addInputRow(
            JPanel panel, GridBagConstraints g, int row, String label, JTextField field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY);
        lbl.setForeground(Theme.TEXT_SECONDARY);
        g.gridx = 0;
        g.gridy = row;
        g.weightx = 0.3;
        panel.add(lbl, g);

        field.setFont(Theme.FONT_BODY);
        field.setPreferredSize(new Dimension(280, 40));
        if (field instanceof RoundedTextField r) r.setGlassStyle(false);
        else if (field instanceof RoundedPasswordField r) r.setGlassStyle(false);
        g.gridx = 1;
        g.weightx = 0.7;
        panel.add(field, g);
    }

    public void setUser(User user) {
        if (user == null) {
            nameField.setText("");
            phoneField.setText("");
            emailValue.setText("-");
            roleValue.setText("-");
            clearPasswordFields();
            return;
        }
        nameField.setText(user.name());
        phoneField.setText(user.phone());
        emailValue.setText(user.email());
        roleValue.setText(user.isAdmin() ? "Administrator" : "Customer");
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
}
