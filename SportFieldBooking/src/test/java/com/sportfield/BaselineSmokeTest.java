package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.service.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.MainFrame;
import com.sportfield.ui.admin.AdminDashboard;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.customer.HistoryPanel;
import com.sportfield.ui.customer.SlotSelectionPanel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.lang.reflect.*;
import java.nio.file.*;
import java.time.*;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.*;

/** Regression test of real panel callbacks and asynchronous service integration. */
public class BaselineSmokeTest {
    private static MainFrame frame;
    private static final java.util.concurrent.atomic.AtomicReference<Throwable>
            asynchronousFailure = new java.util.concurrent.atomic.AtomicReference<>();
    private static volatile boolean allowProfileDialog;
    private static volatile boolean allowDashboardDetailDialog;
    private static volatile boolean allowLogoutConfirmation;
    private static volatile String observedDialogTitle;
    private static volatile String observedDialogMessage;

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

    private static void saveScreenshotAtSize(String fileName, int width, int height)
            throws Exception {
        java.awt.Dimension originalSize = frame.getSize();
        frame.setSize(width, height);
        frame.validate();
        if ("06-customer-profile.png".equals(fileName)) {
            Object profile = field(frame, "profilePanel");
            checkTextVisible(
                    (Container) profile,
                    "Kelola informasi akun dan keamanan untuk pengalaman reservasi yang lebih aman.");
            checkTextVisible(
                    (Container) profile, "Kelola password untuk menjaga keamanan akun Anda.");
            checkTextVisible(
                    (Container) profile,
                    "Seluruh data pemesanan dan status reservasi Anda dapat dilihat melalui menu Riwayat.");
            checkTextVisible(
                    (Container) profile,
                    "Detail dan bukti reservasi dapat dilihat setelah pemesanan berhasil dibuat melalui menu Riwayat.");
        }
        if (fileName.startsWith("07-admin-dashboard")) {
            AdminDashboard dashboard = (AdminDashboard) field(frame, "adminDashboard");
            for (String text :
                    List.of(
                            "Dashboard Admin",
                            "Dashboard SportField",
                            "Total Lapangan",
                            "Reservasi Hari Ini",
                            "Menunggu Konfirmasi",
                            "Total Pendapatan",
                            "Statistik Reservasi (7 Hari Terakhir)",
                            "Semua status menurut tanggal bermain.",
                            "Status Reservasi",
                            "Jumlah reservasi menurut status terkini.",
                            "Reservasi Terbaru",
                            "Ringkasan Reservasi Terbaru",
                            "Status terkini; urut waktu dibuat.")) {
                checkLabelVisible(dashboard, text);
            }
        }
        if ("08-admin-reservations.png".equals(fileName)) {
            JPanel reservations = (JPanel) field(frame, "adminReservationPanel");
            JButton detail = findButton(reservations, "Lihat Detail");
            check(
                    detail != null && detail.isVisible() && detail.getHeight() >= 38,
                    "Reservation actions are not visible at 1366x768");
        }
        if ("09-admin-report.png".equals(fileName)) {
            Container report = (Container) field(frame, "reportPanel");
            for (String text :
                    List.of(
                            "Laporan",
                            "Reservasi dan pendapatan lunas menurut tanggal bermain.",
                            "Total Reservasi",
                            "Pendapatan Lunas",
                            "Rata-rata per Hari",
                            "Daftar Reservasi")) {
                checkLabelVisible(report, text);
            }
            JTable reportTable = (JTable) field(report, "table");
            check(
                    reportTable.getWidth() > 900 && reportTable.getTableHeader().getHeight() > 0,
                    "Report table is not laid out at usable screen bounds");
        }
        saveScreenshot(fileName);
        frame.setSize(originalSize);
        frame.validate();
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

    private static JButton findButton(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button && text.equals(button.getText())) return button;
            if (component instanceof Container child) {
                JButton found = findButton(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JLabel findLabel(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JLabel label && text.equals(label.getText())) return label;
            if (component instanceof Container child) {
                JLabel found = findLabel(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JOptionPane findOptionPane(Container container) {
        if (container instanceof JOptionPane pane) return pane;
        for (Component component : container.getComponents()) {
            if (component instanceof Container child) {
                JOptionPane found = findOptionPane(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void checkTextVisible(Container container, String text) throws Exception {
        JTextArea area = findTextArea(container, text);
        check(area != null, "Expected wrapped text missing: " + text);
        Rectangle2D lastCharacter =
                area.modelToView2D(area.getDocument().getLength() - 1);
        check(
                lastCharacter != null
                        && lastCharacter.getMinX() >= 0
                        && lastCharacter.getMaxX() <= area.getWidth()
                        && lastCharacter.getMinY() >= 0
                        && lastCharacter.getMaxY() <= area.getHeight(),
                "Wrapped text clipped at 1366x768: " + text);
    }

    private static void checkLabelVisible(Container container, String text) {
        JLabel label = findLabel(container, text);
        check(label != null, "Expected dashboard label missing: " + text);
        check(
                label.getWidth() >= label.getPreferredSize().width
                        && label.getHeight() >= label.getPreferredSize().height,
                "Dashboard label clipped at 1366x768: "
                        + text
                        + " ("
                        + label.getWidth()
                        + "x"
                        + label.getHeight()
                        + " < "
                        + label.getPreferredSize()
                        + ")");
    }

    private static JTextArea findTextArea(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextArea area && text.equals(area.getText())) return area;
            if (component instanceof Container child) {
                JTextArea found = findTextArea(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void waitForProfileDialog() throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (allowProfileDialog && System.nanoTime() < deadline) Thread.sleep(20);
        check(!allowProfileDialog, "Expected profile feedback dialog did not close");
    }

    private static void waitForDashboardDetailDialog() throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (allowDashboardDetailDialog && System.nanoTime() < deadline) Thread.sleep(20);
        check(!allowDashboardDetailDialog, "Expected reservation detail dialog did not close");
    }

    private static void waitForLogoutConfirmation() throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (allowLogoutConfirmation && System.nanoTime() < deadline) Thread.sleep(20);
        check(!allowLogoutConfirmation, "Expected logout confirmation dialog did not close");
    }

    @SuppressWarnings("unchecked")
    private static void assertDashboardData(
            AdminDashboard dashboard, List<SportField> fields, List<Reservation> reservations)
            throws Exception {
        LocalDate today = LocalDate.now();
        int activeFields = (int) fields.stream().filter(SportField::active).count();
        long todayCount =
                reservations.stream()
                        .filter(r -> r.date().equals(today))
                        .filter(
                                r ->
                                        r.displayStatus() != Reservation.Status.DIBATALKAN
                                                && r.displayStatus()
                                                        != Reservation.Status.KEDALUWARSA)
                        .count();
        long pendingCount =
                reservations.stream()
                        .filter(
                                r ->
                                        r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN
                                                && r.payment().method() == PaymentMethod.TUNAI
                                                && r.payment().status()
                                                        == Payment.Status.BELUM_DIBAYAR
                                                && !r.isPaymentExpired())
                        .count();
        long revenue =
                reservations.stream()
                        .filter(r -> r.payment().status() == Payment.Status.LUNAS)
                        .mapToLong(Reservation::total)
                        .sum();

        check(
                ((JLabel) field(dashboard, "lblTotalLapangan"))
                        .getText()
                        .equals(Integer.toString(activeFields)),
                "Active field statistic mismatch");
        check(
                ((JLabel) field(dashboard, "lblReservasiHariIni"))
                        .getText()
                        .equals(Long.toString(todayCount)),
                "Today reservation statistic mismatch");
        check(
                ((JLabel) field(dashboard, "lblMenungguKonfirmasi"))
                        .getText()
                        .equals(Long.toString(pendingCount)),
                "Cash confirmation statistic mismatch");
        check(
                ((JLabel) field(dashboard, "lblPendapatan"))
                        .getText()
                        .equals("Rp " + DisplayFormat.money(revenue)),
                "Paid revenue statistic mismatch");

        LocalDate firstDay = today.minusDays(6);
        Object lineChart = field(dashboard, "reservationChart");
        List<LocalDate> dates = (List<LocalDate>) field(lineChart, "dates");
        List<Integer> counts = (List<Integer>) field(lineChart, "counts");
        check(
                dates.size() == 7
                        && dates.get(0).equals(firstDay)
                        && dates.get(6).equals(today)
                        && counts.size() == 7,
                "Reservation chart does not contain the seven calendar days through today");
        for (int i = 0; i < dates.size(); i++) {
            LocalDate day = dates.get(i);
            int expected =
                    (int)
                            reservations.stream()
                                    .filter(r -> r.date().equals(day))
                                    .count();
            check(counts.get(i) == expected, "Reservation chart count mismatch on " + day);
        }

        java.util.EnumMap<Reservation.Status, Integer> expectedStatuses =
                new java.util.EnumMap<>(Reservation.Status.class);
        for (Reservation.Status status : Reservation.Status.values()) expectedStatuses.put(status, 0);
        reservations.forEach(r -> expectedStatuses.merge(r.displayStatus(), 1, Integer::sum));
        Object statusChart = field(dashboard, "statusChart");
        JPanel legend = (JPanel) field(statusChart, "legend");
        check(
                field(statusChart, "statusCounts").equals(expectedStatuses)
                        && ((int) field(statusChart, "total")) == reservations.size(),
                "Donut status counts or total mismatch");
        for (int i = 0; i < Reservation.Status.values().length; i++) {
            Reservation.Status status = switch (i) {
                case 0 -> Reservation.Status.DIKONFIRMASI;
                case 1 -> Reservation.Status.MENUNGGU_PEMBAYARAN;
                case 2 -> Reservation.Status.SELESAI;
                case 3 -> Reservation.Status.DIBATALKAN;
                case 4 -> Reservation.Status.KEDALUWARSA;
                default -> Reservation.Status.PENGAJUAN_PEMBATALAN;
            };
            int count = expectedStatuses.get(status);
            int percent =
                    reservations.isEmpty()
                            ? 0
                            : (int) Math.round(count * 100.0 / reservations.size());
            JPanel legendRow = (JPanel) legend.getComponent(i * 2);
            JLabel legendValue =
                    (JLabel)
                            ((BorderLayout) legendRow.getLayout())
                                    .getLayoutComponent(BorderLayout.EAST);
            check(
                    legendValue.getText().equals(count + "  (" + percent + "%)"),
                    "Donut legend count or percentage mismatch for " + status);
        }

        List<Reservation> expectedRecent =
                reservations.stream()
                        .sorted(
                                java.util.Comparator.comparing(Reservation::createdAt)
                                        .reversed()
                                        .thenComparing(Reservation::id))
                        .limit(5)
                        .toList();
        List<Reservation> actualRecent = (List<Reservation>) field(dashboard, "recentData");
        JTable table = (JTable) field(dashboard, "reservationTable");
        check(
                actualRecent.equals(expectedRecent) && table.getRowCount() == expectedRecent.size(),
                "Recent reservation table is not ordered by creation time");
    }

    private static Reservation dashboardFixture(
            String id,
            LocalDate date,
            Reservation.Status status,
            PaymentMethod method,
            Payment.Status paymentStatus,
            LocalDateTime createdAt) {
        return new Reservation(
                id,
                "test-customer",
                "Test Customer",
                "test-field",
                "Lapangan Test",
                date,
                LocalTime.of(18, 0),
                LocalTime.of(19, 0),
                100_000,
                status,
                new Payment(method, paymentStatus, paymentStatus == Payment.Status.LUNAS ? createdAt : null),
                createdAt);
    }

    private static void verifyDashboardEdgeCases() throws Exception {
        AdminDashboard dashboard = new AdminDashboard();
        List<SportField> fields =
                List.of(
                        new SportField(
                                "active",
                                "Lapangan Aktif",
                                SportField.SportType.FUTSAL,
                                100_000,
                                LocalTime.of(6, 0),
                                LocalTime.of(23, 0),
                                true,
                                "",
                                ""),
                        new SportField(
                                "inactive",
                                "Lapangan Nonaktif",
                                SportField.SportType.TENNIS,
                                100_000,
                                LocalTime.of(6, 0),
                                LocalTime.of(23, 0),
                                false,
                                "",
                                ""));
        dashboard.setDashboardData(List.of(), List.of());
        assertDashboardData(dashboard, List.of(), List.of());
        check(
                ((JLabel) field(dashboard, "lblTotalLapangan")).getText().equals("0")
                        && ((JLabel) field(dashboard, "lblPendapatan")).getText().equals("Rp 0")
                        && ((JTable) field(dashboard, "reservationTable")).getRowCount() == 0,
                "Empty admin dashboard did not render zero/empty states");
        Object emptyStatus = field(dashboard, "statusChart");
        check(
                ((int) field(emptyStatus, "total")) == 0
                        && ((java.util.Map<?, ?>) field(emptyStatus, "statusCounts"))
                                .values().stream()
                                .allMatch(value -> ((Integer) value) == 0),
                "Empty status donut did not safely represent zero categories");

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> rows =
                List.of(
                        dashboardFixture(
                                "today-paid",
                                today,
                                Reservation.Status.DIKONFIRMASI,
                                PaymentMethod.TRANSFER,
                                Payment.Status.LUNAS,
                                now),
                        dashboardFixture(
                                "cash-pending",
                                today.plusDays(1),
                                Reservation.Status.MENUNGGU_PEMBAYARAN,
                                PaymentMethod.TUNAI,
                                Payment.Status.BELUM_DIBAYAR,
                                now),
                        dashboardFixture(
                                "expired",
                                today.plusDays(2),
                                Reservation.Status.MENUNGGU_PEMBAYARAN,
                                PaymentMethod.TUNAI,
                                Payment.Status.BELUM_DIBAYAR,
                                now.minusHours(1)),
                        dashboardFixture(
                                "cancelled",
                                today.plusDays(2),
                                Reservation.Status.DIBATALKAN,
                                PaymentMethod.TRANSFER,
                                Payment.Status.DIBATALKAN,
                                now.minusDays(1)),
                        dashboardFixture(
                                "completed",
                                today.minusDays(1),
                                Reservation.Status.SELESAI,
                                PaymentMethod.TRANSFER,
                                Payment.Status.LUNAS,
                                now.minusDays(2)));
        dashboard.setDashboardData(fields, rows);
        assertDashboardData(dashboard, fields, rows);
        check(
                ((JLabel) field(dashboard, "lblReservasiHariIni")).getText().equals("1")
                        && ((JLabel) field(dashboard, "lblMenungguKonfirmasi"))
                                .getText()
                                .equals("1")
                        && ((JLabel) field(dashboard, "lblPendapatan"))
                                .getText()
                                .equals("Rp 200.000"),
                "Dashboard edge-case aggregates mismatch");

        LocalDate customStart = today.minusDays(3);
        LocalDate customEnd = today.plusDays(3);
        Method setDateRange =
                AdminDashboard.class.getDeclaredMethod(
                        "setReservationDateRange", LocalDate.class, LocalDate.class);
        setDateRange.setAccessible(true);
        setDateRange.invoke(dashboard, customStart, customEnd);
        Object reservationChart = field(dashboard, "reservationChart");
        List<LocalDate> customDates = (List<LocalDate>) field(reservationChart, "dates");
        List<Integer> customCounts = (List<Integer>) field(reservationChart, "counts");
        check(
                customDates.size() == 7
                        && customDates.get(0).equals(customStart)
                        && customDates.get(6).equals(customEnd)
                        && customCounts.equals(List.of(0, 0, 1, 1, 1, 2, 0)),
                "Custom daily range omitted inclusive boundaries or empty dates");
        check(
                ((JLabel) field(dashboard, "lblReservasiHariIni")).getText().equals("1")
                        && ((int) field(field(dashboard, "statusChart"), "total")) == rows.size(),
                "Custom chart range changed dashboard-wide statistics");

        LocalDate monthlyStart = LocalDate.of(2025, 1, 15);
        LocalDate monthlyEnd = LocalDate.of(2025, 5, 10);
        setDateRange.invoke(dashboard, monthlyStart, monthlyEnd);
        List<LocalDate> monthlyDates = (List<LocalDate>) field(reservationChart, "dates");
        List<Integer> monthlyCounts = (List<Integer>) field(reservationChart, "counts");
        check(
                monthlyDates.equals(
                                List.of(
                                        LocalDate.of(2025, 1, 1),
                                        LocalDate.of(2025, 2, 1),
                                        LocalDate.of(2025, 3, 1),
                                        LocalDate.of(2025, 4, 1),
                                        LocalDate.of(2025, 5, 1)))
                        && monthlyCounts.equals(List.of(0, 0, 0, 0, 0)),
                "Long custom range was not grouped monthly with zero-value buckets");

        try {
            setDateRange.invoke(dashboard, today.plusDays(1), today);
            throw new AssertionError("Reversed custom date range was accepted");
        } catch (InvocationTargetException error) {
            check(
                    error.getCause() instanceof IllegalArgumentException,
                    "Invalid custom date range failed with an unexpected error");
        }

        call(dashboard, "resetReservationDateRange");
        List<LocalDate> resetDates = (List<LocalDate>) field(reservationChart, "dates");
        check(
                resetDates.size() == 7
                        && resetDates.get(0).equals(today.minusDays(6))
                        && resetDates.get(6).equals(today),
                "Resetting the chart range did not restore the last seven days");
    }

    private static int countReservationCards(JPanel panel) {
        int count = 0;
        for (Component component : panel.getComponents()) {
            if (component instanceof CardPanel) count++;
        }
        return count;
    }

    private static String historyStatusLabel(Reservation.Status status) {
        return switch (status) {
            case MENUNGGU_PEMBAYARAN -> "Menunggu Pembayaran";
            case DIKONFIRMASI -> "Dikonfirmasi";
            case SELESAI -> "Selesai";
            case DIBATALKAN -> "Dibatalkan";
            case KEDALUWARSA -> "Kedaluwarsa";
            case PENGAJUAN_PEMBATALAN -> "Pengajuan pembatalan";
        };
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
            Database db = TestDatabases.create(path);
            db.initialize();
            AuthService auth = new AuthService(db);
            auth.createInitialAdmin();
            auth.register(
                    "Student", "student@example.com", "081234567890", "secret123", "secret123");
            auth.register("Other", "other@example.com", "081234567891", "secret123", "secret123");
            new FieldService(db).seedFields();
            FlatLightLaf.setup();
            ui(BaselineSmokeTest::verifyDashboardEdgeCases);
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
                                                if (allowDashboardDetailDialog) {
                                                    JOptionPane pane =
                                                            findOptionPane((Container) window);
                                                    observedDialogTitle =
                                                            ((java.awt.Dialog) window).getTitle();
                                                    observedDialogMessage =
                                                            pane == null
                                                                    ? ""
                                                                    : String.valueOf(
                                                                            pane.getMessage());
                                                    allowDashboardDetailDialog = false;
                                                } else if (allowLogoutConfirmation) {
                                                    JOptionPane pane =
                                                            findOptionPane((Container) window);
                                                    if (pane != null) {
                                                        pane.setValue(JOptionPane.YES_OPTION);
                                                        allowLogoutConfirmation = false;
                                                    }
                                                } else if (allowProfileDialog) {
                                                    allowProfileDialog = false;
                                                } else {
                                                    asynchronousFailure.set(
                                                            new AssertionError(
                                                                    "Unexpected dialog: "
                                                                            + ((java.awt.Dialog)
                                                                                            window)
                                                                                    .getTitle()));
                                                }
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
                List<SportField> loadedFields = (List<SportField>) field(frame, "fieldData");
                String futsalId = loadedFields.stream()
                        .filter(f -> f.type().equals(SportField.SportType.FUTSAL))
                        .map(SportField::id)
                        .findFirst()
                        .orElseThrow();
                ((Consumer<String>) field(field(frame, "fieldListPanel"), "onFieldSelected"))
                        .accept(futsalId);
                check(
                        ((JPanel) field(frame, "fieldDetailPanel")).isVisible(),
                        "Detail callback lost");
                JPanel detailPanel = (JPanel) field(frame, "fieldDetailPanel");
                JPanel recommendations = (JPanel) field(detailPanel, "recommendationCards");
                check(recommendations.getComponentCount() == 3, "Expected three recommendations");
                JPanel firstRecommendation = (JPanel) recommendations.getComponent(0);
                JButton openRecommendation =
                        (JButton)
                                ((BorderLayout) firstRecommendation.getLayout())
                                        .getLayoutComponent(BorderLayout.EAST);
                openRecommendation.doClick();
                check(
                        !((SportField) field(detailPanel, "field")).id().equals(futsalId),
                        "Recommendation did not open its field detail");
                ((Consumer<String>) field(field(frame, "fieldListPanel"), "onFieldSelected"))
                        .accept(futsalId);
                saveScreenshotAtSize("03b-customer-detail.png", 1366, 768);
                SlotSelectionPanel slots = (SlotSelectionPanel) field(frame, "slotSelectionPanel");
                slots.setSelectedDate(LocalDate.now().plusDays(1));
                JButton bookButton = findButton(detailPanel, "Pesan Lapangan");
                check(bookButton != null, "Reservation button missing from detail page");
                bookButton.doClick();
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
                Object form = field(frame, "reservationFormPanel");
                check(
                        ((JLabel) field(form, "detailFieldNameLabel"))
                                .getText()
                                .equals("Lapangan Futsal B"),
                        "Reservation detail field name missing");
                check(
                        ((JLabel) field(form, "summaryFieldNameLabel"))
                                .getText()
                                .equals("Lapangan Futsal B"),
                        "Reservation summary field name missing");
                check(
                        ((JLabel) field(form, "detailTotalLabel"))
                                .getText()
                                .equals(((JLabel) field(form, "summaryTotalLabel")).getText()),
                        "Reservation totals differ between cards");
                saveScreenshot("03d-customer-booking-form.png");
                ((JRadioButton) field(form, "transferRadio")).doClick();
                ((Runnable) field(form, "onConfirm")).run();
            });
            idle();
            User student = auth.login("student@example.com", "secret123");
            check(new BookingService(db).list(student).size() == 1, "Booking not stored");
            new BookingService(db).verifyPayment(auth.login("admin@sportfield.com", "admin123"),
                    new BookingService(db).list(student).get(0).id(), true, "Transfer test diterima");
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
                HistoryPanel history = (HistoryPanel) field(frame, "historyPanel");
                showPage("C_HISTORY");
                @SuppressWarnings("unchecked")
                List<Reservation> historyRows =
                        (List<Reservation>) field(frame, "reservationData");
                JPanel stats = (JPanel) field(history, "statsPanel");
                check(stats.getComponentCount() == 4, "History summary cards missing");
                JPanel totalCard = (JPanel) stats.getComponent(0);
                check(
                        ((JLabel) totalCard.getComponent(2)).getText()
                                .equals(Integer.toString(historyRows.size())),
                        "History total is not based on the loaded customer reservations");

                @SuppressWarnings("unchecked")
                JComboBox<String> statusFilter =
                        (JComboBox<String>) field(history, "filterCombo");
                JTextField search = (JTextField) field(history, "searchField");
                JPanel cards = (JPanel) field(history, "listPanel");
                check(statusFilter.getItemCount() == 7, "History status options are incomplete");
                Reservation cancellationRequest =
                        dashboardFixture(
                                "history-cancellation-request",
                                LocalDate.now().plusDays(2),
                                Reservation.Status.PENGAJUAN_PEMBATALAN,
                                PaymentMethod.TRANSFER,
                                Payment.Status.LUNAS,
                                LocalDateTime.now());
                history.setReservations(List.of(cancellationRequest));
                check(
                        countReservationCards(cards) == 1
                                && findLabel(cards, "Pengajuan pembatalan") != null,
                        "Cancellation request did not render in reservation history");
                statusFilter.setSelectedItem("Pengajuan pembatalan");
                check(
                        countReservationCards(cards) == 1,
                        "Cancellation-request history filter did not match its status");
                history.setReservations(historyRows);
                statusFilter.setSelectedItem("Semua Status");
                Reservation first = historyRows.get(0);
                statusFilter.setSelectedItem(historyStatusLabel(first.displayStatus()));
                search.setText(first.fieldName());
                check(
                        countReservationCards(cards) > 0,
                        "Combined history status and field search returned no matching booking");
                search.setText("Lapangan yang tidak ada");
                check(
                        ((JPanel) field(history, "emptyCard")).isVisible(),
                        "History no-results state was not displayed");
                search.setText("");
                statusFilter.setSelectedItem("Semua Status");

                saveScreenshotAtSize("04-customer-history.png", 1366, 768);
                history.setReservations(List.of());
                frame.validate();
                saveScreenshotAtSize("04b-customer-history-empty.png", 1366, 768);
                ((JButton) field(history, "emptyAction")).doClick();
                check(
                        ((JPanel) field(frame, "fieldListPanel")).isVisible(),
                        "Empty history CTA did not open the field catalog");
                showPage("C_HISTORY");
                history.setReservations(historyRows);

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
                check(
                        ((JLabel) field(profile, "emailValue"))
                                .getText()
                                .equals("student@example.com")
                                && ((JLabel) field(profile, "roleValue"))
                                        .getText()
                                        .equals("Pelanggan")
                                && ((JLabel) field(profile, "avatar")).getText().equals("S"),
                        "Profile identity details were not populated");
                showPage("C_PROFILE");
                saveScreenshotAtSize("06-customer-profile.png", 1366, 768);

                JPasswordField oldPassword =
                        (JPasswordField) field(profile, "oldPasswordField");
                char hiddenEcho = oldPassword.getEchoChar();
                oldPassword.dispatchEvent(
                        new MouseEvent(
                                oldPassword,
                                MouseEvent.MOUSE_CLICKED,
                                System.currentTimeMillis(),
                                0,
                                oldPassword.getWidth() - 10,
                                oldPassword.getHeight() / 2,
                                1,
                                false));
                check(oldPassword.getEchoChar() == 0, "Password visibility toggle did not reveal");
                oldPassword.dispatchEvent(
                        new MouseEvent(
                                oldPassword,
                                MouseEvent.MOUSE_CLICKED,
                                System.currentTimeMillis(),
                                0,
                                oldPassword.getWidth() - 10,
                                oldPassword.getHeight() / 2,
                                1,
                                false));
                check(
                        oldPassword.getEchoChar() == hiddenEcho,
                        "Password visibility toggle did not hide");

                ((JTextField) field(profile, "nameField")).setText("Student Baru");
                ((JTextField) field(profile, "phoneField")).setText("081234567892");
                allowProfileDialog = true;
                check(
                        findButton((Container) profile, "Simpan Perubahan") != null,
                        "Profile save button missing");
                findButton((Container) profile, "Simpan Perubahan").doClick();
            });
            idle();
            waitForProfileDialog();
            ui(() -> {
                Object profile = field(frame, "profilePanel");
                check(
                        ((User) field(frame, "currentUser")).name().equals("Student Baru")
                                && ((JLabel) field(profile, "avatar"))
                                        .getText()
                                        .equals("SB"),
                        "Profile save did not update the current identity and avatar");
                check(
                        ((JLabel)
                                                field(
                                                        field(frame, "customerDashboard"),
                                                        "greetingLabel"))
                                        .getText()
                                        .equals("Halo, Student Baru")
                                && findLabel((Container) field(frame, "sidebar"), "Student Baru")
                                        != null,
                        "Profile save did not update dashboard and sidebar identity");

                ((JPasswordField) field(profile, "oldPasswordField")).setText("secret123");
                ((JPasswordField) field(profile, "newPasswordField")).setText("profilePass");
                ((JPasswordField) field(profile, "confirmPasswordField"))
                        .setText("profilePass");
                allowProfileDialog = true;
                check(
                        findButton((Container) profile, "Ubah Password") != null,
                        "Password update button missing");
                findButton((Container) profile, "Ubah Password").doClick();
            });
            idle();
            waitForProfileDialog();
            ui(() -> {
                Object profile = field(frame, "profilePanel");
                check(
                        ((JPasswordField) field(profile, "oldPasswordField")).getPassword().length
                                        == 0
                                && ((JPasswordField) field(profile, "newPasswordField"))
                                                .getPassword()
                                                .length
                                        == 0
                                && ((JPasswordField) field(profile, "confirmPasswordField"))
                                                .getPassword()
                                                .length
                                        == 0,
                        "Password fields were not cleared after a successful update");
            });
            User updatedStudent = auth.login("student@example.com", "profilePass");
            boolean oldPasswordRejected = false;
            try {
                auth.login("student@example.com", "secret123");
            } catch (IllegalArgumentException expected) {
                oldPasswordRejected = true;
            }
            check(oldPasswordRejected, "Old password still works after UI password update");
            auth.changePassword(updatedStudent, "profilePass", "secret123", "secret123");
            check(
                    auth.login("other@example.com", "secret123").name().equals("Other"),
                    "Profile/password changes affected another customer's account");
            String cancelId =
                    studentReservations.stream()
                            .filter(r -> r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN)
                            .findFirst()
                            .orElseThrow()
                            .id();
            new BookingService(db).cancel(student, cancelId);
            new BookingService(db).approveCancellation(auth.login("admin@sportfield.com", "admin123"),cancelId);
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
            String[] expectedDetailId = {null};
            long[] revenueBeforeConfirmation = {0};
            long[] pendingBeforeConfirmation = {0};
            long[] confirmedCashTotal = {0};
            ui(() -> {
                AdminDashboard dashboard = (AdminDashboard) field(frame, "adminDashboard");
                check(
                        dashboard.isShowing(),
                        "Admin dashboard not displayed");
                List<SportField> dashboardFields =
                        (List<SportField>) field(frame, "fieldData");
                List<Reservation> dashboardRows =
                        (List<Reservation>) field(frame, "reservationData");
                assertDashboardData(dashboard, dashboardFields, dashboardRows);
                revenueBeforeConfirmation[0] =
                        dashboardRows.stream()
                                .filter(r -> r.payment().status() == Payment.Status.LUNAS)
                                .mapToLong(Reservation::total)
                                .sum();
                pendingBeforeConfirmation[0] =
                        dashboardRows.stream()
                                .filter(
                                        r ->
                                                r.status()
                                                        == Reservation.Status.MENUNGGU_PEMBAYARAN
                                                        && r.payment().method() == PaymentMethod.TUNAI
                                                        && r.payment().status()
                                                                == Payment.Status.BELUM_DIBAYAR
                                                        && !r.isPaymentExpired())
                                .count();
                confirmedCashTotal[0] =
                        dashboardRows.stream()
                                .filter(r -> r.id().equals(pendingCashId))
                                .mapToLong(Reservation::total)
                                .findFirst()
                                .orElseThrow();
                saveScreenshotAtSize("07-admin-dashboard.png", 1366, 768);
                dashboard.setDashboardData(List.of(), List.of());
                saveScreenshotAtSize("07-admin-dashboard-empty.png", 1366, 768);
                dashboard.setDashboardData(dashboardFields, dashboardRows);
                assertDashboardData(dashboard, dashboardFields, dashboardRows);

                JTable dashboardTable = (JTable) field(dashboard, "reservationTable");
                check(dashboardTable.getRowCount() > 0, "Recent dashboard table is empty");
                dashboardTable.getRowSorter().toggleSortOrder(0);
                int detailViewRow = dashboardTable.getRowCount() - 1;
                int detailModelRow = dashboardTable.convertRowIndexToModel(detailViewRow);
                List<Reservation> recent =
                        (List<Reservation>) field(dashboard, "recentData");
                expectedDetailId[0] = recent.get(detailModelRow).id();
                check(
                        dashboardTable.editCellAt(detailViewRow, 5),
                        "Could not activate detail action after sorting");
                JButton detailButton =
                        findButton(
                                (Container) dashboardTable.getEditorComponent(), "Detail");
                check(detailButton != null, "Detail button editor is missing");
                allowDashboardDetailDialog = true;
                detailButton.doClick();

                Object adminReservations = field(frame, "adminReservationPanel");
                var resTable = (JTable) field(adminReservations, "table");
                List<Reservation> adminPageRows =
                        (List<Reservation>) field(adminReservations, "pageRows");
                int targetRow = -1;
                for (int r = 0; r < resTable.getRowCount(); r++) {
                    int modelRow = resTable.convertRowIndexToModel(r);
                    if (pendingCashId.equals(adminPageRows.get(modelRow).id())) {
                        targetRow = r;
                        break;
                    }
                }
                check(targetRow >= 0, "Pending cash reservation not shown in admin table");
                resTable.setRowSelectionInterval(targetRow, targetRow);
                check(
                        ((JButton) field(adminReservations, "confirmButton")).isEnabled(),
                        "Confirm cash button not enabled for TUNAI/MENUNGGU_PEMBAYARAN");
            });
            waitForDashboardDetailDialog();
            check(
                           "Detail Reservasi".equals(observedDialogTitle)
                                   && observedDialogMessage.contains(expectedDetailId[0]),
                           "Sorted Detail action opened the wrong reservation");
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
                AdminDashboard dashboard = (AdminDashboard) field(frame, "adminDashboard");
                List<SportField> fields =
                        (List<SportField>) field(frame, "fieldData");
                List<Reservation> reservations =
                        (List<Reservation>) field(frame, "reservationData");
                assertDashboardData(dashboard, fields, reservations);
                check(
                        ((JLabel) field(dashboard, "lblPendapatan"))
                                .getText()
                                .equals(
                                        "Rp "
                                                + DisplayFormat.money(
                                                        revenueBeforeConfirmation[0]
                                                                + confirmedCashTotal[0]))
                                && ((JLabel) field(dashboard, "lblMenungguKonfirmasi"))
                                        .getText()
                                        .equals(
                                                Long.toString(
                                                        pendingBeforeConfirmation[0] - 1)),
                        "Confirmation did not refresh dashboard revenue and pending totals");
            });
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
                saveScreenshotAtSize("08-admin-reservations.png", 1366, 768);
                showPage("A_REPORT");
                saveScreenshotAtSize("09-admin-report.png", 1366, 768);
                showPage("A_FIELDS");
                saveScreenshot("10-admin-fields.png");
            });
            String[] firstRowFieldIdHolder = {null};
            ui(() -> {
                JTable manageTable = (JTable) field(field(frame, "manageFieldPanel"), "table");
                firstRowFieldIdHolder[0] = manageTable.getValueAt(0, 6).toString();
            });
            for (int attempt = 0; attempt < 3; attempt++) {
                int currentAttempt = attempt + 1;
                ui(() -> {
                    JTable manageTable = (JTable) field(field(frame, "manageFieldPanel"), "table");
                    check(
                            firstRowFieldIdHolder[0].equals(manageTable.getValueAt(0, 6).toString()),
                            "Field ID in action column corrupted before attempt " + currentAttempt);
                    check(
                            manageTable.editCellAt(0, 6),
                            "Edit action cell did not activate on attempt " + currentAttempt);
                    Container editorPanel = (Container) manageTable.getEditorComponent();
                    JLabel editLbl = null;
                    for (Component comp : editorPanel.getComponents()) {
                        if (comp instanceof JLabel lbl && "Edit".equals(lbl.getText())) {
                            editLbl = lbl;
                            break;
                        }
                    }
                    check(editLbl != null, "Edit label missing in action cell");
                    editLbl.dispatchEvent(
                            new java.awt.event.MouseEvent(
                                    editLbl,
                                    java.awt.event.MouseEvent.MOUSE_CLICKED,
                                    System.currentTimeMillis(),
                                    0,
                                    5,
                                    5,
                                    1,
                                    false));
                });
                ui(() -> {
                    Object add = field(frame, "addFieldPanel");
                    check(
                            ((JPanel) add).isVisible()
                                    && firstRowFieldIdHolder[0].equals(field(add, "editingId")),
                            "Repeated Edit click failed to open row 0 on attempt " + currentAttempt);
                    Object preview = field(add, "photoPreview");
                    check(
                            field(preview, "source") != null,
                            "Edit field photo preview was empty on attempt " + currentAttempt);
                    ((Runnable) field(add, "onCancel")).run();
                    JTable manageTable = (JTable) field(field(frame, "manageFieldPanel"), "table");
                    check(
                            ((JPanel) field(frame, "manageFieldPanel")).isVisible()
                                    && !manageTable.isEditing()
                                    && firstRowFieldIdHolder[0].equals(manageTable.getValueAt(0, 6).toString()),
                            "Returning from Edit left stale editing state on attempt " + currentAttempt);
                });
            }
            ui(() -> {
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
            check(new FieldService(db).list().size() == 9, "Admin field save not stored");
            ui(() -> {
                JButton dashboardNavigation =
                        findButton((Container) field(frame, "sidebar"), "Dashboard");
                check(dashboardNavigation != null, "Admin Dashboard navigation is missing");
                dashboardNavigation.doClick();
            });
            idle();
            ui(() -> {
                AdminDashboard dashboard = (AdminDashboard) field(frame, "adminDashboard");
                assertDashboardData(
                        dashboard,
                        (List<SportField>) field(frame, "fieldData"),
                        (List<Reservation>) field(frame, "reservationData"));
                check(
                        ((JLabel) field(dashboard, "lblTotalLapangan")).getText().equals("9"),
                        "Dashboard field total did not refresh after adding a field");
            });
            String[] adminPages = {
                "adminDashboard",
                "manageFieldPanel",
                "manageSchedulePanel",
                "adminReservationPanel",
                "reportPanel"
            };
            for (int index = 0; index < adminPages.length; index++) {
                int selected = index;
                ui(() -> {
                    List<JButton> navigation =
                            (List<JButton>) field(field(frame, "sidebar"), "items");
                    navigation.get(selected).doClick();
                });
                idle();
                ui(() ->
                        check(
                                ((JPanel) field(frame, adminPages[selected])).isShowing(),
                                "Admin sidebar navigation failed at index " + selected));
            }
            ui(() -> {
                check(
                        ((java.util.List<?>) field(field(frame, "fieldListPanel"), "currentFields"))
                                        .size()
                                == 9,
                        "Customer list not synchronized");
                Object schedule = field(frame, "manageSchedulePanel");
                ((JComboBox<?>) field(schedule, "fieldCombo")).setSelectedIndex(0);
                ((com.sportfield.ui.admin.ManageSchedulePanel)schedule).setSchedule("06:00","22:00");
                ((Runnable) field(schedule, "onSave")).run();
            });
            idle();
            check(
                    new FieldService(db).schedule(new FieldService(db).list().get(0).id()).get(0).opening().equals(LocalTime.of(6, 0)),
                    "Schedule save failed");
            ui(() -> {
                showPage("A_SCHEDULE");
                saveScreenshot("11-admin-schedule.png");
                JButton logout = findButton((Container) field(frame, "sidebar"), "Keluar");
                check(logout != null, "Admin logout button missing");
                allowLogoutConfirmation = true;
                logout.doClick();
            });
            waitForLogoutConfirmation();
            ui(() -> {
                check(
                        field(frame, "currentUser") == null
                                && ((JPanel) field(frame, "loginPanel")).isShowing(),
                        "Admin logout did not return to login");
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
