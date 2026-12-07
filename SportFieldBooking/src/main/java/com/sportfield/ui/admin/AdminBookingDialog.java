package com.sportfield.ui.admin;

import com.sportfield.model.*;
import com.sportfield.service.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;

import java.awt.*;
import java.time.*;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Dialog pembuatan reservasi langsung oleh admin untuk customer terdaftar. */
public class AdminBookingDialog extends JDialog {
    private final User admin;
    private final AuthService auth;
    private final BookingService bookings;
    private final JTextField searchField = new JTextField(16);
    private final JComboBox<UserItem> customerCombo = new JComboBox<>();
    private final JComboBox<SportField> fieldCombo = new JComboBox<>();
    private final JSpinner dateSpinner;
    private final JPanel slotPanel = new JPanel(new GridLayout(0, 4, 6, 6));
    private final JRadioButton cashRadio = new JRadioButton("Tunai (Menunggu Konfirmasi)", true);
    private final JRadioButton transferRadio = new JRadioButton("Transfer (Menunggu Verifikasi)");
    private final List<JToggleButton> slotButtons = new ArrayList<>();

    private BookingService.Availability currentAvailability;
    private Reservation createdReservation;

    private record UserItem(User user) {
        @Override
        public String toString() {
            return user.name() + " (" + user.email() + ")";
        }
    }

    public AdminBookingDialog(
            Frame owner,
            User admin,
            AuthService auth,
            BookingService bookings,
            List<SportField> activeFields) {
        super(owner, "Buat Reservasi (Admin)", true);
        this.admin = admin;
        this.auth = auth;
        this.bookings = bookings;

        SpinnerDateModel dateModel =
                new SpinnerDateModel(
                        java.sql.Date.valueOf(LocalDate.now()), null, null, Calendar.DAY_OF_MONTH);
        dateSpinner = new JSpinner(dateModel);
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));

        for (SportField f : activeFields) fieldCombo.addItem(f);

        setSize(560, 520);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 5, 5, 5);
        g.fill = GridBagConstraints.HORIZONTAL;

        // Customer search
        g.gridx = 0;
        g.gridy = 0;
        g.weightx = 0.25;
        form.add(new JLabel("Cari Customer"), g);
        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.add(searchField, BorderLayout.CENTER);
        JButton searchBtn = new JButton("Cari");
        searchBtn.addActionListener(e -> loadCustomers());
        searchRow.add(searchBtn, BorderLayout.EAST);
        g.gridx = 1;
        g.weightx = 0.75;
        form.add(searchRow, g);

        g.gridx = 0;
        g.gridy = 1;
        g.weightx = 0.25;
        form.add(new JLabel("Customer"), g);
        g.gridx = 1;
        g.weightx = 0.75;
        form.add(customerCombo, g);

        g.gridx = 0;
        g.gridy = 2;
        g.weightx = 0.25;
        form.add(new JLabel("Lapangan"), g);
        g.gridx = 1;
        g.weightx = 0.75;
        form.add(fieldCombo, g);

        g.gridx = 0;
        g.gridy = 3;
        g.weightx = 0.25;
        form.add(new JLabel("Tanggal"), g);
        JPanel dateRow = new JPanel(new BorderLayout(6, 0));
        dateRow.add(dateSpinner, BorderLayout.CENTER);
        JButton checkSlotsBtn = new JButton("Cek Slot");
        checkSlotsBtn.addActionListener(e -> loadSlots());
        dateRow.add(checkSlotsBtn, BorderLayout.EAST);
        g.gridx = 1;
        g.weightx = 0.75;
        form.add(dateRow, g);

        g.gridx = 0;
        g.gridy = 4;
        g.weightx = 0.25;
        form.add(new JLabel("Pembayaran"), g);
        JPanel payRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        ButtonGroup group = new ButtonGroup();
        group.add(cashRadio);
        group.add(transferRadio);
        payRow.add(cashRadio);
        payRow.add(transferRadio);
        g.gridx = 1;
        g.weightx = 0.75;
        form.add(payRow, g);

        add(form, BorderLayout.NORTH);

        JPanel slotContainer = new JPanel(new BorderLayout(6, 6));
        slotContainer.setBorder(BorderFactory.createTitledBorder("Pilih Slot (1–3 Jam Berurutan)"));
        slotContainer.add(new JScrollPane(slotPanel), BorderLayout.CENTER);
        add(slotContainer, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancelBtn = new JButton("Batal");
        cancelBtn.addActionListener(e -> dispose());
        JButton saveBtn = new JButton("Buat Reservasi");
        saveBtn.setBackground(Theme.PRIMARY);
        saveBtn.setForeground(Color.WHITE);
        saveBtn.addActionListener(e -> submit());
        actions.add(cancelBtn);
        actions.add(saveBtn);
        add(actions, BorderLayout.SOUTH);

        loadCustomers();
        loadSlots();
    }

    private void loadCustomers() {
        customerCombo.removeAllItems();
        for (User u : auth.searchCustomers(admin, searchField.getText())) {
            customerCombo.addItem(new UserItem(u));
        }
    }

    private LocalDate selectedDate() {
        Date d = (Date) dateSpinner.getValue();
        return Instant.ofEpochMilli(d.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void loadSlots() {
        slotPanel.removeAll();
        slotButtons.clear();
        SportField f = (SportField) fieldCombo.getSelectedItem();
        if (f == null) return;
        currentAvailability = bookings.availability(f.id(), selectedDate());
        boolean[] free = currentAvailability.slots();
        for (int i = 0; i < free.length; i++) {
            LocalTime start = f.opening().plusHours(i);
            JToggleButton btn =
                    new JToggleButton(start + " - " + start.plusHours(1));
            btn.setEnabled(free[i]);
            slotButtons.add(btn);
            slotPanel.add(btn);
        }
        slotPanel.revalidate();
        slotPanel.repaint();
    }

    private void submit() {
        UserItem item = (UserItem) customerCombo.getSelectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "Pilih customer terlebih dahulu.");
            return;
        }
        if (currentAvailability == null) return;
        List<Integer> picked = new ArrayList<>();
        for (int i = 0; i < slotButtons.size(); i++) {
            if (slotButtons.get(i).isSelected()) picked.add(i);
        }
        if (picked.isEmpty() || picked.size() > 3) {
            JOptionPane.showMessageDialog(this, "Pilih 1–3 slot jam berurutan.");
            return;
        }
        for (int i = 1; i < picked.size(); i++) {
            if (picked.get(i) != picked.get(i - 1) + 1) {
                JOptionPane.showMessageDialog(this, "Slot harus berurutan.");
                return;
            }
        }
        SportField f = currentAvailability.field();
        LocalTime start = f.opening().plusHours(picked.get(0));
        BookingRequest req =
                new BookingRequest(
                        f.id(),
                        currentAvailability.date(),
                        start,
                        picked.size(),
                        f.hourlyRate());
        PaymentMethod method =
                transferRadio.isSelected() ? PaymentMethod.TRANSFER : PaymentMethod.TUNAI;
        try {
            createdReservation =
                    bookings.bookForCustomer(admin, item.user().id(), req, method);
            JOptionPane.showMessageDialog(
                    this,
                    "Reservasi berhasil dibuat untuk "
                            + item.user().name()
                            + "\nTotal: Rp "
                            + DisplayFormat.money(createdReservation.total()));
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this, ex.getMessage(), "Reservasi Gagal", JOptionPane.ERROR_MESSAGE);
            loadSlots();
        }
    }

    public Reservation getCreatedReservation() {
        return createdReservation;
    }
}
