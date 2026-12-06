package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.service.*;
import com.sportfield.ui.MainFrame;
import com.sportfield.ui.customer.SlotSelectionPanel;

import java.awt.CardLayout;
import java.lang.reflect.*;
import java.nio.file.*;
import java.time.*;
import java.util.function.Consumer;

import javax.swing.*;

/** Regression test of real panel callbacks and asynchronous service integration. */
public class BaselineSmokeTest {
    private static MainFrame frame;
    private static final java.util.concurrent.atomic.AtomicReference<Throwable>
            asynchronousFailure = new java.util.concurrent.atomic.AtomicReference<>();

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

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void saveScreenshot(String fileName) throws Exception {
        java.awt.image.BufferedImage screenshot =
                new java.awt.image.BufferedImage(
                        frame.getWidth(),
                        frame.getHeight(),
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = screenshot.createGraphics();
        frame.paint(graphics);
        graphics.dispose();
        Path dir = Path.of("screenshots");
        Files.createDirectories(dir);
        javax.imageio.ImageIO.write(screenshot, "png", dir.resolve(fileName).toFile());
    }

    private static void showPage(String page) throws Exception {
        Method m = MainFrame.class.getDeclaredMethod("showPage", String.class);
        m.setAccessible(true);
        m.invoke(frame, page);
        frame.validate();
        frame.repaint();
    }

    @FunctionalInterface
    private interface UiAction {
        void run() throws Exception;
    }

    private static void ui(UiAction action) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                action.run();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void idle() throws Exception {
        long deadline = System.nanoTime() + 20_000_000_000L;
        while (System.nanoTime() < deadline) {
            boolean[] busy = {true};
            ui(() -> busy[0] = (boolean) field(frame, "busy"));
            if (asynchronousFailure.get() != null)
                throw new AssertionError("Asynchronous UI error", asynchronousFailure.get());
            if (!busy[0]) return;
            Thread.sleep(25);
        }
        throw new AssertionError("UI worker timeout");
    }

    private static void login(String email, String password) throws Exception {
        ui(() -> {
            Object panel = field(frame, "loginPanel");
            ((JTextField) field(panel, "emailField")).setText(email);
            ((JPasswordField) field(panel, "passwordField")).setText(password);
            call(frame, "handleLogin");
        });
        idle();
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        try {
            Path path = Files.createTempDirectory("sportfield-ui-");
            System.setProperty("sportfield.dataDir", path.toString());
            Database db = new Database(path);
            db.initialize();
            AuthService auth = new AuthService(db);
            auth.createInitialAdmin();
            auth.register(
                    "Student", "student@example.com", "081234567890", "secret123", "secret123");
            auth.register("Other", "other@example.com", "081234567891", "secret123", "secret123");
            new FieldService(db).seedFields();
            FlatLightLaf.setup();
            Thread.setDefaultUncaughtExceptionHandler(
                    (thread, error) -> asynchronousFailure.set(error));
            ui(() ->
                    new Timer(
                                    100,
                                    e -> {
                                        for (java.awt.Window window :
                                                java.awt.Window.getWindows()) {
                                            if (window instanceof java.awt.Dialog
                                                    && window.isVisible()) {
                                                asynchronousFailure.set(
                                                        new AssertionError(
                                                                "Unexpected dialog: "
                                                                        + ((java.awt.Dialog) window)
                                                                                .getTitle()));
                                                window.dispose();
                                            }
                                        }
                                    })
                            .start());
            ui(() -> {
                frame = new MainFrame(db);
                frame.setVisible(true);
                check(frame.isShowing(), "Window did not open");
                saveScreenshot("01-login.png");
                var authLayout = (CardLayout) field(frame, "authLayout");
                var authContainer = (JPanel) field(frame, "authContainer");
                authLayout.show(authContainer, "REGISTER");
                frame.validate();
                frame.repaint();
                saveScreenshot("01b-register.png");
                authLayout.show(authContainer, "LOGIN");
                frame.validate();
                frame.repaint();
            });
            login("@", "secret123");
            ui(() -> check(field(frame, "currentUser") == null, "Invalid login accepted"));
            login("student@example.com", "secret123");
            ui(() -> {
                check(
                        ((User) field(frame, "currentUser")).email().equals("student@example.com"),
                        "Login failed");
                saveScreenshot("02-customer-dashboard.png");
                showPage("C_FIELDS");
                saveScreenshot("03-customer-fields.png");
                ((Consumer<String>) field(field(frame, "fieldListPanel"), "onFieldSelected"))
                        .accept("f-002");
                check(
                        ((JPanel) field(frame, "fieldDetailPanel")).isVisible(),
                        "Detail callback lost");
                saveScreenshot("03b-customer-detail.png");
                SlotSelectionPanel slots = (SlotSelectionPanel) field(frame, "slotSelectionPanel");
                slots.setSelectedDate(LocalDate.now().plusDays(1));
                ((Runnable) field(field(frame, "fieldDetailPanel"), "onBook")).run();
            });
            idle();
            ui(() -> {
                SlotSelectionPanel slots = (SlotSelectionPanel) field(frame, "slotSelectionPanel");
                saveScreenshot("03c-customer-slots.png");
                JPanel grid = (JPanel) field(slots, "slotGridPanel");
                ((JButton) grid.getComponent(0)).doClick();
                ((JButton) grid.getComponent(1)).doClick();
                ((Runnable) field(slots, "onBook")).run();
                BookingRequest request = (BookingRequest) field(frame, "pendingReservation");
                check(request.duration() * request.quotedRate() == 240000, "Wrong total");
                saveScreenshot("03d-customer-booking-form.png");
                Object form = field(frame, "reservationFormPanel");
                ((JRadioButton) field(form, "transferRadio")).doClick();
                ((Runnable) field(form, "onConfirm")).run();
            });
            idle();
            User student = auth.login("student@example.com", "secret123");
            check(new BookingService(db).list(student).size() == 1, "Booking not stored");
            ui(() -> call(frame, "searchAvailableSlots"));
            idle();
            ui(() -> {
                JPanel grid = (JPanel) field(field(frame, "slotSelectionPanel"), "slotGridPanel");
                check(!grid.getComponent(0).isEnabled(), "Reserved slot available");
                ((JButton) grid.getComponent(2)).doClick();
                ((Runnable) field(field(frame, "slotSelectionPanel"), "onBook")).run();
                Object form = field(frame, "reservationFormPanel");
                ((JRadioButton) field(form, "cashRadio")).doClick();
                ((Runnable) field(form, "onConfirm")).run();
            });
            idle();
            var studentReservations = new BookingService(db).list(student);
            check(studentReservations.size() == 2, "Cash booking not stored");
            String receiptId = studentReservations.get(0).id();
            ui(() -> {
                Object history = field(frame, "historyPanel");
                showPage("C_HISTORY");
                saveScreenshot("04-customer-history.png");
                ((Consumer<String>) field(history, "onReceiptAction")).accept(receiptId);
                Object payment = field(frame, "paymentPanel");
                check(((JPanel) payment).isVisible(), "Receipt panel not shown from history");
                check(
                        ((JLabel) field(payment, "txIdLabel")).getText().equals(receiptId),
                        "Receipt ID mismatch");
                saveScreenshot("05-customer-receipt.png");
                Object profile = field(frame, "profilePanel");
                check(
                        ((JTextField) field(profile, "nameField")).getText().equals("Student"),
                        "ProfilePanel not populated with current user");
                showPage("C_PROFILE");
                saveScreenshot("06-customer-profile.png");
            });
            String cancelId =
                    studentReservations.stream()
                            .filter(r -> r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN)
                            .findFirst()
                            .orElseThrow()
                            .id();
            new BookingService(db).cancel(student, cancelId);
            ui(() -> call(frame, "searchAvailableSlots"));
            idle();
            ui(() -> {
                JPanel grid = (JPanel) field(field(frame, "slotSelectionPanel"), "slotGridPanel");
                check(grid.getComponent(2).isEnabled(), "Cancelled slot not freed in UI");
                ((JButton) grid.getComponent(2)).doClick();
                ((Runnable) field(field(frame, "slotSelectionPanel"), "onBook")).run();
                Object form = field(frame, "reservationFormPanel");
                ((JRadioButton) field(form, "cashRadio")).doClick();
                ((Runnable) field(form, "onConfirm")).run();
            });
            idle();
            String pendingCashId =
                    new BookingService(db)
                            .list(student)
                            .stream()
                            .filter(r -> r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN)
                            .findFirst()
                            .orElseThrow()
                            .id();
            ui(() -> {
                frame.dispose();
                frame = new MainFrame(db);
                frame.setVisible(true);
            });
            login("other@example.com", "secret123");
            ui(() -> {
                check(
                        ((java.util.List<?>) field(frame, "reservationData")).isEmpty(),
                        "UI leaked another user's history");
                frame.dispose();
                frame = new MainFrame(db);
                frame.setVisible(true);
            });
            login("admin@sportfield.com", "admin123");
            ui(() -> {
                check(
                        ((JPanel) field(frame, "adminDashboard")).isShowing(),
                        "Admin dashboard not displayed");
                saveScreenshot("07-admin-dashboard.png");
                Object adminReservations = field(frame, "adminReservationPanel");
                var resTable = (JTable) field(adminReservations, "table");
                int targetRow = -1;
                for (int r = 0; r < resTable.getRowCount(); r++) {
                    if (pendingCashId.equals(resTable.getValueAt(r, 0))) {
                        targetRow = r;
                        break;
                    }
                }
                check(targetRow >= 0, "Pending cash reservation not shown in admin table");
                resTable.setRowSelectionInterval(targetRow, targetRow);
                check(
                        ((JButton) field(adminReservations, "confirm")).isEnabled(),
                        "Confirm cash button not enabled for TUNAI/MENUNGGU_PEMBAYARAN");
            });
            new BookingService(db)
                    .confirmCash(
                            auth.login("admin@sportfield.com", "admin123"), pendingCashId);
            ui(() -> {
                try {
                    Method refresh =
                            MainFrame.class.getDeclaredMethod("refreshData", Runnable.class);
                    refresh.setAccessible(true);
                    refresh.invoke(frame, (Runnable) () -> {});
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            idle();
            ui(() -> {
                Object report = field(frame, "reportPanel");
                var tableModel = (javax.swing.table.DefaultTableModel) field(report, "tableModel");
                check(tableModel.getRowCount() == 3, "Report not using actual data");
                ((JComboBox<?>) field(report, "statusFilter")).setSelectedIndex(1);
                check(tableModel.getRowCount() == 0, "Report status filter broken");
                ((JComboBox<?>) field(report, "statusFilter")).setSelectedIndex(2);
                check(tableModel.getRowCount() == 2, "Report confirmed filter broken");
                ((JComboBox<?>) field(report, "statusFilter")).setSelectedIndex(0);
                ((JComboBox<?>) field(report, "periodeFilter")).setSelectedIndex(1);
                check(tableModel.getRowCount() == 0, "Report date filter broken");
                ((JComboBox<?>) field(report, "periodeFilter")).setSelectedIndex(0);
                Path csvOut = path.resolve("report-export.csv");
                com.sportfield.ui.admin.ReportPanel.writeCsv(
                        csvOut,
                        (java.util.List<Reservation>) field(report, "reservations"));
                String csvText = Files.readString(csvOut);
                check(
                        csvText.startsWith("ID,Pelanggan,Lapangan,Tanggal,Mulai,Selesai,Total,Status,Pembayaran\n")
                                && csvText.contains(pendingCashId),
                        "CSV export content invalid");
                Object charts = field(report, "chartsPanel");
                var revEntries = (java.util.List<?>) field(field(charts, "revenueChart"), "entries");
                var cntEntries = (java.util.List<?>) field(field(charts, "countChart"), "entries");
                var fldEntries = (java.util.List<?>) field(field(charts, "topFieldChart"), "entries");
                check(revEntries.size() == 1 && cntEntries.size() == 1 && fldEntries.size() == 1,
                        "Chart entries count mismatch");
                check(
                        ((long) field(revEntries.get(0), "value")) == 360000L
                                && ((long) field(cntEntries.get(0), "value")) == 2L
                                && ((long) field(fldEntries.get(0), "value")) == 2L,
                        "Chart values mismatch");
                showPage("A_RESERVATIONS");
                saveScreenshot("08-admin-reservations.png");
                showPage("A_REPORT");
                saveScreenshot("09-admin-report.png");
                showPage("A_FIELDS");
                saveScreenshot("10-admin-fields.png");
                Object manage = field(frame, "manageFieldPanel");
                ((Runnable) field(manage, "onAddField")).run();
                check(
                        ((JPanel) field(frame, "addFieldPanel")).isVisible(),
                        "Add field navigation broken");
                Object add = field(frame, "addFieldPanel");
                ((JTextField) field(add, "namaField")).setText("UI Test Court");
                ((JTextField) field(add, "hargaField")).setText("50000");
                ((JComboBox<?>) field(add, "jenisCombo")).setSelectedIndex(1);
                call(add, "save");
            });
            idle();
            check(new FieldService(db).list().size() == 5, "Admin field save not stored");
            ui(() -> {
                check(
                        ((java.util.List<?>) field(field(frame, "fieldListPanel"), "currentFields"))
                                        .size()
                                == 5,
                        "Customer list not synchronized");
                Object schedule = field(frame, "manageSchedulePanel");
                ((JComboBox<?>) field(schedule, "fieldCombo")).setSelectedIndex(0);
                ((JComboBox<String>) field(schedule, "bukaCombo")).setSelectedItem("06:00");
                ((Runnable) field(schedule, "onSave")).run();
            });
            idle();
            check(
                    new FieldService(db).list().get(0).opening().equals(LocalTime.of(6, 0)),
                    "Schedule save failed");
            ui(() -> {
                showPage("A_SCHEDULE");
                saveScreenshot("11-admin-schedule.png");
                frame.dispose();
            });
            System.out.println(
                    "PASS: Swing login, detail, booking, transfer, slot blocking, account"
                        + " isolation, admin add, shared fields, schedule");
            System.exit(0);
        } catch (Throwable error) {
            error.printStackTrace();
            if (frame != null) frame.dispose();
            System.exit(1);
        }
    }
}
