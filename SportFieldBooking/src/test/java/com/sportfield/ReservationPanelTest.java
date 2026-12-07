package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.model.Payment;
import com.sportfield.model.PaymentMethod;
import com.sportfield.model.Reservation;
import com.sportfield.ui.admin.ReservationPanel;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.JTextField;
import javax.swing.Timer;

/** Focused UI regression checks for filtering, pagination, and row actions. */
public final class ReservationPanelTest {
    private static int checks;

    private ReservationPanelTest() {}

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static JButton findButton(Container container, String text) {
        if (container instanceof JButton button && text.equals(button.getText())) return button;
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button && text.equals(button.getText())) return button;
            if (component instanceof Container child) {
                JButton found = findButton(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static AbstractButton findFilterButton(Container container, String text) {
        for (Component component : container.getComponents()) {
            if (component instanceof AbstractButton button && text.equals(button.getText())) {
                return button;
            }
            if (component instanceof Container child) {
                AbstractButton found = findFilterButton(child, text);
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

    private static List<Reservation> reservations() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> rows = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            Reservation.Status status =
                    switch (i % 5) {
                        case 0 -> Reservation.Status.MENUNGGU_PEMBAYARAN;
                        case 1 -> Reservation.Status.DIKONFIRMASI;
                        case 2 -> Reservation.Status.SELESAI;
                        case 3 -> Reservation.Status.DIBATALKAN;
                        default -> Reservation.Status.KEDALUWARSA;
                    };
            PaymentMethod method =
                    status == Reservation.Status.MENUNGGU_PEMBAYARAN
                            ? (i == 5 ? PaymentMethod.TRANSFER : PaymentMethod.TUNAI)
                            : (status == Reservation.Status.DIBATALKAN
                                            || status == Reservation.Status.KEDALUWARSA
                                    ? PaymentMethod.TUNAI
                                    : PaymentMethod.TRANSFER);
            Payment.Status paymentStatus =
                    status == Reservation.Status.MENUNGGU_PEMBAYARAN
                            ? Payment.Status.BELUM_DIBAYAR
                            : status == Reservation.Status.DIBATALKAN
                                            || status == Reservation.Status.KEDALUWARSA
                                    ? Payment.Status.DIBATALKAN
                                    : Payment.Status.LUNAS;
            LocalDate date =
                    switch (status) {
                        case MENUNGGU_PEMBAYARAN, DIBATALKAN, KEDALUWARSA, PENGAJUAN_PEMBATALAN -> today.plusDays(2);
                        case DIKONFIRMASI -> today.plusDays(3);
                        case SELESAI -> (i == 7) ? today : today.minusDays(1);
                    };
            LocalDateTime created = now.minusMinutes(12 - i);
            rows.add(
                    new Reservation(
                            String.format("RSV-FILTER-%03d", i),
                            "customer-" + i,
                            "Pelanggan Uji " + String.format("%02d", i),
                            "field-" + (i % 2),
                            "Lapangan Uji " + (i % 2 == 0 ? "A" : "B"),
                            date,
                            LocalTime.of(18, 0),
                            LocalTime.of(20, 0),
                            120_000,
                            status,
                            new Payment(
                                    method,
                                    paymentStatus,
                                    paymentStatus == Payment.Status.LUNAS ? created : null),
                            created));
        }
        return List.copyOf(rows);
    }

    public static void main(String[] args) throws Exception {
        FlatLightLaf.setup();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(
                () -> {
                    try {
                        verifyPanel();
                    } catch (Throwable error) {
                        failure.set(error);
                    }
                });
        if (failure.get() != null) throw new AssertionError("Reservation panel regression", failure.get());
        System.out.println("PASS: " + checks + " reservation panel checks");
    }

    @SuppressWarnings("unchecked")
    private static void verifyPanel() throws Exception {
        ReservationPanel panel = new ReservationPanel();
        List<Reservation> rows = reservations();
        panel.setReservations(rows);

        JTable table = (JTable) field(panel, "table");
        JComboBox<String> sort = (JComboBox<String>) field(panel, "sortCombo");
        JComboBox<?> date = (JComboBox<?>) field(panel, "dateCombo");
        JTextField search = (JTextField) field(panel, "searchField");
        AbstractButton all = findFilterButton(panel, "Semua (12)");
        check(all != null, "All filter count was not computed from reservations");
        check(
                findFilterButton(panel, "Menunggu Pembayaran (3)") != null
                        && findFilterButton(panel, "Dikonfirmasi (3)") != null
                        && findFilterButton(panel, "Selesai (2)") != null
                        && findFilterButton(panel, "Dibatalkan (2)") != null
                        && findFilterButton(panel, "Kedaluwarsa (2)") != null,
                "Status filter counts are inaccurate");

        findFilterButton(panel, "Menunggu Pembayaran (3)").doClick();
        check(table.getRowCount() == 3, "Waiting status filter returned wrong rows");
        check(
                "Tunai / Belum Dibayar".equals(table.getValueAt(0, 6)),
                "Payment details were not translated to natural labels");
        search.setText("filter-005");
        check(table.getRowCount() == 1, "ID search did not combine with the status filter");
        search.setText("Pelanggan Uji 10");
        check(table.getRowCount() == 1, "Customer search did not combine with status");
        search.setText("");
        all.doClick();

        search.setText("Pelanggan Uji 03");
        check(table.getRowCount() == 1, "Customer name search failed");
        search.setText("");
        search.setText("Lapangan Uji B");
        check(table.getRowCount() > 0, "Field name search failed");
        search.setText("filter-004");
        check(table.getRowCount() == 1, "Reservation ID search failed");
        search.setText("not-found-reservation");
        check(
                table.getRowCount() == 0
                        && findLabel((Container) field(panel, "tableBody"), "Tidak ada reservasi yang sesuai.")
                                .isVisible(),
                "No-results filtering did not clear the table");
        search.setText("");

        date.setSelectedIndex(1);
        check(table.getRowCount() == 1, "Today date filter returned wrong rows");
        date.setSelectedIndex(2);
        check(table.getRowCount() == 2, "Seven-day date filter returned wrong rows");
        date.setSelectedIndex(3);
        check(table.getRowCount() == 2, "Thirty-day date filter returned wrong rows");
        Timer rangeDialogTimer =
                new Timer(
                        40,
                        event -> {
                            for (Window window : Window.getWindows()) {
                                if (!(window instanceof JDialog dialog) || !dialog.isVisible()) {
                                    continue;
                                }
                                JOptionPane pane = findOptionPane(dialog);
                                if (pane == null) continue;
                                List<JSpinner> spinners = new ArrayList<>();
                                findSpinners(dialog, spinners);
                                if (spinners.size() != 2) continue;
                                java.util.Date yesterday =
                                        java.util.Date.from(
                                                LocalDate.now()
                                                        .minusDays(1)
                                                        .atStartOfDay(ZoneId.systemDefault())
                                                        .toInstant());
                                spinners.get(0).setValue(yesterday);
                                spinners.get(1).setValue(yesterday);
                                pane.setValue(JOptionPane.OK_OPTION);
                                ((Timer) event.getSource()).stop();
                            }
                        });
        rangeDialogTimer.start();
        date.setSelectedIndex(4);
        check(
                table.getRowCount() == 1
                        && ((List<Reservation>) field(panel, "pageRows"))
                                .get(0)
                                .date()
                                .equals(LocalDate.now().minusDays(1)),
                "Custom date range did not filter inclusively");
        date.setSelectedIndex(0);

        sort.setSelectedIndex(0);
        List<Reservation> pageRows = (List<Reservation>) field(panel, "pageRows");
        check(pageRows.get(0).id().endsWith("011"), "Newest-first sort was not applied");
        sort.setSelectedIndex(1);
        pageRows = (List<Reservation>) field(panel, "pageRows");
        check(pageRows.get(0).id().endsWith("000"), "Oldest-first sort was not applied");
        sort.setSelectedIndex(0);

        JButton next = (JButton) field(panel, "nextButton");
        JButton previous = (JButton) field(panel, "previousButton");
        check(table.getRowCount() == 5 && next.isEnabled(), "First pagination page is incorrect");
        table.setRowSelectionInterval(0, 0);
        next.doClick();
        check(
                table.getRowCount() == 5
                        && ((List<Reservation>) field(panel, "pageRows"))
                                .get(0)
                                .id()
                                .endsWith("006")
                        && table.getSelectedRow() == -1,
                "Next page did not update rows or clear selection");
        previous.doClick();
        JPanel pageButtons = (JPanel) field(panel, "paginationPages");
        JButton thirdPage = findButton(pageButtons, "3");
        check(thirdPage != null, "Dynamic page number is missing");
        thirdPage.doClick();
        check(
                table.getRowCount() == 2 && !next.isEnabled() && previous.isEnabled(),
                "Last page or disabled navigation state is incorrect");

        AtomicReference<String> openedId = new AtomicReference<>();
        panel.setOnViewDetails(row -> openedId.set(row.id()));
        previous.doClick();
        table.getRowSorter().toggleSortOrder(0);
        int viewRow = 0;
        int modelRow = table.convertRowIndexToModel(viewRow);
        pageRows = (List<Reservation>) field(panel, "pageRows");
        String expectedId = pageRows.get(modelRow).id();
        check(table.editCellAt(viewRow, 7), "Detail action editor did not open");
        JButton rowDetail =
                findButton((Container) table.getEditorComponent(), "Detail");
        check(rowDetail != null, "Detail button is missing from the action cell");
        rowDetail.doClick();
        check(expectedId.equals(openedId.get()), "Sorted row Detail opened a different reservation");

        JButton details = (JButton) field(panel, "detailButton");
        table.clearSelection();
        check(!details.isEnabled(), "Bottom Detail button remained enabled without a selection");
        table.setRowSelectionInterval(0, 0);
        check(details.isEnabled(), "Bottom Detail button was not enabled for a selection");
        expectedId =
                ((List<Reservation>) field(panel, "pageRows"))
                        .get(table.convertRowIndexToModel(table.getSelectedRow()))
                        .id();
        details.doClick();
        check(expectedId.equals(openedId.get()), "Bottom Detail opened a different reservation");

        List<String> confirmedIds = new ArrayList<>();
        panel.setOnConfirmPayment(confirmedIds::add);
        findFilterButton(panel, "Menunggu Pembayaran (3)").doClick();
        JButton confirm = (JButton) field(panel, "confirmButton");
        check(
                "Konfirmasi Pembayaran".equals(confirm.getText()),
                "Confirm button label should be Konfirmasi Pembayaran");
        // Row 0: Tunai / Belum Dibayar
        table.setRowSelectionInterval(0, 0);
        check(confirm.isEnabled(), "Eligible unpaid cash reservation could not be confirmed");
        expectedId =
                ((List<Reservation>) field(panel, "pageRows"))
                        .get(table.convertRowIndexToModel(table.getSelectedRow()))
                        .id();
        confirm.doClick();
        check(
                confirmedIds.size() == 1 && expectedId.equals(confirmedIds.get(0)),
                "Cash confirmation callback received the wrong reservation");
        // Row 1: Transfer / Belum Dibayar
        table.setRowSelectionInterval(1, 1);
        check(
                "Transfer / Belum Dibayar".equals(table.getValueAt(1, 6)) && confirm.isEnabled(),
                "Eligible unpaid transfer reservation could not be confirmed");
        String transferId =
                ((List<Reservation>) field(panel, "pageRows"))
                        .get(table.convertRowIndexToModel(table.getSelectedRow()))
                        .id();
        confirm.doClick();
        check(
                confirmedIds.size() == 2 && transferId.equals(confirmedIds.get(1)),
                "Transfer confirmation callback received the wrong reservation");
        findFilterButton(panel, "Dikonfirmasi (3)").doClick();
        table.setRowSelectionInterval(0, 0);
        check(!confirm.isEnabled(), "Paid reservation incorrectly enabled payment confirmation");
        findFilterButton(panel, "Selesai (2)").doClick();
        table.setRowSelectionInterval(0, 0);
        check(!confirm.isEnabled(), "Completed reservation incorrectly enabled payment confirmation");
        findFilterButton(panel, "Dibatalkan (2)").doClick();
        table.setRowSelectionInterval(0, 0);
        check(!confirm.isEnabled(), "Cancelled reservation incorrectly enabled payment confirmation");
        findFilterButton(panel, "Kedaluwarsa (2)").doClick();
        table.setRowSelectionInterval(0, 0);
        check(!confirm.isEnabled(), "Expired reservation incorrectly enabled payment confirmation");

        AtomicReference<Boolean> createCalled = new AtomicReference<>(false);
        panel.setOnCreateReservation(() -> createCalled.set(true));
        JButton create = findButton(panel, "+ Buat Reservasi");
        check(create != null && create.isEnabled(), "Create reservation action was not wired");
        create.doClick();
        check(createCalled.get(), "Create reservation callback did not run");

        panel.setReservations(List.of());
        check(
                table.getRowCount() == 0
                        && findLabel((Container) field(panel, "tableBody"), "Belum ada reservasi")
                                != null,
                "Empty reservation state was not displayed");
    }

    private static javax.swing.JLabel findLabel(Container container, String text) throws Exception {
        for (Component component : container.getComponents()) {
            if (component instanceof javax.swing.JLabel label && text.equals(label.getText())) {
                return label;
            }
            if (component instanceof Container child) {
                javax.swing.JLabel found = findLabel(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
