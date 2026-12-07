package com.sportfield.ui.admin;

import com.sportfield.model.*;
import com.sportfield.service.*;
import com.sportfield.ui.Theme;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Pengelolaan tambahan admin. Query dijalankan oleh service di SwingWorker. */
public final class AdminToolsPanel extends JPanel {
    private final AuthService auth;
    private final FieldService fields;
    private final BookingService bookings;
    private final Supplier<User> currentUser;
    private final Runnable onChange;
    private final JLabel message = new JLabel(" ");
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTable users = table("Nama", "Email", "Peran", "Status");
    private final JTable categories = table("Kategori", "Status");
    private final JTable payments = table("Kode", "Customer", "Lapangan", "Metode", "Total");
    private final JTable cancellations = table("Kode", "Customer", "Lapangan", "Tanggal");
    private final JTable history = table("Kode", "Admin", "Keputusan", "Catatan", "Waktu");
    private List<User> userRows = List.of();
    private List<Category> categoryRows = List.of();
    private List<Reservation> paymentRows = List.of(), cancellationRows = List.of();

    public AdminToolsPanel(AuthService auth, FieldService fields, BookingService bookings,
            Supplier<User> currentUser, Runnable onChange) {
        super(new BorderLayout(16, 16));
        this.auth = auth; this.fields = fields; this.bookings = bookings;
        this.currentUser = currentUser; this.onChange = onChange;
        setBackground(Theme.BG_MAIN);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        JLabel title = new JLabel("Administrasi"); title.setFont(Theme.FONT_TITLE); add(title, BorderLayout.NORTH);
        tabs.addTab("Pengguna", page(users, button("Aktifkan / nonaktifkan", () -> {
            int row = selected(users); if (row < 0) return;
            User user = userRows.get(row);
            if (confirm("Ubah status akun " + user.name() + "?")) run(() -> { auth.setUserActive(currentUser.get(), user.id(), !user.active()); return null; });
        })));
        tabs.addTab("Kategori", page(categories, button("Tambah", () -> editCategory(false)), button("Ubah", () -> editCategory(true)), button("Aktifkan / nonaktifkan", () -> {
            int row = selected(categories); if (row < 0) return;
            Category category = categoryRows.get(row);
            run(() -> { fields.saveCategory(currentUser.get(), category.name(), category.name(), !category.active()); return null; });
        })));
        tabs.addTab("Verifikasi pembayaran", page(payments, button("Terima pembayaran", () -> verify(true)), button("Tolak", () -> verify(false))));
        tabs.addTab("Pembatalan", page(cancellations, button("Setujui pembatalan", () -> {
            int row = selected(cancellations); if (row < 0) return;
            String id = cancellationRows.get(row).id();
            if (confirm("Setujui pembatalan? Slot dilepas. Pengembalian uang, jika ada, dilakukan manual."))
                run(() -> { bookings.approveCancellation(currentUser.get(), id); return null; });
        })));
        tabs.addTab("Riwayat verifikasi", page(history));
        add(tabs); message.setFont(Theme.FONT_BODY); add(message, BorderLayout.SOUTH);
    }

    private void verify(boolean approve) {
        int row = selected(payments); if (row < 0) return;
        String id = paymentRows.get(row).id();
        String note = JOptionPane.showInputDialog(this, approve ? "Catatan penerimaan pembayaran:" : "Alasan penolakan (wajib):");
        if (note != null) run(() -> { bookings.verifyPayment(currentUser.get(), id, approve, note); return null; });
    }
    private void editCategory(boolean existing) {
        int row = existing ? selected(categories) : -1;
        if (existing && row < 0) return;
        Category old = existing ? categoryRows.get(row) : null;
        String name = JOptionPane.showInputDialog(this, "Nama kategori olahraga:", old == null ? "" : old.name());
        if (name != null) run(() -> { fields.saveCategory(currentUser.get(), old == null ? null : old.name(), name, old == null || old.active()); return null; });
    }
    private boolean confirm(String text) { return JOptionPane.showConfirmDialog(this, text, "SportField", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION; }
    private int selected(JTable table) {
        if (table.getSelectedRow() < 0) { message.setText("Pilih satu baris dahulu."); return -1; }
        return table.convertRowIndexToModel(table.getSelectedRow());
    }
    private static JTable table(String... columns) {
        JTable table = new JTable(new DefaultTableModel(columns, 0) { @Override public boolean isCellEditable(int r,int c) { return false; } });
        table.setRowHeight(40); table.setFont(Theme.FONT_BODY); table.setShowGrid(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); return table;
    }
    private static JButton button(String text, Runnable callback) {
        JButton button = new JButton(text); button.addActionListener(e -> callback.run()); return button;
    }
    private static JPanel page(JTable table, JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        panel.add(new JScrollPane(table)); JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (JButton button : buttons) actions.add(button); panel.add(actions, BorderLayout.SOUTH); return panel;
    }
    private record Data(List<User> users, List<Category> categories, List<Reservation> reservations, List<BookingService.PaymentReview> history) {}
    public void reload() {
        User admin = currentUser.get();
        if (admin == null || !admin.isAdmin()) return;
        new SwingWorker<Data, Void>() {
            protected Data doInBackground() { return new Data(auth.listUsers(admin), fields.categories(), bookings.list(admin), bookings.paymentHistory(admin)); }
            protected void done() {
                try {
                    Data data = get(); userRows = data.users(); categoryRows = data.categories();
                    paymentRows = data.reservations().stream().filter(r -> r.status() == Reservation.Status.MENUNGGU_PEMBAYARAN).toList();
                    cancellationRows = data.reservations().stream().filter(r -> r.status() == Reservation.Status.PENGAJUAN_PEMBATALAN).toList();
                    clear(users); clear(categories); clear(payments); clear(cancellations); clear(history);
                    for (User u : userRows) add(users,u.name(),u.email(),u.role(),u.active()?"Aktif":"Nonaktif");
                    for (Category c : categoryRows) add(categories,c.name(),c.active()?"Aktif":"Nonaktif");
                    for (Reservation r : paymentRows) add(payments,r.id(),r.customerName(),r.fieldName(),r.payment().method(),r.total());
                    for (Reservation r : cancellationRows) add(cancellations,r.id(),r.customerName(),r.fieldName(),r.date());
                    for (var h : data.history()) add(history,h.reservationId(),h.adminName(),h.approved()?"Diterima":"Ditolak",h.note(),h.time());
                } catch (Exception e) { message.setText(e.getCause() == null ? e.getMessage() : e.getCause().getMessage()); }
            }
        }.execute();
    }
    private static void clear(JTable table) { ((DefaultTableModel)table.getModel()).setRowCount(0); }
    private static void add(JTable table,Object... values) { ((DefaultTableModel)table.getModel()).addRow(values); }
    private void run(Callable<Void> action) {
        tabs.setEnabled(false); message.setText("Memproses…");
        new SwingWorker<Void,Void>() {
            protected Void doInBackground() throws Exception { return action.call(); }
            protected void done() {
                tabs.setEnabled(true);
                try { get(); message.setText("Perubahan tersimpan."); onChange.run(); reload(); }
                catch (Exception e) { message.setText(e.getCause()==null?e.getMessage():e.getCause().getMessage()); }
            }
        }.execute();
    }
}
