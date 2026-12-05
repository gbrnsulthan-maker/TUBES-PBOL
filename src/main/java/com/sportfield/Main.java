package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.ui.MainFrame;

import javax.swing.*;

/**
 * Entry point aplikasi SportField Booking.
 */
public class Main {

    public static void main(String[] args) {
        // Setup FlatLaf Look and Feel
        try {
            FlatLightLaf.setup();
            UIManager.put("Button.arc", 12);
            UIManager.put("Button.font", new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
            UIManager.put("Button.margin", new java.awt.Insets(9, 16, 9, 16));
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Component.innerFocusWidth", 0);
            UIManager.put("TextField.arc", 10);
            UIManager.put("PasswordField.arc", 10);
            UIManager.put("ComboBox.arc", 10);
            UIManager.put("ProgressBar.arc", 10);
            UIManager.put("Table.rowHeight", 34);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.selectionBackground", new java.awt.Color(225, 243, 237));
            UIManager.put("Table.selectionForeground", new java.awt.Color(16, 94, 76));
            UIManager.put("ScrollPane.border", javax.swing.BorderFactory.createEmptyBorder());
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.trackArc", 999);
            UIManager.put("ScrollBar.width", 8);
        } catch (Exception e) {
            System.err.println("FlatLaf gagal dimuat, menggunakan default: " + e.getMessage());
        }

        // Launch UI on EDT
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
