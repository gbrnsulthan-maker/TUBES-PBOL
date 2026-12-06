package com.sportfield.ui.auth;

import com.sportfield.ui.components.PhotoCarouselPanel;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Shared composition and styling, scoped to authentication only. */
final class AuthLayout extends JPanel {
    static final Color INK = new Color(25, 32, 28);
    static final Color MUTED = new Color(106, 111, 108);
    static final Font BODY = new Font("Segoe UI", Font.PLAIN, 15);
    final PhotoCarouselPanel carousel = new PhotoCarouselPanel();

    AuthLayout(JPanel form) {
        super(new BorderLayout());
        setBackground(new Color(21, 42, 37));
        setBorder(new EmptyBorder(24, 24, 24, 24));
        JPanel card =
                new JPanel(new GridBagLayout()) {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(Color.WHITE);
                        g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 36, 36));
                        g.dispose();
                    }
                };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel viewport = new FormViewport(form);
        JScrollPane scroll =
                new JScrollPane(
                        viewport,
                        ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                        ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setPreferredSize(new Dimension(0, 0));
        scroll.setMinimumSize(new Dimension(0, 0));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 0.4;
        c.weighty = 1;
        card.add(scroll, c);
        c.gridx = 1;
        c.weightx = 0.6;
        card.add(carousel, c);
        add(card, BorderLayout.CENTER);
    }

    static JPanel form(String heading, String description) {
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("SportField");
        brand.setFont(new Font("Segoe UI", Font.BOLD, 18));
        brand.setForeground(new Color(38, 115, 74));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        form.add(brand);
        gap(form, 18);
        JLabel title = new JLabel(heading);
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(INK);
        title.setAlignmentX(LEFT_ALIGNMENT);
        form.add(title);
        gap(form, 10);
        JTextArea subtitle = text(description, 2);
        subtitle.setForeground(MUTED);
        form.add(subtitle);
        gap(form, 24);
        return form;
    }

    static JTextArea text(String value, int rows) {
        JTextArea text = new JTextArea(value, rows, 1);
        text.setFont(BODY);
        text.setOpaque(false);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setBorder(null);
        text.setAlignmentX(LEFT_ALIGNMENT);
        text.setMaximumSize(new Dimension(Integer.MAX_VALUE, rows * 22));
        return text;
    }

    static void field(JPanel form, String labelText, JTextField input, String placeholder) {
        JLabel label = new JLabel(labelText);
        label.setFont(BODY);
        label.setForeground(INK);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setLabelFor(input);
        form.add(label);
        gap(form, 6);
        input.setFont(BODY);
        input.setForeground(INK);
        input.setCaretColor(INK);
        input.setOpaque(false);
        input.setBorder(new EmptyBorder(0, 0, 0, 0));
        input.putClientProperty("JTextField.placeholderText", placeholder);
        JPanel shell =
                new JPanel(new BorderLayout()) {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(Color.WHITE);
                        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 50, 50);
                        g.setColor(
                                input.isFocusOwner()
                                        ? new Color(93, 132, 110)
                                        : new Color(226, 229, 227));
                        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 50, 50);
                        g.dispose();
                    }
                };
        shell.setOpaque(false);
        shell.setBorder(new EmptyBorder(10, 18, 10, 18));
        shell.setPreferredSize(new Dimension(320, 50));
        shell.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        shell.setMinimumSize(new Dimension(0, 50));
        shell.setAlignmentX(LEFT_ALIGNMENT);
        shell.add(input);
        input.addFocusListener(
                new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent e) {
                        shell.repaint();
                        shell.scrollRectToVisible(
                                new Rectangle(0, 0, shell.getWidth(), shell.getHeight()));
                    }

                    @Override
                    public void focusLost(FocusEvent e) {
                        shell.repaint();
                    }
                });
        form.add(shell);
        gap(form, 14);
    }

    static JButton button(String text, Runnable action) {
        JButton button =
                new JButton(text) {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        g.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setColor(getModel().isRollover() ? new Color(42, 57, 48) : INK);
                        g.fillRoundRect(0, 0, getWidth(), getHeight(), 52, 52);
                        if (isFocusOwner()) {
                            g.setColor(new Color(121, 157, 135));
                            g.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 48, 48);
                        }
                        g.dispose();
                        super.paintComponent(graphics);
                    }
                };
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI", Font.BOLD, 16));
        button.setForeground(Color.WHITE);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setPreferredSize(new Dimension(320, 52));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        button.addActionListener(e -> action.run());
        return button;
    }

    static JButton footer(JPanel form, String prompt, String linkText, Runnable action) {
        gap(form, 16);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        JLabel label = new JLabel(prompt);
        label.setFont(BODY.deriveFont(14f));
        label.setForeground(MUTED);
        JButton link = new JButton(linkText);
        link.setFont(BODY.deriveFont(Font.BOLD, 14f));
        link.setForeground(INK);
        link.setBorder(new EmptyBorder(1, 1, 1, 1));
        link.setContentAreaFilled(false);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addActionListener(e -> action.run());
        row.add(label);
        row.add(link);
        form.add(row);
        return link;
    }

    static void gap(JPanel form, int height) {
        form.add(Box.createVerticalStrut(height));
    }

    private static final class FormViewport extends JPanel implements Scrollable {
        FormViewport(JPanel form) {
            super(new GridBagLayout());
            setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(28, 32, 28, 32);
            add(form, c);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return Math.max(24, r.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getPreferredSize().height <= getParent().getHeight();
        }
    }
}
