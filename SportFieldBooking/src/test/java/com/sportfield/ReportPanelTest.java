package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.model.Payment;
import com.sportfield.model.PaymentMethod;
import com.sportfield.model.Reservation;
import com.sportfield.ui.admin.ReportPanel;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

/** Regression checks for report filtering, aggregation, range selection, and CSV export. */
public final class ReportPanelTest {
    private static int checks;

    private ReportPanelTest() {}

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static List<Reservation> reservations() {
        LocalDate today = LocalDate.now();
        LocalDateTime created = LocalDateTime.now().minusMinutes(1);
        return List.of(
                reservation(
                        "REPORT-001",
                        "Pelanggan A",
                        "Lapangan A",
                        today.minusDays(2),
                        Reservation.Status.SELESAI,
                        Payment.Status.LUNAS,
                        100_000,
                        created.minusMinutes(4)),
                reservation(
                        "REPORT-002",
                        "=SUM(1,1)",
                        "Lapangan A",
                        today,
                        Reservation.Status.DIKONFIRMASI,
                        Payment.Status.LUNAS,
                        200_000,
                        created.minusMinutes(3)),
                reservation(
                        "REPORT-003",
                        "Pelanggan C",
                        "Lapangan B",
                        today.minusDays(2),
                        Reservation.Status.DIBATALKAN,
                        Payment.Status.DIBATALKAN,
                        500_000,
                        created.minusMinutes(2)),
                reservation(
                        "REPORT-004",
                        "Pelanggan D",
                        "Lapangan B",
                        today.plusDays(3),
                        Reservation.Status.MENUNGGU_PEMBAYARAN,
                        Payment.Status.BELUM_DIBAYAR,
                        120_000,
                        created.minusMinutes(1)),
                reservation(
                        "REPORT-005",
                        "Pelanggan E",
                        "Lapangan B",
                        today.minusDays(1),
                        Reservation.Status.DIKONFIRMASI,
                        Payment.Status.LUNAS,
                        140_000,
                        created));
    }

    private static Reservation reservation(
            String id,
            String customer,
            String field,
            LocalDate date,
            Reservation.Status status,
            Payment.Status paymentStatus,
            long total,
            LocalDateTime createdAt) {
        PaymentMethod method =
                paymentStatus == Payment.Status.BELUM_DIBAYAR
                                || paymentStatus == Payment.Status.DIBATALKAN
                        ? PaymentMethod.TUNAI
                        : PaymentMethod.TRANSFER;
        return new Reservation(
                id,
                "customer",
                customer,
                field.toLowerCase().replace(' ', '-'),
                field,
                date,
                LocalTime.of(18, 0),
                LocalTime.of(20, 0),
                total / 2,
                status,
                new Payment(
                        method,
                        paymentStatus,
                        paymentStatus == Payment.Status.LUNAS ? createdAt : null),
                createdAt);
    }

    public static void main(String[] args) throws Exception {
        FlatLightLaf.setup();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(
                () -> {
                    try {
                        verifyFilteringAndAggregation();
                    } catch (Throwable error) {
                        failure.set(error);
                    }
                });
        if (failure.get() != null) {
            throw new AssertionError("Report panel regression", failure.get());
        }
        verifyExport();
        System.out.println("PASS: " + checks + " report panel checks");
    }

    @SuppressWarnings("unchecked")
    private static void verifyFilteringAndAggregation() throws Exception {
        ReportPanel panel = new ReportPanel();
        panel.setReportData(reservations());

        JComboBox<?> status = (JComboBox<?>) field(panel, "statusFilter");
        JComboBox<?> period = (JComboBox<?>) field(panel, "periodeFilter");
        DefaultTableModel table = (DefaultTableModel) field(panel, "tableModel");
        JTable tableView = (JTable) field(panel, "table");
        List<?> revenueEntries =
                (List<?>) field(field(field(panel, "chartsPanel"), "revenueChart"), "entries");
        List<?> countEntries =
                (List<?>) field(field(field(panel, "chartsPanel"), "countChart"), "entries");
        List<?> fieldEntries =
                (List<?>) field(field(field(panel, "chartsPanel"), "topFieldChart"), "entries");

        check(table.getRowCount() == 5, "All-time report did not include every reservation");
        check("0,8".equals(((javax.swing.JLabel) field(panel, "avgPerHari")).getText()),
                "Average was not divided by all six calendar days");
        check(
                "Rp 440.000".equals(((javax.swing.JLabel) field(panel, "totalPendapatan")).getText()),
                "Revenue included unpaid or cancelled reservations");
        check(tableView.getRowCount() == 5, "Report table and filtered data are inconsistent");
        check(revenueEntries.size() == 6, "Daily chart omitted dates with no reservations");
        check(
                sumValues(countEntries) == 4,
                "Non-cancelled reservation chart did not exclude cancelled bookings");
        check(
                fieldEntries.size() == 2
                        && "Lapangan A".equals(field(fieldEntries.get(0), "label"))
                        && (long) field(fieldEntries.get(0), "value") == 2,
                "Popular-field aggregation or tie ordering is inaccurate");
        check(
                (long) field(revenueEntries.get(3), "value") == 0
                        && (long) field(revenueEntries.get(4), "value") == 0,
                "Daily revenue chart did not retain zero-value dates");

        com.sportfield.ui.admin.StatisticsChartPanel charts =
                (com.sportfield.ui.admin.StatisticsChartPanel) field(panel, "chartsPanel");
        LocalDate today = LocalDate.now();
        List<Reservation> weeklyRows =
                List.of(
                        reservation(
                                "WEEK-001",
                                "A",
                                "Lapangan A",
                                today.minusDays(29),
                                Reservation.Status.SELESAI,
                                Payment.Status.LUNAS,
                                80_000,
                                LocalDateTime.now()),
                        reservation(
                                "WEEK-002",
                                "B",
                                "Lapangan B",
                                today,
                                Reservation.Status.SELESAI,
                                Payment.Status.LUNAS,
                                90_000,
                                LocalDateTime.now()));
        charts.setData(weeklyRows, today.minusDays(29), today);
        List<?> weeklyEntries =
                (List<?>) field(field(charts, "countChart"), "entries");
        check(weeklyEntries.size() == 5, "Thirty-day report was not grouped into weekly buckets");
        check(
                sumValues(weeklyEntries) == 2
                        && (long) field(weeklyEntries.get(2), "value") == 0,
                "Weekly chart omitted zero-valued buckets or miscounted reservations");

        List<Reservation> monthlyRows =
                List.of(
                        reservation(
                                "MONTH-001",
                                "A",
                                "Lapangan A",
                                today.minusDays(99),
                                Reservation.Status.SELESAI,
                                Payment.Status.LUNAS,
                                80_000,
                                LocalDateTime.now()),
                        weeklyRows.get(1));
        charts.setData(monthlyRows, today.minusDays(99), today);
        List<?> monthlyEntries =
                (List<?>) field(field(charts, "revenueChart"), "entries");
        check(
                monthlyEntries.size() >= 4
                        && sumValues(monthlyEntries) == 170_000
                        && field(monthlyEntries.get(0), "label").toString().contains("202"),
                "Long report was not grouped into calendar months with actual income");

        status.setSelectedIndex(4);
        check(table.getRowCount() == 1, "Status filter did not update the table");
        check(
                "Rp 0".equals(((javax.swing.JLabel) field(panel, "totalPendapatan")).getText()),
                "Status filter did not update revenue");
        status.setSelectedIndex(0);

        period.setSelectedIndex(1);
        check(table.getRowCount() == 1, "Today period did not filter by playing date");
        check(
                "Rp 200.000".equals(((javax.swing.JLabel) field(panel, "totalPendapatan")).getText()),
                "Today period revenue is inaccurate");
        period.setSelectedIndex(2);
        check(table.getRowCount() == 4, "Seven-day period included future reservations");
        check(
                "0,6".equals(((javax.swing.JLabel) field(panel, "avgPerHari")).getText()),
                "Seven-day average did not use all calendar days");

        Timer rangeTimer = new Timer(40, event -> setRangeDialog(event, LocalDate.now().minusDays(1), LocalDate.now()));
        rangeTimer.start();
        period.setSelectedIndex(5);
        check(table.getRowCount() == 2, "Inclusive custom date range returned wrong reservations");
        check(rangeTimer.isRunning() == false, "Custom date range dialog did not complete");
        status.setSelectedIndex(4);
        check(table.getRowCount() == 0, "Status and custom date filters were not combined");

        status.setSelectedIndex(0);
        period.setSelectedIndex(0);
        List<Reservation> empty = List.of();
        panel.setReportData(empty);
        check(table.getRowCount() == 0, "Empty report retained stale table rows");
        check(
                ((List<?>) field(field(field(panel, "chartsPanel"), "countChart"), "entries"))
                        .isEmpty(),
                "Empty report did not clear chart entries");
    }

    private static void setRangeDialog(ActionEvent event, LocalDate from, LocalDate to) {
        for (Window window : Window.getWindows()) {
            if (!(window instanceof JDialog dialog) || !dialog.isVisible()) continue;
            List<JSpinner> spinners = new ArrayList<>();
            findSpinners(dialog, spinners);
            JOptionPane pane = findOptionPane(dialog);
            if (pane == null || spinners.size() != 2) continue;
            spinners.get(0).setValue(date(from));
            spinners.get(1).setValue(date(to));
            pane.setValue(JOptionPane.OK_OPTION);
            ((Timer) event.getSource()).stop();
            return;
        }
    }

    private static Date date(LocalDate value) {
        return Date.from(value.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static void verifyExport() throws Exception {
        Path directory = Files.createTempDirectory("sportfield-report-test");
        Path csv = directory.resolve("filtered.csv");
        ReportPanel panel = new ReportPanel();
        JFrame frame = new JFrame("Report export test");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(panel);
        frame.setSize(950, 620);
        SwingUtilities.invokeAndWait(
                () -> {
                    panel.setReportData(reservations());
                    frame.setVisible(true);
                });
        AtomicBoolean choseFile = new AtomicBoolean();
        AtomicBoolean closedMessage = new AtomicBoolean();
        AtomicReference<Throwable> dialogFailure = new AtomicReference<>();
        JComboBox<?> period = (JComboBox<?>) field(panel, "periodeFilter");
        SwingUtilities.invokeAndWait(() -> period.setSelectedIndex(1));
        Timer dialogTimer =
                new Timer(
                        40,
                        event -> {
                            try {
                                for (Window window : Window.getWindows()) {
                                    if (!(window instanceof JDialog dialog) || !dialog.isVisible()) {
                                        continue;
                                    }
                                    JFileChooser chooser = findChooser(dialog);
                                    if (chooser != null && !choseFile.get()) {
                                        chooser.setSelectedFile(csv.toFile());
                                        chooser.approveSelection();
                                        choseFile.set(true);
                                        return;
                                    }
                                    JOptionPane pane = findOptionPane(dialog);
                                    if (pane != null && choseFile.get()) {
                                        pane.setValue(JOptionPane.OK_OPTION);
                                        closedMessage.set(true);
                                        ((Timer) event.getSource()).stop();
                                        return;
                                    }
                                }
                            } catch (Throwable error) {
                                dialogFailure.set(error);
                                ((Timer) event.getSource()).stop();
                            }
                        });
        SwingUtilities.invokeAndWait(
                () -> {
                    dialogTimer.start();
                    JButton export = findButton(panel, "Ekspor CSV");
                    if (export == null) throw new AssertionError("CSV export button missing");
                    export.doClick();
                });
        long deadline = System.nanoTime() + 8_000_000_000L;
        while (!closedMessage.get()
                && dialogFailure.get() == null
                && System.nanoTime() < deadline) {
            Thread.sleep(25);
        }
        SwingUtilities.invokeAndWait(
                () -> {
                    dialogTimer.stop();
                    for (Window window : Window.getWindows()) {
                        if (window instanceof JDialog dialog && dialog.isVisible()) {
                            dialog.dispose();
                        }
                    }
                    frame.dispose();
                });
        if (dialogFailure.get() != null) throw new AssertionError("CSV dialog failed", dialogFailure.get());
        check(
                choseFile.get() && closedMessage.get(),
                "CSV export flow did not finish its dialogs (file=" + choseFile.get()
                        + ", message=" + closedMessage.get() + ")");
        check(Files.exists(csv), "CSV export did not create its selected file");
        String content = Files.readString(csv);
        check(content.startsWith("ID,Pelanggan,Lapangan,Tanggal,Mulai,Selesai,Total,Status,Pembayaran\n"),
                "CSV headers are missing or changed");
        check(content.contains("'=SUM(1,1)"), "CSV formula-injection sanitization was lost");
        check(!content.contains("Menunggu Pembayaran"), "CSV included rows outside the active date filter");
        check(content.lines().count() == 2, "CSV export did not include exactly the filtered rows");
        Files.deleteIfExists(csv);
        Files.deleteIfExists(directory);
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

    private static JFileChooser findChooser(Container container) {
        if (container instanceof JFileChooser chooser) return chooser;
        for (Component component : container.getComponents()) {
            if (component instanceof Container child) {
                JFileChooser found = findChooser(child);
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

    private static void findSpinners(Container container, List<JSpinner> result) {
        for (Component component : container.getComponents()) {
            if (component instanceof JSpinner spinner) result.add(spinner);
            if (component instanceof Container child) findSpinners(child, result);
        }
    }

    private static long sumValues(List<?> entries) throws Exception {
        long sum = 0;
        for (Object entry : entries) sum += (long) field(entry, "value");
        return sum;
    }
}
