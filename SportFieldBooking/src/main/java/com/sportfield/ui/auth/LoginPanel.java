package com.sportfield.ui.auth;

import java.awt.*;

import javax.swing.*;

/** Login form; authentication remains in AuthService via the existing callback. */
public class LoginPanel extends JPanel {
    private final JTextField emailField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JTextArea errorLabel = AuthLayout.text("", 2);
    private final JButton loginButton;
    private final JButton registerLink;
    private final Runnable onLogin;

    public LoginPanel(Runnable onLogin, Runnable onSwitchToRegister) {
        super(new BorderLayout());
        this.onLogin = onLogin;
        JPanel form =
                AuthLayout.form(
                        "Selamat datang kembali.",
                        "Masuk untuk melanjutkan reservasi\nlapanganmu.");
        AuthLayout.field(form, "Email", emailField, "nama@email.com");
        AuthLayout.field(form, "Password", passwordField, "Masukkan password");
        passwordField.setEchoChar('\u2022');
        loginButton = AuthLayout.button("Masuk", this::fireLogin);
        form.add(loginButton);
        registerLink = AuthLayout.footer(form, "Belum punya akun?", "Daftar", onSwitchToRegister);
        AuthLayout.gap(form, 12);
        errorLabel.setForeground(new Color(162, 48, 48));
        errorLabel.setFont(AuthLayout.BODY.deriveFont(13f));
        form.add(errorLabel);
        emailField.addActionListener(e -> fireLogin());
        passwordField.addActionListener(e -> fireLogin());
        add(new AuthLayout(form), BorderLayout.CENTER);
    }

    public String getEmail() {
        return emailField.getText().trim();
    }

    public String getPassword() {
        return new String(passwordField.getPassword());
    }

    public void setError(String message) {
        errorLabel.setText(message);
    }

    public void clearFields() {
        emailField.setText("");
        passwordField.setText("");
        errorLabel.setText("");
    }

    private void fireLogin() {
        errorLabel.setText("");
        if (onLogin != null) onLogin.run();
    }
}
