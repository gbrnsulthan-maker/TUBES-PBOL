package com.sportfield.ui.auth;

import com.sportfield.ui.Theme;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedPasswordField;
import com.sportfield.ui.components.RoundedTextField;
import com.sportfield.ui.components.IconManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

public class LoginPanel extends JPanel {

    private final RoundedTextField emailField;
    private final RoundedPasswordField passwordField;
    private final JLabel errorLabel;
    private final Runnable onLogin;
    private final Runnable onSwitchToRegister;
    private final JPanel heroPanel;
    private final RoundedButton loginButton;

    public LoginPanel(Runnable onLogin, Runnable onSwitchToRegister) {
        this.onLogin = onLogin;
        this.onSwitchToRegister = onSwitchToRegister;

        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        heroPanel = new HeroPanel();
        heroPanel.setPreferredSize(new Dimension(560, Theme.WINDOW_HEIGHT));
        add(heroPanel, BorderLayout.WEST);

        JPanel formArea = new JPanel(new GridBagLayout());
        formArea.setBackground(Color.WHITE);
        formArea.setBorder(new EmptyBorder(40, 48, 40, 48));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setMaximumSize(new Dimension(430, 560));

        JLabel brand = new JLabel("SPORTFIELD");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 14));
        brand.setForeground(Theme.PRIMARY);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(brand);
        form.add(Box.createVerticalStrut(30));

        JLabel title = new JLabel("Masuk");
        title.setFont(new Font("Segoe UI", Font.BOLD, 34));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);

        JLabel subtitle = new JLabel("Selamat datang kembali! Silakan masuk untuk melanjutkan.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(30));

        JLabel emailLabel = createFieldLabel("Email");
        form.add(emailLabel);
        form.add(Box.createVerticalStrut(8));

        emailField = new RoundedTextField("nama@email.com");
        styleInput(emailField);
        form.add(emailField);
        form.add(Box.createVerticalStrut(18));

        form.add(createFieldLabel("Password"));
        form.add(Box.createVerticalStrut(8));

        passwordField = new RoundedPasswordField("Masukkan password");
        styleInput(passwordField);
        form.add(passwordField);

        errorLabel = new JLabel(" ");
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setVisible(false);
        form.add(Box.createVerticalStrut(10));
        form.add(errorLabel);

        form.add(Box.createVerticalStrut(16));

        loginButton = new RoundedButton("Masuk", RoundedButton.Style.PRIMARY);
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 15));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.addActionListener(e -> fireLogin());
        form.add(loginButton);

        JPanel registerRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        registerRow.setOpaque(false);
        registerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel registerPrompt = new JLabel("Belum punya akun?");
        registerPrompt.setFont(Theme.FONT_SMALL);
        registerPrompt.setForeground(Theme.TEXT_SECONDARY);
        registerRow.add(registerPrompt);

        JLabel registerLink = new JLabel("Daftar");
        registerLink.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        registerLink.setForeground(Theme.PRIMARY);
        registerLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        registerLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (LoginPanel.this.onSwitchToRegister != null) {
                    LoginPanel.this.onSwitchToRegister.run();
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                registerLink.setText("<html><u>Daftar</u></html>");
            }

            @Override
            public void mouseExited(MouseEvent e) {
                registerLink.setText("Daftar");
            }
        });
        registerRow.add(registerLink);
        form.add(Box.createVerticalStrut(22));
        form.add(registerRow);

        formArea.add(form);
        JScrollPane scroll = new JScrollPane(formArea);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        KeyAdapter enterKey = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    fireLogin();
                }
            }
        };
        emailField.addKeyListener(enterKey);
        passwordField.addKeyListener(enterKey);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean showHero = getWidth() >= 1100;
                if (heroPanel.isVisible() != showHero) {
                    heroPanel.setVisible(showHero);
                    revalidate();
                }
            }
        });
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD));
        label.setForeground(Theme.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void styleInput(JComponent field) {
        if (field instanceof RoundedTextField) {
            ((RoundedTextField) field).setGlassStyle(false);
        } else if (field instanceof RoundedPasswordField) {
            ((RoundedPasswordField) field).setGlassStyle(false);
        }
        field.setFont(Theme.FONT_BODY);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    public String getEmail() {
        return emailField.getText().trim();
    }

    public String getPassword() {
        return new String(passwordField.getPassword());
    }

    public void setError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        revalidate();
        repaint();
    }

    public void clearFields() {
        emailField.setText("");
        passwordField.setText("");
        errorLabel.setText(" ");
        errorLabel.setVisible(false);
        revalidate();
        repaint();
    }

    public void setLoading(boolean loading) {
        emailField.setEnabled(!loading);
        passwordField.setEnabled(!loading);
        loginButton.setEnabled(!loading);
        loginButton.setText(loading ? "Memeriksa..." : "Masuk");
        setCursor(Cursor.getPredefinedCursor(
                loading ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        errorLabel.setForeground(Theme.DANGER);
        revalidate();
        repaint();
    }

    private void fireLogin() {
        errorLabel.setText(" ");
        errorLabel.setVisible(false);
        if (onLogin != null) {
            onLogin.run();
        }
    }

    // Panel branding bersama untuk login dan registrasi.
    static class HeroPanel extends JPanel {

        HeroPanel() {
            this("BOOK YOUR GAME",
                "<html>Temukan Lapangan.<br>Mulai Permainanmu.</html>",
                "<html>Pesan fasilitas olahraga favoritmu dengan mudah<br>dan fokus pada permainan.</html>");
        }

        HeroPanel(String eyebrowText, String headlineHtml, String detailHtml) {
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(30, 44, 44, 44));
            setOpaque(false);

            JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            brand.setOpaque(false);
            brand.add(IconManager.label(IconManager.Name.BALL, Color.WHITE, 30));
            JLabel brandName = new JLabel("SportField");
            brandName.setFont(new Font("Segoe UI", Font.BOLD, 22));
            brandName.setForeground(Color.WHITE);
            brand.add(brandName);
            add(brand, BorderLayout.NORTH);

            JPanel copy = new JPanel();
            copy.setOpaque(false);
            copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));

            JLabel eyebrow = new JLabel(eyebrowText);
            eyebrow.setFont(new Font("Segoe UI", Font.BOLD, 12));
            eyebrow.setForeground(new Color(189, 231, 203));
            eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
            copy.add(eyebrow);
            copy.add(Box.createVerticalStrut(12));

            JLabel headline = new JLabel(headlineHtml);
            headline.setFont(new Font("Segoe UI", Font.BOLD, 30));
            headline.setForeground(Color.WHITE);
            headline.setAlignmentX(Component.LEFT_ALIGNMENT);
            copy.add(headline);
            copy.add(Box.createVerticalStrut(12));

            JLabel detail = new JLabel(detailHtml);
            detail.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            detail.setForeground(new Color(225, 242, 229));
            detail.setAlignmentX(Component.LEFT_ALIGNMENT);
            copy.add(detail);

            add(copy, BorderLayout.SOUTH);
            add(new CourtIllustration(), BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();

            g2.setPaint(new GradientPaint(0, 0, new Color(16, 61, 43),
                    width, height, new Color(23, 107, 69)));
            g2.fillRect(0, 0, width, height);

            g2.setColor(new Color(255, 255, 255, 12));
            g2.fill(new Ellipse2D.Double(width * 0.54, height * 0.12, width * 0.60, width * 0.60));
            g2.setColor(new Color(255, 255, 255, 10));
            g2.fill(new Ellipse2D.Double(-width * 0.24, height * 0.54, width * 0.58, width * 0.58));

            g2.dispose();
        }
    }

    private static final class CourtIllustration extends JPanel {
        private CourtIllustration() {
            setOpaque(false);
            setPreferredSize(new Dimension(460, 360));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double scale = Math.min(getWidth() / 460.0, getHeight() / 360.0);
            g.translate((getWidth() - 460 * scale) / 2, (getHeight() - 360 * scale) / 2);
            g.scale(scale, scale);

            g.setColor(new Color(4, 33, 25, 55));
            g.fill(new RoundRectangle2D.Double(26, 48, 408, 256, 26, 26));
            g.setColor(new Color(189, 231, 203));
            g.fill(new RoundRectangle2D.Double(20, 40, 408, 256, 24, 24));
            g.setColor(new Color(23, 107, 69));
            g.fill(new RoundRectangle2D.Double(28, 48, 392, 240, 18, 18));

            g.setColor(new Color(255, 255, 255, 35));
            for (int i = 0; i < 8; i++) {
                g.fillRect(30 + i * 49, 50, 24, 236);
            }

            g.setColor(new Color(239, 250, 241));
            g.setStroke(new BasicStroke(2.2f));
            g.draw(new RoundRectangle2D.Double(43, 62, 362, 212, 4, 4));
            g.drawLine(224, 62, 224, 274);
            g.draw(new Ellipse2D.Double(184, 128, 80, 80));
            g.drawRect(43, 111, 58, 114);
            g.drawRect(347, 111, 58, 114);
            g.drawRect(43, 140, 25, 56);
            g.drawRect(380, 140, 25, 56);
            g.draw(new Ellipse2D.Double(216, 164, 16, 16));

            g.setColor(new Color(255, 255, 255, 190));
            g.setStroke(new BasicStroke(1.3f));
            g.drawLine(62, 318, 398, 318);
            g.setFont(new Font("Segoe UI", Font.BOLD, 10));
            g.drawString("FUTSAL  /  BADMINTON  /  BASKETBALL  /  TENNIS", 92, 340);
            g.dispose();
        }
    }
}