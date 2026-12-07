package com.sportfield.ui;

import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.service.*;
import com.sportfield.ui.admin.*;
import com.sportfield.ui.auth.*;
import com.sportfield.ui.components.Sidebar;
import com.sportfield.ui.customer.*;

import java.awt.*;
import java.time.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import javax.swing.*;

/** Navigation and panel coordination; rules and persistence belong to services. */
public class MainFrame extends JFrame {
    private final AuthService auth;
    private final FieldService fields;
    private final BookingService bookings;
    private User currentUser;
    private List<SportField> fieldData = List.of();
    private List<SportField> previousActive = List.of();
    private List<Reservation> reservationData = List.of();
    private BookingRequest pendingReservation;
    private String editingReservationId;
    private boolean busy;
    private final KeyEventDispatcher busyKeys = event -> busy && isActive();
    private final CardLayout rootLayout = new CardLayout(),
            authLayout = new CardLayout(),
            contentLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootLayout),
            authContainer = new JPanel(authLayout),
            contentPanel = new JPanel(contentLayout);
    private final Sidebar sidebar = new Sidebar();
    private final LoginPanel loginPanel;
    private final RegisterPanel registerPanel;
    private final CustomerDashboard customerDashboard = new CustomerDashboard("User");
    private final FieldListPanel fieldListPanel = new FieldListPanel();
    private final FieldDetailPanel fieldDetailPanel = new FieldDetailPanel();
    private final SlotSelectionPanel slotSelectionPanel = new SlotSelectionPanel();
    private final HistoryPanel historyPanel = new HistoryPanel();
    private final ReservationFormPanel reservationFormPanel = new ReservationFormPanel();
    private final PaymentPanel paymentPanel = new PaymentPanel();
    private final ChangePaymentPanel changePaymentPanel = new ChangePaymentPanel();
    private final ProfilePanel profilePanel = new ProfilePanel();
    private final AdminDashboard adminDashboard = new AdminDashboard();
    private final ManageFieldPanel manageFieldPanel = new ManageFieldPanel();
    private final AddFieldPanel addFieldPanel = new AddFieldPanel();
    private final ManageSchedulePanel manageSchedulePanel = new ManageSchedulePanel();
    private final ReservationPanel adminReservationPanel = new ReservationPanel();
    private final ReportPanel reportPanel = new ReportPanel();
    private final AdminToolsPanel adminTools;

    public MainFrame(Database db) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(busyKeys);
        auth = new AuthService(db);
        fields = new FieldService(db);
        bookings = new BookingService(db);
        adminTools = new AdminToolsPanel(auth, fields, bookings, () -> currentUser, () -> refreshData(() -> {}));
        setTitle("SportField Booking");
        Rectangle usable =
                GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(Theme.WINDOW_WIDTH, usable.width);
        int height = Math.min(Theme.WINDOW_HEIGHT, usable.height);
        setMinimumSize(new Dimension(Math.min(1000, usable.width), Math.min(600, usable.height)));
        setBounds(
                usable.x + (usable.width - width) / 2,
                usable.y + (usable.height - height) / 2,
                width,
                height);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginPanel =
                new LoginPanel(this::handleLogin, () -> authLayout.show(authContainer, "REGISTER"));
        registerPanel =
                new RegisterPanel(
                        this::handleRegister, () -> authLayout.show(authContainer, "LOGIN"));
        authContainer.add(loginPanel, "LOGIN");
        authContainer.add(registerPanel, "REGISTER");
        JPanel main = new JPanel(new BorderLayout());
        main.add(sidebar, BorderLayout.WEST);
        main.add(contentPanel, BorderLayout.CENTER);
        contentPanel.add(customerDashboard, "C_DASHBOARD");
        contentPanel.add(fieldListPanel, "C_FIELDS");
        contentPanel.add(fieldDetailPanel, "C_FIELD_DETAIL");
        contentPanel.add(slotSelectionPanel, "C_SLOTS");
        contentPanel.add(historyPanel, "C_HISTORY");
        contentPanel.add(reservationFormPanel, "C_RESERVATION");
        contentPanel.add(paymentPanel, "C_PAYMENT");
        contentPanel.add(changePaymentPanel, "C_CHANGE_PAYMENT");
        contentPanel.add(profilePanel, "C_PROFILE");
        contentPanel.add(adminDashboard, "A_DASHBOARD");
        contentPanel.add(manageFieldPanel, "A_FIELDS");
        contentPanel.add(addFieldPanel, "A_ADD_FIELD");
        contentPanel.add(manageSchedulePanel, "A_SCHEDULE");
        contentPanel.add(adminReservationPanel, "A_RESERVATIONS");
        contentPanel.add(reportPanel, "A_REPORT");
        contentPanel.add(adminTools, "A_TOOLS");
        rootPanel.add(authContainer, "AUTH");
        rootPanel.add(main, "MAIN");
        setContentPane(rootPanel);
        wireCustomer();
        wireAdmin();
        JPanel blocker = new JPanel(new GridBagLayout());
        blocker.setOpaque(false);
        blocker.add(new JLabel("Memproses…"));
        blocker.addMouseListener(new java.awt.event.MouseAdapter() {});
        setGlassPane(blocker);
        showAuth();
    }

    private void handleLogin() {
        String email = loginPanel.getEmail(), password = loginPanel.getPassword();
        work(
                () -> auth.login(email, password),
                user -> {
                    currentUser = user;
                    loginPanel.clearFields();
                    customerDashboard.setUserName(user.name());
                    profilePanel.setUser(user);
                    String[] pages = buildSidebarFor(user);
                    refreshData(() -> {
                        rootLayout.show(rootPanel, "MAIN");
                        showPage(pages[0]);
                    });
                },
                loginPanel::setError);
    }

    private String[] buildSidebarFor(User user) {
        String[] pages =
                user.isAdmin()
                        ? new String[] {
                            "A_DASHBOARD",
                            "A_FIELDS",
                            "A_SCHEDULE",
                            "A_RESERVATIONS",
                            "A_REPORT", "A_TOOLS"
                        }
                        : new String[] {
                            "C_DASHBOARD", "C_FIELDS", "C_SLOTS", "C_HISTORY", "C_PROFILE"
                        };
        sidebar.build(
                user.role().name(),
                user.name(),
                index -> refreshData(() -> showPage(pages[index])),
                this::logout);
        return pages;
    }

    private void handleRegister() {
        String name = registerPanel.getNama(),
                email = registerPanel.getEmail(),
                phone = registerPanel.getNoHp();
        String password = registerPanel.getPassword(), confirm = registerPanel.getConfirmPassword();
        work(
                () -> auth.register(name, email, phone, password, confirm),
                user -> {
                    registerPanel.clearFields();
                    authLayout.show(authContainer, "LOGIN");
                },
                registerPanel::setError);
    }

    private void wireCustomer() {
        customerDashboard.setOnAction(
                i -> showPage(i == 0 ? "C_FIELDS" : i == 3 ? "C_HISTORY" : "C_SLOTS"));
        customerDashboard.setOnBookField(id -> {
            showPage("C_SLOTS");
            slotSelectionPanel.selectField(id);
        });
        fieldListPanel.setOnFieldSelected(id -> {
            SportField f = findField(id);
            if (f != null) {
                fieldDetailPanel.setField(f);
                showPage("C_FIELD_DETAIL");
            }
        });
        fieldDetailPanel.setOnBack(() -> showPage("C_FIELDS"));
        fieldDetailPanel.setOnBook(() -> {
            if (fieldDetailPanel.getField() != null) {
                showPage("C_SLOTS");
                slotSelectionPanel.selectField(fieldDetailPanel.getField().id());
            }
        });
        slotSelectionPanel.setOnSearch(this::searchAvailableSlots);
        slotSelectionPanel.setOnBook(this::prepareReservation);
        reservationFormPanel.setOnBack(() -> {
            pendingReservation = null;
            showPage("C_SLOTS");
            searchAvailableSlots();
        });
        reservationFormPanel.setOnConfirm(this::confirmCustomerReservation);
        paymentPanel.setOnViewHistory(() -> refreshData(() -> showPage("C_HISTORY")));
        paymentPanel.setOnBackToDashboard(() -> refreshData(() -> showPage("C_DASHBOARD")));
        historyPanel.setOnPayAction(this::changePaymentMethod);
        historyPanel.setOnReceiptAction(this::showReceiptById);
        historyPanel.setOnFindFields(() -> showPage("C_FIELDS"));
        historyPanel.setOnCancelAction(id -> {
            if (confirm("Ajukan pembatalan reservasi ini kepada admin?"))
                work(
                        () -> {
                            bookings.cancel(currentUser, id);
                            return null;
                        },
                        r -> refreshData(() -> showPage("C_HISTORY")));
        });
        profilePanel.setOnSaveProfile((name, phone) ->
                work(
                        () -> auth.updateProfile(currentUser, name, phone),
                        updated -> {
                            currentUser = updated;
                            customerDashboard.setUserName(updated.name());
                            profilePanel.setUser(updated);
                            buildSidebarFor(updated);
                            showPage("C_PROFILE");
                            JOptionPane.showMessageDialog(this, "Profil berhasil diperbarui.");
                        }));
        profilePanel.setOnChangePassword((oldP, newP, confP) ->
                work(
                        () -> {
                            auth.changePassword(currentUser, oldP, newP, confP);
                            return null;
                        },
                        r -> {
                            profilePanel.clearPasswordFields();
                            JOptionPane.showMessageDialog(this, "Password berhasil diubah.");
                        }));
        changePaymentPanel.setOnBack(() -> {
            editingReservationId = null;
            showPage("C_HISTORY");
        });
        changePaymentPanel.setOnConfirm(method -> {
            if (editingReservationId == null) return;
            String id = editingReservationId;
            work(
                    () -> bookings.changePayment(currentUser, id, PaymentMethod.valueOf(method)),
                    r -> {
                        editingReservationId = null;
                        refreshData(() -> showPayment(r));
                    });
        });
    }

    private void wireAdmin() {
        manageFieldPanel.setOnAddField(() -> {
            addFieldPanel.prepareNew();
            showPage("A_ADD_FIELD");
        });
        manageFieldPanel.setOnEditField(id -> {
            SportField f = findField(id);
            if (f != null) {
                addFieldPanel.prepareEdit(f);
                showPage("A_ADD_FIELD");
            }
        });
        manageFieldPanel.setOnDeleteField(id -> {
            if (confirm("Nonaktifkan lapangan? Reservasi lama tetap tersimpan."))
                work(
                        () -> {
                            fields.deactivate(currentUser, id);
                            return null;
                        },
                        r -> refreshData(() -> showPage("A_FIELDS")));
        });
        addFieldPanel.setNameTakenCheck((name, id) ->
                fieldData.stream()
                        .anyMatch(f -> !f.id().equals(id) && f.name().equalsIgnoreCase(name)));
        addFieldPanel.setOnSave(f ->
                work(
                        () -> fields.save(currentUser, f),
                        r -> refreshData(() -> showPage("A_FIELDS"))));
        addFieldPanel.setOnCancel(() -> {
            manageFieldPanel.resetTableEditing();
            showPage("A_FIELDS");
        });
        manageSchedulePanel.setOnSave(() -> {
            String id=manageSchedulePanel.getSelectedFieldId();if(id==null)return;
            try { var hours=manageSchedulePanel.getHours();work(()->{fields.saveSchedule(currentUser,id,hours);return null;},r->refreshData(()->showPage("A_SCHEDULE"))); }
            catch(IllegalArgumentException e){showError(e.getMessage());}
        });
        adminReservationPanel.setOnConfirmPayment(id -> {
            Reservation target = reservationData.stream()
                    .filter(r -> r.id().equals(id))
                    .findFirst()
                    .orElse(null);
            String methodName = target != null ? target.payment().method().displayName() : "Tunai/Transfer";
            if (confirm("Konfirmasi penerimaan pembayaran " + methodName + " untuk reservasi " + id + "?"))
                work(
                        () -> {
                            bookings.confirmPayment(currentUser, id);
                            return null;
                        },
                        r -> refreshData(() -> showPage("A_RESERVATIONS")));
        });
        adminReservationPanel.setOnCreateReservation(() -> {
            List<SportField> active = previousActive;
            if (active.isEmpty()) {
                showError("Tidak ada lapangan aktif untuk dipesan.");
                return;
            }
            AdminBookingDialog dlg =
                    new AdminBookingDialog(this, currentUser, auth, bookings, active);
            dlg.setVisible(true);
            if (dlg.getCreatedReservation() != null)
                refreshData(() -> showPage("A_RESERVATIONS"));
        });
    }

    private void searchAvailableSlots() {
        String id = slotSelectionPanel.getSelectedFieldId();
        LocalDate date = slotSelectionPanel.getSelectedDate();
        if (id == null) {
            slotSelectionPanel.clearSlots();
            return;
        }
        work(
                () -> bookings.availability(id, date),
                a -> slotSelectionPanel.setSlots(a.field(), a.date(), a.slots()));
    }

    private void prepareReservation() {
        int[] selected = slotSelectionPanel.getSelectedSlotIndices();
        SportField f = findField(slotSelectionPanel.getSelectedFieldId());
        if (f == null || selected.length == 0) return;
        for (int i = 1; i < selected.length; i++)
            if (selected[i] != selected[i - 1] + 1) {
                showError("Slot harus berurutan.");
                return;
            }
        LocalTime start = LocalTime.of(slotSelectionPanel.getStartHour() + selected[0], 0);
        pendingReservation =
                new BookingRequest(
                        f.id(),
                        slotSelectionPanel.getSelectedDate(),
                        start,
                        selected.length,
                        slotSelectionPanel.getPricePerHour());
        reservationFormPanel.setReservationDetails(
                f.name(),
                com.sportfield.ui.components.FieldVisuals.capitalize(f.type().name()),
                DisplayFormat.date(pendingReservation.date()),
                start + " - " + start.plusHours(selected.length),
                selected.length,
                pendingReservation.quotedRate(),
                0,
                pendingReservation.quotedRate() * selected.length,
                f.photoPath(),
                f.opening() + " - " + f.closing());
        showPage("C_RESERVATION");
    }

    private void confirmCustomerReservation() {
        if (pendingReservation == null) return;
        BookingRequest request = pendingReservation;
        PaymentMethod method =
                PaymentMethod.valueOf(reservationFormPanel.getSelectedPaymentMethod());
        work(
                () -> bookings.book(currentUser, request, method),
                r -> {
                    pendingReservation = null;
                    refreshData(() -> showPayment(r));
                },
                message -> {
                    pendingReservation = null;
                    showError(message);
                    showPage("C_SLOTS");
                    searchAvailableSlots();
                });
    }

    private void changePaymentMethod(String id) {
        Reservation r =
                reservationData.stream()
                        .filter(row -> row.id().equals(id))
                        .findFirst()
                        .orElse(null);
        if (r == null) return;
        editingReservationId = id;
        changePaymentPanel.setReservationDetails(
                r.id(),
                r.fieldName(),
                DisplayFormat.date(r.date()),
                r.start() + " - " + r.end(),
                r.payment().method().name(),
                r.total());
        showPage("C_CHANGE_PAYMENT");
    }

    private void showReceiptById(String id) {
        reservationData.stream()
                .filter(r -> r.id().equals(id))
                .findFirst()
                .ifPresent(this::showPayment);
    }

    private void showPayment(Reservation r) {
        paymentPanel.setReservation(r);
        showPage("C_PAYMENT");
    }

    private record ScreenData(List<SportField> fields, List<Reservation> reservations, List<Category> categories, java.util.Map<String,List<OpeningHours>> schedules) {}
    private ScreenData loadScreenData(User user) {
        List<SportField> all = fields.list();
        java.util.Map<String, List<OpeningHours>> schedules =
                user.isAdmin() ? fields.allSchedules(all) : java.util.Map.of();
        return new ScreenData(all, bookings.list(user), fields.categories(), schedules);
    }

    private void refreshData(Runnable after) {
        User user = currentUser;
        work(
                () -> loadScreenData(user),
                data -> {
                    boolean fieldsChanged = !fieldData.equals(data.fields());
                    fieldData = data.fields();
                    reservationData = data.reservations();
                    List<SportField> active =
                            fieldData.stream()
                                    .filter(SportField::active)
                                    .filter(f -> data.categories().stream()
                                            .anyMatch(c -> c.active() && c.name().equalsIgnoreCase(f.type().name())))
                                    .toList();
                    addFieldPanel.setCategories(data.categories());
                    fieldListPanel.setCategories(data.categories());
                    manageSchedulePanel.setSchedules(data.schedules());
                    fieldDetailPanel.setCatalogFields(active);
                    if (fieldsChanged || !active.equals(previousActive)) {
                        previousActive = active;
                        fieldListPanel.setFields(active);
                        customerDashboard.setRecommendedFields(active);
                        slotSelectionPanel.setFieldOptions(active);
                        manageFieldPanel.setFields(fieldData);
                        manageSchedulePanel.setFieldOptions(fieldData);
                    } else {
                        slotSelectionPanel.clearSlots();
                    }
                    historyPanel.setFields(fieldData);
                    historyPanel.setReservations(reservationData);
                    customerDashboard.setRecentReservations(reservationData);
                    int unpaid =
                            (int)
                                    reservationData.stream()
                                            .filter(r ->
                                                    r.status()
                                                            == Reservation.Status
                                                                    .MENUNGGU_PEMBAYARAN)
                                            .count();
                    int upcoming =
                            (int)
                                    reservationData.stream()
                                            .filter(r ->
                                                    !r.cancelled()
                                                            && r.date()
                                                                    .atTime(r.end())
                                                                    .isAfter(LocalDateTime.now()))
                                            .count();
                    customerDashboard.setStats(upcoming, reservationData.size(), unpaid);
                    if (user.isAdmin()) {
                        adminDashboard.setDashboardData(fieldData, reservationData);
                        adminReservationPanel.setReservations(reservationData);
                        reportPanel.setReportData(reservationData);
                    }
                    after.run();
                });
    }

    private SportField findField(String id) {
        return fieldData.stream().filter(f -> f.id().equals(id)).findFirst().orElse(null);
    }

    private void showPage(String page) {
        if ("A_FIELDS".equals(page)) manageFieldPanel.resetTableEditing();
        if ("A_TOOLS".equals(page)) adminTools.reload();
        contentLayout.show(contentPanel, page);
        int index = switch (page) {
            case "C_FIELDS", "C_FIELD_DETAIL", "A_FIELDS", "A_ADD_FIELD" -> 1;
            case "C_SLOTS", "C_RESERVATION", "A_SCHEDULE" -> 2;
            case "C_HISTORY", "C_CHANGE_PAYMENT", "C_PAYMENT", "A_RESERVATIONS" -> 3;
            case "A_REPORT", "C_PROFILE" -> 4;
            case "A_TOOLS" -> 5;
            default -> 0;
        };
        sidebar.setSelected(index);
    }

    private void showAuth() {
        loginPanel.clearFields();
        authLayout.show(authContainer, "LOGIN");
        rootLayout.show(rootPanel, "AUTH");
    }

    @Override
    public void dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(busyKeys);
        super.dispose();
    }

    private void logout() {
        if (!confirm("Keluar dari akun?")) return;
        currentUser = null;
        pendingReservation = null;
        editingReservationId = null;
        fieldData = List.of();
        reservationData = List.of();
        historyPanel.setFields(List.of());
        historyPanel.setReservations(List.of());
        slotSelectionPanel.clearSlots();
        showAuth();
    }

    private boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(
                        this, text, "SportField Booking", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    private void showError(String text) {
        JOptionPane.showMessageDialog(this, text, "SportField Booking", JOptionPane.ERROR_MESSAGE);
    }

    private <T> void work(Callable<T> task, Consumer<T> success) {
        work(task, success, this::showError);
    }

    private <T> void work(Callable<T> task, Consumer<T> success, Consumer<String> failure) {
        if (busy) return;
        busy = true;
        getGlassPane().setVisible(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                busy = false;
                getGlassPane().setVisible(false);
                setCursor(Cursor.getDefaultCursor());
                try {
                    success.accept(get());
                } catch (Exception e) {
                    Throwable cause =
                            e instanceof java.util.concurrent.ExecutionException ? e.getCause() : e;
                    if (!(cause instanceof IllegalArgumentException)) cause.printStackTrace();
                    failure.accept(
                            cause.getMessage() == null ? "Operasi gagal." : cause.getMessage());
                }
            }
        }.execute();
    }
}
