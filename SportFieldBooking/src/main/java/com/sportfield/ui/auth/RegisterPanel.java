package com.sportfield.ui.auth;

import java.awt.*;

import javax.swing.*;
import javax.swing.text.*;

/** Registration shares the login composition; validation stays in the existing service. */
public class RegisterPanel extends JPanel {
    private final JTextField namaField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField noHpField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();
    private final JTextArea errorLabel = AuthLayout.text("", 2);
    private final JButton registerButton;
    private final JButton loginLink;
    private final Runnable onRegister;

    public RegisterPanel(Runnable onRegister, Runnable onSwitchToLogin) {
        super(new BorderLayout());
        this.onRegister = onRegister;
        JPanel form =
                AuthLayout.form(
                        "Buat akun SportField.",
                        "Daftar dan temukan waktu terbaik\nuntuk bermain.");
        AuthLayout.field(form, "Nama lengkap", namaField, "Nama lengkap Anda");
        AuthLayout.field(form, "Email", emailField, "nama@email.com");
        AuthLayout.field(form, "Nomor HP", noHpField, "08xxxxxxxxxx");
        ((AbstractDocument) noHpField.getDocument()).setDocumentFilter(new PhoneFilter());
        AuthLayout.field(form, "Password", passwordField, "Minimal 6 karakter");
        AuthLayout.field(form, "Konfirmasi password", confirmPasswordField, "Ulangi password");
        passwordField.setEchoChar('\u2022');
        confirmPasswordField.setEchoChar('\u2022');
        registerButton = AuthLayout.button("Daftar", this::fireRegister);
        form.add(registerButton);
        loginLink = AuthLayout.footer(form, "Sudah punya akun?", "Masuk", onSwitchToLogin);
        AuthLayout.gap(form, 12);
        errorLabel.setFont(AuthLayout.BODY.deriveFont(13f));
        errorLabel.setForeground(new Color(162, 48, 48));
        form.add(errorLabel);
        for (JTextField field :
                new JTextField[] {
                    namaField, emailField, noHpField, passwordField, confirmPasswordField
                }) field.addActionListener(e -> fireRegister());
        add(new AuthLayout(form), BorderLayout.CENTER);
    }

    /** Same input filter as before: digits, an optional leading '+', and at most 15 characters. */
    private static class PhoneFilter extends DocumentFilter {
        private static final int MAX_LENGTH = 15;

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, text, attr);
        }

        @Override
        public void replace(
                FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (text == null) {
                super.replace(fb, offset, length, text, attrs);
                return;
            }
            StringBuilder clean = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                boolean leadingPlus = c == '+' && offset == 0 && i == 0;
                if (Character.isDigit(c) || leadingPlus) clean.append(c);
            }
            int room = MAX_LENGTH - (fb.getDocument().getLength() - length);
            if (room <= 0 && clean.length() > 0) return;
            if (clean.length() > room) clean.setLength(Math.max(room, 0));
            super.replace(fb, offset, length, clean.toString(), attrs);
        }
    }

    public String getNama() {
        return namaField.getText().trim();
    }

    public String getEmail() {
        return emailField.getText().trim();
    }

    public String getNoHp() {
        return noHpField.getText().trim();
    }

    public String getPassword() {
        return new String(passwordField.getPassword());
    }

    public String getConfirmPassword() {
        return new String(confirmPasswordField.getPassword());
    }

    public void setError(String message) {
        errorLabel.setForeground(new Color(162, 48, 48));
        errorLabel.setText(message);
        errorLabel.scrollRectToVisible(
                new Rectangle(0, 0, errorLabel.getWidth(), errorLabel.getHeight()));
    }

    public void setSuccess(String message) {
        errorLabel.setForeground(new Color(38, 115, 74));
        errorLabel.setText(message);
    }

    public void clearFields() {
        for (JTextField field :
                new JTextField[] {
                    namaField, emailField, noHpField, passwordField, confirmPasswordField
                }) field.setText("");
        errorLabel.setText("");
    }

    private void fireRegister() {
        errorLabel.setText("");
        if (onRegister != null) onRegister.run();
    }
}
