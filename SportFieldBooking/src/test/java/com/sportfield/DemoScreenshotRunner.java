package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.repository.ReservationRepository;
import com.sportfield.service.*;
import com.sportfield.ui.MainFrame;
import com.sportfield.ui.customer.SlotSelectionPanel;

import java.awt.CardLayout;
import java.lang.reflect.*;
import java.nio.file.*;
import java.time.*;
import java.util.function.Consumer;

import javax.swing.*;

/** Mengisi database demo terpisah (tidak menyentuh DB pengguna) dan mengambil screenshot presentasi. */
public class DemoScreenshotRunner {
    private static MainFrame frame;

    private static Object field(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void call(Object target, String name) throws Exception {
        Method m = target.getClass().getDeclaredMethod(name);
        m.setAccessible(true);
        m.invoke(target);
    }

    private static void ui(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }

    private static void idle() throws Exception {
        long deadline = System.nanoTime() + 20_000_000_000L;
        while (System.nanoTime() < deadline) {
            boolean[] busy = {true};
            ui(() -> {
                try {
                    busy[0] = (boolean) field(frame, "busy");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            if (!busy[0]) return;
            Thread.sleep(25);
        }
        throw new AssertionError("UI worker timeout");
    }

    private static void login(String email, String password) throws Exception {
        ui(() -> {
            try {
                Object panel = field(frame, "loginPanel");
                ((JTextField) field(panel, "emailField")).setText(email);
                ((JPasswordField) field(panel, "passwordField")).setText(password);
                call(frame, "handleLogin");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        idle();
    }

    private static void showPage(String page) throws Exception {
        ui(() -> {
            try {
                Method m = MainFrame.class.getDeclaredMethod("showPage", String.class);
                m.setAccessible(true);
                m.invoke(frame, page);
                frame.validate();
                frame.repaint();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void saveScreenshot(String fileName) throws Exception {
        ui(() -> {
            try {
                frame.validate();
                frame.repaint();
                var img =
                        new java.awt.image.BufferedImage(
                                frame.getWidth(),
                                frame.getHeight(),
                                java.awt.image.BufferedImage.TYPE_INT_RGB);
                var g = img.createGraphics();
                frame.paint(g);
                g.dispose();
                Path dir = Path.of("screenshots");
                Files.createDirectories(dir);
                javax.imageio.ImageIO.write(img, "png", dir.resolve(fileName).toFile());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static void main(String[] args) throws Exception {
        Path demoDir = Files.createTempDirectory("sportfield-demo-");
        System.setProperty("sportfield.dataDir", demoDir.toString());
        Database db = new Database(demoDir);
        db.initialize();

        AuthService auth = new AuthService(db);
        auth.createInitialAdmin();
        FieldService fieldService = new FieldService(db);
        fieldService.seedFields();
        com.sportfield.database.DemoData.seedIfEmpty(db);
        LocalDate today = LocalDate.now();

        FlatLightLaf.setup();
        ui(() -> {
            frame = new MainFrame(db);
            frame.setVisible(true);
        });
        saveScreenshot("01-login.png");
        ui(() -> {
            try {
                var authLayout = (CardLayout) field(frame, "authLayout");
                var authContainer = (JPanel) field(frame, "authContainer");
                authLayout.show(authContainer, "REGISTER");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        saveScreenshot("01b-register.png");
        ui(() -> {
            try {
                var authLayout = (CardLayout) field(frame, "authLayout");
                var authContainer = (JPanel) field(frame, "authContainer");
                authLayout.show(authContainer, "LOGIN");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        login("customer1@demo.com", "demo123");
        saveScreenshot("02-customer-dashboard.png");
        showPage("C_FIELDS");
        saveScreenshot("03-customer-fields.png");
        ui(() -> {
            try {
                @SuppressWarnings("unchecked")
                var fieldsList = (java.util.List<SportField>) field(frame, "fieldData");
                String targetFieldId = fieldsList.stream()
                        .filter(f -> f.type().equals(SportField.SportType.FUTSAL))
                        .map(SportField::id)
                        .findFirst()
                        .orElseGet(() -> fieldsList.get(0).id());
                @SuppressWarnings("unchecked")
                var cb = (Consumer<String>) field(field(frame, "fieldListPanel"), "onFieldSelected");
                cb.accept(targetFieldId);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        saveScreenshot("03b-customer-detail.png");
        ui(() -> {
            try {
                SlotSelectionPanel slots = (SlotSelectionPanel) field(frame, "slotSelectionPanel");
                slots.setSelectedDate(today.plusDays(1));
                ((Runnable) field(field(frame, "fieldDetailPanel"), "onBook")).run();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        idle();
        saveScreenshot("03c-customer-slots.png");
        ui(() -> {
            try {
                SlotSelectionPanel slots = (SlotSelectionPanel) field(frame, "slotSelectionPanel");
                JPanel grid = (JPanel) field(slots, "slotGridPanel");
                ((JButton) grid.getComponent(4)).doClick();
                ((JButton) grid.getComponent(5)).doClick();
                ((Runnable) field(slots, "onBook")).run();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        saveScreenshot("03d-customer-booking-form.png");

        showPage("C_HISTORY");
        saveScreenshot("04-customer-history.png");
        ui(() -> {
            try {
                @SuppressWarnings("unchecked")
                var cb = (Consumer<String>) field(field(frame, "historyPanel"), "onReceiptAction");
                @SuppressWarnings("unchecked")
                var list = (java.util.List<Reservation>) field(frame, "reservationData");
                cb.accept(list.get(0).id());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        saveScreenshot("05-customer-receipt.png");
        showPage("C_PROFILE");
        saveScreenshot("06-customer-profile.png");

        ui(() -> {
            frame.dispose();
            frame = new MainFrame(db);
            frame.setVisible(true);
        });
        login("admin@sportfield.com", "admin123");
        saveScreenshot("07-admin-dashboard.png");
        showPage("A_RESERVATIONS");
        saveScreenshot("08-admin-reservations.png");
        showPage("A_REPORT");
        saveScreenshot("09-admin-report.png");
        showPage("A_FIELDS");
        saveScreenshot("10-admin-fields.png");
        showPage("A_SCHEDULE");
        saveScreenshot("11-admin-schedule.png");
        ui(() -> frame.dispose());
        System.out.println("DEMO SCREENSHOTS OK: " + Path.of("screenshots").toAbsolutePath());
        System.exit(0);
    }
}
