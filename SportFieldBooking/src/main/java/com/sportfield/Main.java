package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.database.*;
import com.sportfield.service.*;
import com.sportfield.ui.MainFrame;

import javax.swing.*;

/** Entry point aplikasi SportField Booking. */
public class Main {

    public static void main(String[] args) {
        // Setup FlatLaf Look and Feel
        try {
            FlatLightLaf.setup();
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.trackArc", 999);
            UIManager.put("ScrollBar.width", 8);
        } catch (Exception e) {
            System.err.println("FlatLaf gagal dimuat, menggunakan default: " + e.getMessage());
        }

        Database database = new Database(AppPaths.dataDirectory());
        try {
            database.initialize();
            if (com.sportfield.database.SqliteMigration.migrateIfEmpty(database))
                System.out.println("MIGRATION OK: SQLite disalin ke MySQL; sumber tetap disimpan.");
            new AuthService(database).createInitialAdmin();
            new FieldService(database).seedFields();
            com.sportfield.ui.components.PhotoCarouselPanel.preload();
            if (Boolean.getBoolean("sportfield.demo")) {
                DemoData.seedIfEmpty(database);
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                    null, e.getMessage(), "Startup gagal", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(database);
            frame.setVisible(true);
        });
    }
}
