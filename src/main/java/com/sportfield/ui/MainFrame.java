
package com.sportfield.ui;

import com.sportfield.ui.admin.AdminDashboard;
import com.sportfield.ui.admin.AddFieldPanel;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.text.NumberFormat;
import java.util.Locale;
import com.sportfield.ui.admin.ManageFieldPanel;
import com.sportfield.ui.admin.ManageSchedulePanel;
import com.sportfield.ui.admin.ReportPanel;
import com.sportfield.ui.admin.ReservationPanel;
import com.sportfield.ui.admin.ManageCategoryPanel;
import com.sportfield.ui.admin.ManageUserPanel;
import com.sportfield.ui.admin.PaymentVerificationPanel;
import com.sportfield.ui.auth.LoginPanel;
import com.sportfield.ui.auth.RegisterPanel;
import com.sportfield.ui.components.Sidebar;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.customer.*;
import com.sportfield.model.User;
import com.sportfield.service.AuthService;
import com.sportfield.service.FieldService;
import com.sportfield.service.ReservationService;
import com.sportfield.service.PaymentService;
import com.sportfield.service.ScheduleService;
import com.sportfield.service.ReportService;
import com.sportfield.service.FieldPhotoStore;
import com.sportfield.model.Field;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;

/**
 * Frame utama aplikasi. Mengatur navigasi antar panel:
 * Auth (Login/Register) → Dashboard (Customer/Admin) dengan sidebar.
 */
public class MainFrame extends JFrame {
    private final AuthService authService = new AuthService();
    private final FieldService fieldService = new FieldService();
    private final ReservationService reservationService = new ReservationService();
    private final PaymentService paymentService = new PaymentService();
    private final ScheduleService scheduleService = new ScheduleService();
    private final ReportService reportService = new ReportService();
    private long currentUserId;
    private Field selectedCustomerField;
    private long fieldRequestVersion;
    private long slotSearchVersion;
    private long customerCatalogVersion;

    private CardLayout authCardLayout;
    private JPanel authContainer;

    private JPanel mainContainer;
    private Sidebar sidebar;
    private CardLayout contentCardLayout;
    private JPanel contentPanel;

    // Auth panels
    private LoginPanel loginPanel;
    private RegisterPanel registerPanel;

    // Customer panels
    private CustomerDashboard customerDashboard;
    private FieldListPanel fieldListPanel;
    private FieldDetailPanel fieldDetailPanel;
    private SlotSelectionPanel slotSelectionPanel;
    private HistoryPanel historyPanel;
    private ReservationFormPanel reservationFormPanel;
    private PaymentPanel paymentPanel;
    private ChangePaymentPanel changePaymentPanel;

    // Admin panels
    private AdminDashboard adminDashboard;
    private ManageFieldPanel manageFieldPanel;
    private ManageSchedulePanel manageSchedulePanel;
    private ReportPanel reportPanel;
    private AddFieldPanel addFieldPanel;
    private ReservationPanel adminReservationPanel;
    private ManageCategoryPanel manageCategoryPanel;
    private ManageUserPanel manageUserPanel;
    private PaymentVerificationPanel paymentVerificationPanel;

    private ArrayList<String[]> adminFieldData = new ArrayList<>();

    private final Map<String, Map<String, String[]>> schedulesByField = new LinkedHashMap<>();
    private String currentCustomerName = "";

    // Data reservasi customer:
    // [id, fieldId, fieldName, date, time, duration, total,
    // status, paymentStatus, method]
    private final List<String[]> customerReservations = new ArrayList<>();
    private String[] pendingReservation;

    // Reservasi yang sedang diubah metode pembayarannya
    private String editingReservationId;

    // Root layout
    private CardLayout rootLayout;
    private JPanel rootPanel;

    public MainFrame() {
        setTitle("SportField Booking");
        setSize(Theme.WINDOW_WIDTH, Theme.WINDOW_HEIGHT);
        setMinimumSize(new Dimension(1000, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        rootLayout = new CardLayout();
        rootPanel = new JPanel(rootLayout);

        buildAuthScreens();
        buildMainScreens();

        rootPanel.add(authContainer, "AUTH");
        rootPanel.add(mainContainer, "MAIN");

        setContentPane(rootPanel);
        showAuth();
    }

    // AUTH SCREENS

    private void buildAuthScreens() {
        authCardLayout = new CardLayout();
        authContainer = new JPanel(authCardLayout);

        loginPanel = new LoginPanel(
                this::handleLogin,
                () -> authCardLayout.show(authContainer, "REGISTER")
        );

        registerPanel = new RegisterPanel(
                this::handleRegister,
                () -> authCardLayout.show(authContainer, "LOGIN")
        );

        authContainer.add(loginPanel, "LOGIN");
        authContainer.add(registerPanel, "REGISTER");
    }

    private void handleLogin() {
        String email = loginPanel.getEmail();
        String password = loginPanel.getPassword();
        if (email.isBlank() || password.isBlank()) {
            loginPanel.setError("Email dan password wajib diisi.");
            return;
        }
        loginPanel.setLoading(true);
        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() throws Exception {
                return authService.login(email, password);
            }

            @Override
            protected void done() {
                loginPanel.setLoading(false);
                try {
                    User user = get();
                    if (user == null) {
                        loginPanel.setError("Email atau password salah.");
                    } else if ("ADMIN".equals(user.getRole())) {
                        currentUserId = user.getId();
                        showAdminDashboard(user.getName());
                    } else {
                        currentUserId = user.getId();
                        currentCustomerName = user.getName();
                        showCustomerDashboard(user.getName());
                    }
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    loginPanel.setError(cause.getMessage() == null
                            ? "Gagal masuk. Periksa koneksi MySQL."
                            : cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void handleRegister() {
        String nama = registerPanel.getNama();
        String email = registerPanel.getEmail();
        String noHp = registerPanel.getNoHp();
        String password = registerPanel.getPassword();
        String confirm = registerPanel.getConfirmPassword();
        registerPanel.setLoading(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                authService.register(nama, email, noHp, password, confirm);
                return null;
            }

            @Override
            protected void done() {
                registerPanel.setLoading(false);
                try {
                    get();
                    registerPanel.setSuccess("Registrasi berhasil! Silakan login.");
                    Timer timer = new Timer(1500, e -> {
                        authCardLayout.show(authContainer, "LOGIN");
                        registerPanel.clearFields();
                    });
                    timer.setRepeats(false);
                    timer.start();
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    registerPanel.setError(cause.getMessage() == null
                            ? "Registrasi gagal. Periksa koneksi MySQL."
                            : cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    // MAIN SCREEN

    private void buildMainScreens() {
        mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(Theme.BG_MAIN);

        sidebar = new Sidebar();

        contentCardLayout = new CardLayout();
        contentPanel = new JPanel(contentCardLayout);
        contentPanel.setBackground(Theme.BG_MAIN);

        // Customer panels
        customerDashboard = new CustomerDashboard("User");
        fieldListPanel = new FieldListPanel();
        fieldDetailPanel = new FieldDetailPanel();
        slotSelectionPanel = new SlotSelectionPanel();
        historyPanel = new HistoryPanel();
        reservationFormPanel = new ReservationFormPanel();
        paymentPanel = new PaymentPanel();
        changePaymentPanel = new ChangePaymentPanel();

        // Admin panels
        adminDashboard = new AdminDashboard();
        manageFieldPanel = new ManageFieldPanel();
        manageSchedulePanel = new ManageSchedulePanel();
        reportPanel = new ReportPanel();
        addFieldPanel = new AddFieldPanel();
        manageCategoryPanel = new ManageCategoryPanel();
        manageUserPanel = new ManageUserPanel();
        paymentVerificationPanel = new PaymentVerificationPanel();
        paymentVerificationPanel.setOnPaymentUpdated(this::refreshAdminReservationsFromDatabase);

        addFieldPanel.setOnSave(row -> {
            boolean isNewField = row[ManageFieldPanel.F_ID] == null
                    || row[ManageFieldPanel.F_ID].isEmpty();
            SwingWorker<Long, Void> worker = new SwingWorker<>() {
                @Override
                protected Long doInBackground() throws Exception {
                    double price = Double.parseDouble(
                            row[ManageFieldPanel.F_TARIF].replaceAll("[^0-9]", ""));
                    String photoPath = FieldPhotoStore.persist(row[ManageFieldPanel.F_FOTO]);
                    FieldVisuals.invalidateImage(photoPath);
                    String location = row[ManageFieldPanel.F_LOKASI];
                    String description = row[ManageFieldPanel.F_DESKRIPSI];
                    String surface = row[ManageFieldPanel.F_SURFACE];
                    String facilities = row[ManageFieldPanel.F_FASILITAS];
                    if (isNewField) {
                        return fieldService.createField(
                                row[ManageFieldPanel.F_NAMA],
                                row[ManageFieldPanel.F_JENIS],
                                price,
                                location,
                                description,
                                surface,
                                facilities,
                                photoPath,
                                row[ManageFieldPanel.F_STATUS]);
                    }
                    fieldService.updateField(
                            Long.parseLong(row[ManageFieldPanel.F_ID]),
                            row[ManageFieldPanel.F_NAMA],
                            row[ManageFieldPanel.F_JENIS],
                            price,
                            location,
                            description,
                            surface,
                            facilities,
                            photoPath,
                            row[ManageFieldPanel.F_STATUS]);
                    return Long.parseLong(row[ManageFieldPanel.F_ID]);
                }

                @Override
                protected void done() {
                    try {
                        long id = get();
                        row[ManageFieldPanel.F_ID] = String.valueOf(id);
                        refreshAdminFieldsFromDatabase();
                        fieldListPanel.refreshFromDatabase();
                        if (isNewField) {
                            manageSchedulePanel.selectFieldId(String.valueOf(id));
                            contentCardLayout.show(contentPanel, "A_SCHEDULE");
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Lapangan berhasil disimpan ke database. Atur jadwal secara manual.",
                                    "Lapangan Ditambahkan", JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            contentCardLayout.show(contentPanel, "A_FIELDS");
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Perubahan lapangan berhasil disimpan.",
                                    "Lapangan Diperbarui", JOptionPane.INFORMATION_MESSAGE);
                        }
                    } catch (Exception e) {
                        Throwable cause = e.getCause() == null ? e : e.getCause();
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Gagal menyimpan lapangan: " + cause.getMessage(),
                                "Database", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });

        addFieldPanel.setOnCancel(() ->
                contentCardLayout.show(contentPanel, "A_FIELDS")
        );

        addFieldPanel.setNameTakenCheck((nama, currentId) -> {
            for (String[] field : adminFieldData) {
                if (!field[ManageFieldPanel.F_ID].equals(currentId)
                        && field[ManageFieldPanel.F_NAMA].equalsIgnoreCase(nama)) {
                    return true;
                }
            }
            return false;
        });

        // Add customer panels
        contentPanel.add(customerDashboard, "C_DASHBOARD");
        contentPanel.add(fieldListPanel, "C_FIELDS");
        contentPanel.add(fieldDetailPanel, "C_FIELD_DETAIL");
        contentPanel.add(slotSelectionPanel, "C_SLOTS");
        contentPanel.add(historyPanel, "C_HISTORY");
        contentPanel.add(reservationFormPanel, "C_RESERVATION");
        contentPanel.add(paymentPanel, "C_PAYMENT");
        contentPanel.add(changePaymentPanel, "C_CHANGE_PAYMENT");

        // Add admin panels
        contentPanel.add(adminDashboard, "A_DASHBOARD");
        contentPanel.add(manageFieldPanel, "A_FIELDS");
        contentPanel.add(addFieldPanel, "A_ADD_FIELD");
        contentPanel.add(manageSchedulePanel, "A_SCHEDULE");
        contentPanel.add(reportPanel, "A_REPORT");
        contentPanel.add(manageCategoryPanel, "A_CATEGORIES");
        contentPanel.add(manageUserPanel, "A_USERS");
        contentPanel.add(paymentVerificationPanel, "A_PAYMENTS");

        //Placeholder reservasi
        adminReservationPanel = new ReservationPanel();
        adminReservationPanel.setOnApproveCancellation(code -> {
            SwingWorker<Void,Void> worker=new SwingWorker<>() {
                @Override protected Void doInBackground() throws Exception {
                    com.sportfield.model.Reservation found=reservationService.findAll().stream()
                            .filter(r->r.getBookingCode().equals(code)).findFirst().orElse(null);
                    if(found!=null) reservationService.approveCancellation(found.getId());
                    return null;
                }
                @Override protected void done(){
                    try{get();refreshAdminReservationsFromDatabase();
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Pembatalan disetujui. Slot dikembalikan tersedia.",
                                "Berhasil",JOptionPane.INFORMATION_MESSAGE);}
                    catch(Exception ex){JOptionPane.showMessageDialog(MainFrame.this,
                            "Gagal memproses pembatalan.","Database",JOptionPane.ERROR_MESSAGE);}
                }
            };worker.execute();
        });
        contentPanel.add(adminReservationPanel, "A_RESERVATIONS");

        mainContainer.add(sidebar, BorderLayout.WEST);
        mainContainer.add(contentPanel, BorderLayout.CENTER);

        // Wire customer actions
        customerDashboard.setOnAction(actionIndex -> {
            switch (actionIndex) {
                case 0:
                    sidebar.setSelected(1);
                    contentCardLayout.show(contentPanel, "C_FIELDS");
                    break;

                case 1:
                case 2:
                    sidebar.setSelected(1);
                    contentCardLayout.show(contentPanel, "C_FIELDS");
                    break;
                default:
                    if (actionIndex >= 10 && actionIndex <= 13) {
                        String[] sports = {"Badminton", "Futsal", "Basketball", "Tennis"};
                        fieldListPanel.selectSport(sports[actionIndex - 10]);
                        sidebar.setSelected(1);
                        contentCardLayout.show(contentPanel, "C_FIELDS");
                    }
                    break;
            }
        });

        reservationFormPanel.setOnBack(() ->
                contentCardLayout.show(contentPanel, "C_SLOTS")
        );

        reservationFormPanel.setOnConfirm(() ->
                confirmCustomerReservation()
        );

        paymentPanel.setOnViewHistory(() -> {
            refreshCustomerHistory();
            sidebar.setSelected(2);
            contentCardLayout.show(contentPanel, "C_HISTORY");
        });

        paymentPanel.setOnBackToDashboard(() -> {
            sidebar.setSelected(0);
            contentCardLayout.show(contentPanel, "C_DASHBOARD");
        });

        // Tombol kembali dari halaman ubah metode pembayaran
        changePaymentPanel.setOnBack(() -> {
            refreshCustomerHistory();
            sidebar.setSelected(2);
            contentCardLayout.show(contentPanel, "C_HISTORY");
        });

        // Tombol konfirmasi metode pembayaran baru
        changePaymentPanel.setOnConfirm(method ->
                confirmChangedPaymentMethod(method)
        );

        // Tombol Ubah Metode Pembayaran di My Booking
        historyPanel.setOnPayAction(id ->
                changePaymentMethod(id)
        );

        historyPanel.setOnCancelAction(id ->
                cancelReservation(id)
        );

        initializeMainViews();
    }

    private void initializeMainViews() {
        slotSelectionPanel.setOnSearch(() ->
                searchAvailableSlots()
        );

        slotSelectionPanel.setOnBook(() ->
                prepareReservation()
        );

        fieldListPanel.setOnFieldSelected(this::loadCustomerFieldDetail);
        fieldListPanel.setOnFieldAction((id, booking) -> loadFieldForBooking(id));

        fieldDetailPanel.setOnBack(() -> {
            fieldListPanel.refreshFromDatabase();
            sidebar.setSelected(1);
            contentCardLayout.show(contentPanel, "C_FIELDS");
        });
        fieldDetailPanel.setOnBook(() -> {
            if (selectedCustomerField != null) {
                loadFieldForBooking(String.valueOf(selectedCustomerField.getId()));
            }
        });

        adminFieldData.clear();
        refreshAdminFields();

        manageFieldPanel.setOnAddField(() -> {
            addFieldPanel.prepareNew();
            contentCardLayout.show(contentPanel, "A_ADD_FIELD");
        });

        manageFieldPanel.setOnEditField(id -> {
            for (String[] row : adminFieldData) {
                if (row[ManageFieldPanel.F_ID].equals(id)) {
                    addFieldPanel.prepareEdit(row);
                    contentCardLayout.show(contentPanel, "A_ADD_FIELD");
                    break;
                }
            }
        });

        manageFieldPanel.setOnDeleteField(id -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Nonaktifkan lapangan ini? Lapangan tidak akan muncul untuk pelanggan.",
                    "Konfirmasi Nonaktif",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirm == JOptionPane.YES_OPTION) {
                SwingWorker<Void, Void> worker = new SwingWorker<>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        fieldService.setFieldStatus(Long.parseLong(id), false);
                        return null;
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            refreshAdminFieldsFromDatabase();
                            fieldListPanel.refreshFromDatabase();
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Lapangan berhasil dinonaktifkan.",
                                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception e) {
                            JOptionPane.showMessageDialog(MainFrame.this,
                                    "Gagal menonaktifkan lapangan.",
                                    "Database", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };
                worker.execute();
            }
        });

        // Jadwal operasional: data disimpan per lapangan dan per hari.
        manageSchedulePanel.setOnFieldChanged(() -> loadScheduleForSelectedField());
        manageSchedulePanel.setOnSave(() -> {
            String fieldId = manageSchedulePanel.getSelectedFieldId();
            if (fieldId == null || fieldId.isBlank()) {
                JOptionPane.showMessageDialog(this, "Tambahkan lapangan terlebih dahulu.", "Jadwal", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String[][] rows = manageSchedulePanel.getScheduleRows();
            if (rows.length == 0) {
                JOptionPane.showMessageDialog(this, "Tambahkan minimal satu hari operasional sebelum menyimpan.", "Jadwal kosong", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Map<String, String[]> weekly = new LinkedHashMap<>();
            for (String[] row : rows) weekly.put(row[0], new String[]{row[1], row[2]});
            schedulesByField.put(fieldId, weekly);
            for (String[] field : adminFieldData) {
                if (field[ManageFieldPanel.F_ID].equals(fieldId)) {
                    field[ManageFieldPanel.F_BUKA] = rows[0][1];
                    field[ManageFieldPanel.F_TUTUP] = rows[0][2];
                    break;
                }
            }
            refreshAdminFields();
            loadScheduleForSelectedField();
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() throws Exception {
                    long id = Long.parseLong(fieldId);
                    java.time.LocalDate today = java.time.LocalDate.now();
                    for (String[] row : rows) {
                        java.time.LocalTime open = java.time.LocalTime.parse(row[1]);
                        java.time.LocalTime close = java.time.LocalTime.parse(row[2]);
                        java.time.DayOfWeek target = switch (row[0]) {
                            case "Senin" -> java.time.DayOfWeek.MONDAY;
                            case "Selasa" -> java.time.DayOfWeek.TUESDAY;
                            case "Rabu" -> java.time.DayOfWeek.WEDNESDAY;
                            case "Kamis" -> java.time.DayOfWeek.THURSDAY;
                            case "Jumat" -> java.time.DayOfWeek.FRIDAY;
                            case "Sabtu" -> java.time.DayOfWeek.SATURDAY;
                            default -> java.time.DayOfWeek.SUNDAY;
                        };
                        java.time.LocalDate date = today;
                        while (date.getDayOfWeek() != target) date = date.plusDays(1);
                        for (int i = 0; i < 8; i++) {
                            scheduleService.saveSlot(id, date.plusDays(i * 7), open, close, "AVAILABLE");
                        }
                    }
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Jadwal operasional berhasil disimpan ke database.",
                                "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                    } catch (Exception e) {
                        Throwable cause = e.getCause() == null ? e : e.getCause();
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Gagal menyimpan jadwal: " + cause.getMessage(),
                                "Database", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });

    }

    private void selectFieldForBooking(String fieldId) {
        selectedCustomerField = null;
        slotSelectionPanel.setSelectedFieldId(fieldId);
        fieldRequestVersion++;
        slotSearchVersion++;
    }

    private void loadCustomerFieldDetail(String fieldId) {
        selectFieldForBooking(fieldId);
        long requestVersion = fieldRequestVersion;
        fieldDetailPanel.setLoading();
        sidebar.setSelected(1);
        contentCardLayout.show(contentPanel, "C_FIELD_DETAIL");

        SwingWorker<Field, Void> worker = new SwingWorker<>() {
            @Override
            protected Field doInBackground() throws Exception {
                Field field = fieldService.findById(Long.parseLong(fieldId));
                if (field != null) FieldVisuals.loadImage(field.getPhotoPath());
                return field;
            }

            @Override
            protected void done() {
                if (requestVersion != fieldRequestVersion
                        || !fieldId.equals(slotSelectionPanel.getSelectedFieldId())) return;
                try {
                    Field field = get();
                    if (field == null) {
                        fieldDetailPanel.setError("Lapangan tidak ditemukan atau telah dihapus.");
                        return;
                    }
                    selectedCustomerField = field;
                    fieldDetailPanel.setField(toCustomerFieldDetail(field));
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    fieldDetailPanel.setError(cause.getMessage() == null
                            ? "Data lapangan tidak dapat dimuat. Periksa koneksi MySQL."
                            : cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void loadFieldForBooking(String fieldId) {
        selectFieldForBooking(fieldId);
        long requestVersion = fieldRequestVersion;
        sidebar.setSelected(1);
        contentCardLayout.show(contentPanel, "C_SLOTS");

        SwingWorker<Field, Void> worker = new SwingWorker<>() {
            @Override
            protected Field doInBackground() throws Exception {
                return fieldService.findById(Long.parseLong(fieldId));
            }

            @Override
            protected void done() {
                if (requestVersion != fieldRequestVersion
                        || !fieldId.equals(slotSelectionPanel.getSelectedFieldId())) return;
                try {
                    Field field = get();
                    if (field == null || !field.isActive() || field.getPricePerHour() <= 0) {
                        fieldListPanel.refreshFromDatabase();
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Lapangan ini tidak tersedia untuk booking.",
                                "Lapangan Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
                        contentCardLayout.show(contentPanel, "C_FIELDS");
                        return;
                    }
                    selectedCustomerField = field;
                    slotSelectionPanel.setPricePerHour(field.getPricePerHour());
                    searchAvailableSlots();
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Data lapangan tidak dapat dimuat: " + cause.getMessage(),
                            "Database", JOptionPane.ERROR_MESSAGE);
                    contentCardLayout.show(contentPanel, "C_FIELDS");
                }
            }
        };
        worker.execute();
    }

    private String[] toCustomerFieldDetail(Field field) {
        return new String[]{
                String.valueOf(field.getId()),
                field.getName(),
                field.getSportType(),
                String.format(Locale.forLanguageTag("id-ID"), "%.0f", field.getPricePerHour()),
                field.getOpeningTime() == null ? "" : field.getOpeningTime(),
                field.getClosingTime() == null ? "" : field.getClosingTime(),
                field.getDescription() == null ? "" : field.getDescription(),
                field.getFacilities() == null ? "" : field.getFacilities(),
                field.getLocation() == null ? "" : field.getLocation(),
                field.getSurfaceType() == null ? "" : field.getSurfaceType(),
                field.getPhotoPath(),
                field.getStatus()
        };
    }

    private void searchAvailableSlots() {
        String fieldId = slotSelectionPanel.getSelectedFieldId();
        String date = slotSelectionPanel.getSelectedDate();

        if (fieldId == null || date == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Pilih lapangan dan tanggal terlebih dahulu."
            );
            return;
        }

        Field field = selectedCustomerField;
        if (field == null || field.getId() != Long.parseLong(fieldId)) {
            JOptionPane.showMessageDialog(this, "Data lapangan belum dimuat. Silakan pilih kembali.");
            return;
        }
        long searchVersion = ++slotSearchVersion;
        java.time.LocalDate localDate = slotSelectionPanel.getSelectedLocalDate();
        if (localDate == null) return;

        SwingWorker<List<com.sportfield.model.ScheduleSlot>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<com.sportfield.model.ScheduleSlot> doInBackground() throws Exception {
                return scheduleService.findSlots(Long.parseLong(fieldId), localDate);
            }

            @Override
            protected void done() {
                if (searchVersion != slotSearchVersion
                        || !fieldId.equals(slotSelectionPanel.getSelectedFieldId())
                        || field != selectedCustomerField) return;
                boolean[] available = new boolean[14];
                try {
                    List<com.sportfield.model.ScheduleSlot> slots = get();
                    if (slots.isEmpty()) {
                        slotSelectionPanel.setSlots(field.getName(),
                                date + " (Jadwal belum tersedia)", available);
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Jadwal belum tersedia untuk tanggal ini.",
                                "Jadwal", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    java.util.Arrays.fill(available, false);
                    for (com.sportfield.model.ScheduleSlot slot : slots) {
                        if (!"AVAILABLE".equalsIgnoreCase(slot.getStatus())) continue;
                        int from = Math.max(0, slot.getStartTime().getHour() - 8);
                        int to = Math.min(14, slot.getEndTime().getHour() - 8);
                        for (int i = from; i < to; i++) available[i] = true;
                    }
                    slotSelectionPanel.setPricePerHour(field.getPricePerHour());
                    slotSelectionPanel.setSlots(field.getName(), date, available);
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    slotSelectionPanel.setSlots(field.getName(),
                            date + " (Jadwal belum tersedia)", available);
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Jadwal tidak dapat dimuat: " + cause.getMessage(),
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshCustomerFieldCatalog() {
        fieldListPanel.refreshFromDatabase();
        long requestVersion = ++customerCatalogVersion;
        SwingWorker<List<Field>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Field> doInBackground() throws Exception {
                return fieldService.findAllActiveFields();
            }

            @Override
            protected void done() {
                if (requestVersion != customerCatalogVersion) return;
                try {
                    List<Field> fields = get();
                    String[][] recommended = new String[fields.size()][8];
                    String[] names = new String[fields.size()];
                    String[] ids = new String[fields.size()];
                    for (int i = 0; i < fields.size(); i++) {
                        Field field = fields.get(i);
                        recommended[i] = new String[]{
                                String.valueOf(field.getId()),
                                field.getName(),
                                field.getSportType(),
                                String.format(Locale.ROOT, "%.0f", field.getPricePerHour()),
                                field.getOpeningTime() == null ? "" : field.getOpeningTime(),
                                field.getClosingTime() == null ? "" : field.getClosingTime(),
                                field.getDescription() == null ? "" : field.getDescription(),
                                field.getPhotoPath() == null ? "" : field.getPhotoPath()
                        };
                        names[i] = field.getName();
                        ids[i] = String.valueOf(field.getId());
                    }
                    slotSelectionPanel.setFieldOptions(names, ids);
                    if (customerDashboard != null) {
                        customerDashboard.setRecommendedFields(recommended);
                    }
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Rekomendasi lapangan tidak dapat dimuat: " + cause.getMessage(),
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshAdminReservationsFromDatabase() {
        SwingWorker<List<com.sportfield.model.Reservation>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<com.sportfield.model.Reservation> doInBackground() throws Exception {
                return reservationService.findAll();
            }

            @Override
            protected void done() {
                try {
                    customerReservations.clear();
                    for (com.sportfield.model.Reservation reservation : get()) {
                        String start = reservation.getStartTime() == null ? "-" :
                                String.format("%02d:%02d-%02d:%02d",
                                        reservation.getStartTime().getHour(),
                                        reservation.getStartTime().getMinute(),
                                        reservation.getEndTime().getHour(),
                                        reservation.getEndTime().getMinute());
                        customerReservations.add(new String[]{
                                reservation.getBookingCode(),
                                String.valueOf(reservation.getFieldId()),
                                reservation.getFieldName(),
                                reservation.getBookingDate().toString(),
                                start,
                                String.valueOf(reservation.getDurationHours()),
                                String.valueOf(reservation.getTotalAmount()),
                                reservation.getStatus(),
                                reservation.getPaymentStatus(),
                                reservation.getPaymentMethod(),
                                reservation.getCustomerName()
                        });
                    }
                    refreshAdminReservations();
                    refreshAdminDashboardData();
                    refreshPaymentData();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Data reservasi admin tidak dapat dimuat.",
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshPaymentData() {
        SwingWorker<List<String[]>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<String[]> doInBackground() throws Exception {
                return paymentService.findAll();
            }

            @Override
            protected void done() {
                try {
                    refreshReportData();
                } catch (Exception ignored) {
                }
            }
        };
        worker.execute();
    }

    private void refreshReportData() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                LocalDate first = LocalDate.now().withDayOfMonth(1);
                LocalDate last = LocalDate.now();
                double paid = reportService.totalPaidRevenue(first, last);
                List<String[]> transactions = reportService.reportTransactions(first, last);
                SwingUtilities.invokeLater(() -> {
                    reportPanel.setStats(transactions.size(),
                            paid,
                            transactions.stream().filter(r -> "PAID".equals(r[6])).count());
                    String[][] rows = transactions.toArray(new String[0][]);
                    reportPanel.setReportData(rows);
                });
                return null;
            }

            @Override
            protected void done() {
            }
        };
        worker.execute();
    }

    private void refreshAdminReservations() {
        if (adminReservationPanel == null) return;
        String[][] rows = new String[customerReservations.size()][9];
        for (int i=0;i<customerReservations.size();i++) {
            String[] r=customerReservations.get(customerReservations.size()-1-i);
            String customer = r.length > 10 ? r[10] : "Pelanggan";
            rows[i]=new String[]{r[0],customer,r[2],r[3],r[4],r[5]+" jam",
                "Rp "+String.format("%,.0f",Double.parseDouble(r[6])),r[7],r[8]};
        }
        adminReservationPanel.setReservations(rows);
    }

    private void prepareReservation() {
        String fieldId = slotSelectionPanel.getSelectedFieldId();
        int[] slots = slotSelectionPanel.getSelectedSlotIndices();
        String date = slotSelectionPanel.getSelectedDate();
        Field field = selectedCustomerField;

        if (field == null || fieldId == null || field.getId() != Long.parseLong(fieldId)
                || !field.isActive() || field.getPricePerHour() <= 0) {
            JOptionPane.showMessageDialog(this,
                    "Lapangan ini tidak tersedia. Silakan pilih lapangan lain.",
                    "Lapangan Tidak Tersedia", JOptionPane.WARNING_MESSAGE);
            fieldListPanel.refreshFromDatabase();
            return;
        }
        if (slots.length == 0 || date == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Pilih minimal satu slot waktu."
            );
            return;
        }

        for (int i = 1; i < slots.length; i++) {
            if (slots[i] != slots[i - 1] + 1) {
                JOptionPane.showMessageDialog(
                        this,
                        "Slot harus berurutan."
                );
                return;
            }
        }

        int start = 8 + slots[0];
        int end = start + slots.length;

        String time = String.format(
                "%02d:00-%02d:00",
                start,
                end
        );

        double rate = field.getPricePerHour();
        double total = rate * slots.length;

        pendingReservation = new String[]{
            "",
            fieldId,
            field.getName(),
            date,
            time,
            String.valueOf(slots.length),
            String.valueOf(total),
            "MENUNGGU_PEMBAYARAN",
            "BELUM_DIBAYAR",
            "",
            currentCustomerName
        };

        reservationFormPanel.setReservationDetails(
                field.getName(),
                field.getSportType(),
                date,
                time,
                slots.length,
                rate,
                0,
                total
        );

        contentCardLayout.show(contentPanel, "C_RESERVATION");
    }

    // Konfirmasi reservasi dan pembayaran
    private void confirmCustomerReservation() {
        if (pendingReservation == null) return;
        String selectedMethod = reservationFormPanel.getSelectedPaymentMethod();
        String method = "TRANSFER".equals(selectedMethod) ? "BANK_TRANSFER"
                : "QRIS".equals(selectedMethod) ? "QRIS" : "CASH";
        pendingReservation[9] = method;

        SwingWorker<com.sportfield.model.Reservation, Void> worker = new SwingWorker<>() {
            @Override
            protected com.sportfield.model.Reservation doInBackground() throws Exception {
                long fieldId = Long.parseLong(pendingReservation[1]);
                java.time.LocalDate date = slotSelectionPanel.getSelectedLocalDate();
                String[] time = pendingReservation[4].split("-");
                java.time.LocalTime start = java.time.LocalTime.parse(time[0]);
                int duration = Integer.parseInt(pendingReservation[5]);
                return reservationService.create(
                        currentUserId, fieldId, date, start, duration, method);
            }

            @Override
            protected void done() {
                try {
                    com.sportfield.model.Reservation reservation = get();
                    pendingReservation[0] = reservation.getBookingCode();
                    pendingReservation[7] = "PENDING_PAYMENT";
                    pendingReservation[8] = reservation.getPaymentStatus();

                    customerReservations.clear();
                    refreshCustomerReservationsFromDatabase();
                    refreshCustomerHistory();

                    if (!"CASH".equals(method)) {
                        paymentPanel.setPaymentDetails(
                                "TXN-" + reservation.getId(),
                                pendingReservation[2],
                                pendingReservation[3],
                                pendingReservation[4],
                                method,
                                reservation.getTotalAmount(),
                                java.time.LocalDateTime.now().toString().replace("T", " ").substring(0, 19));
                        contentCardLayout.show(contentPanel, "C_PAYMENT");
                    } else {
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Reservasi berhasil dibuat dan menunggu pembayaran tunai.",
                                "Reservasi Berhasil", JOptionPane.INFORMATION_MESSAGE);
                        sidebar.setSelected(2);
                        contentCardLayout.show(contentPanel, "C_HISTORY");
                    }
                    pendingReservation = null;
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Booking gagal: " + (cause.getMessage() == null
                                    ? "Slot tidak tersedia." : cause.getMessage()),
                            "Booking", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    // Membuka halaman UI ubah metode pembayaran
    private void changePaymentMethod(String id) {
        for (String[] r : customerReservations) {
            if (r[0].equals(id)) {

                // Hanya reservasi yang belum dibayar yang dapat diubah
                if (!"MENUNGGU_PEMBAYARAN".equals(r[7])
                        || !"BELUM_DIBAYAR".equals(r[8])) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Metode pembayaran hanya dapat diubah "
                            + "untuk reservasi yang belum dibayar."
                    );
                    return;
                }

                editingReservationId = id;

                changePaymentPanel.setReservationDetails(
                        r[0],
                        r[2],
                        r[3],
                        r[4],
                        r[9],
                        Double.parseDouble(r[6])
                );

                contentCardLayout.show(contentPanel, "C_CHANGE_PAYMENT");
                return;
            }
        }
    }

    // Konfirmasi metode pembayaran yang baru dipilih
    private void confirmChangedPaymentMethod(String method) {
        if (editingReservationId == null) return;

        for (String[] r : customerReservations) {
            if (r[0].equals(editingReservationId)) {

                // Pastikan reservasi masih belum dibayar
                if (!"MENUNGGU_PEMBAYARAN".equals(r[7])
                        || !"BELUM_DIBAYAR".equals(r[8])) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Reservasi ini sudah tidak dapat diubah."
                    );

                    editingReservationId = null;
                    refreshCustomerHistory();
                    contentCardLayout.show(contentPanel, "C_HISTORY");
                    return;
                }

                r[9] = method;

                if ("TRANSFER".equals(method)) {

                    // Simulasi transfer langsung berhasil
                    r[7] = "DIKONFIRMASI";
                    r[8] = "LUNAS";

                    paymentPanel.setPaymentDetails(
                            "TXN-" + System.currentTimeMillis(),
                            r[2],
                            r[3],
                            r[4],
                            "TRANSFER",
                            Double.parseDouble(r[6]),
                            java.time.LocalDateTime.now()
                                    .toString().replace("T", " ")
                                    .substring(0, 19)
                    );

                    editingReservationId = null;

                    refreshCustomerHistory();
                    contentCardLayout.show(contentPanel, "C_PAYMENT");

                } else {

                    // Tunai tetap menunggu pembayaran di kasir
                    r[7] = "MENUNGGU_PEMBAYARAN";
                    r[8] = "BELUM_DIBAYAR";

                    editingReservationId = null;

                    refreshCustomerHistory();
                    sidebar.setSelected(2);
                    contentCardLayout.show(contentPanel, "C_HISTORY");
                }

                return;
            }
        }

        editingReservationId = null;
        refreshCustomerHistory();
        contentCardLayout.show(contentPanel, "C_HISTORY");
    }

    private void cancelReservation(String id) {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Batalkan reservasi " + id + "?",
                "Konfirmasi Pembatalan",
                JOptionPane.YES_NO_OPTION
        );

        if (choice != JOptionPane.YES_OPTION) return;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                String numericCode = id;
                for (String[] r : customerReservations) {
                    if (r[0].equals(id)) {
                        // Booking code is mapped back to numeric id through DB by code
                        com.sportfield.model.Reservation found = reservationService.findByCustomer(currentUserId)
                                .stream().filter(v -> v.getBookingCode().equals(id)).findFirst().orElse(null);
                        if (found != null) reservationService.requestCancellation(found.getId());
                        break;
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    refreshCustomerReservationsFromDatabase();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Permintaan pembatalan dikirim ke Admin.",
                            "Pembatalan", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Gagal mengajukan pembatalan.",
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshCustomerReservationsFromDatabase() {
        SwingWorker<List<com.sportfield.model.Reservation>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<com.sportfield.model.Reservation> doInBackground() throws Exception {
                return reservationService.findByCustomer(currentUserId);
            }

            @Override
            protected void done() {
                try {
                    customerReservations.clear();
                    for (com.sportfield.model.Reservation reservation : get()) {
                        String start = reservation.getStartTime() == null ? "-" :
                                String.format("%02d:%02d-%02d:%02d",
                                        reservation.getStartTime().getHour(),
                                        reservation.getStartTime().getMinute(),
                                        reservation.getEndTime().getHour(),
                                        reservation.getEndTime().getMinute());
                        customerReservations.add(new String[]{
                                reservation.getBookingCode(),
                                String.valueOf(reservation.getFieldId()),
                                reservation.getFieldName(),
                                reservation.getBookingDate().toString(),
                                start,
                                String.valueOf(reservation.getDurationHours()),
                                String.valueOf(reservation.getTotalAmount()),
                                reservation.getStatus(),
                                reservation.getPaymentStatus(),
                                reservation.getPaymentMethod(),
                                reservation.getCustomerName()
                        });
                    }
                    refreshCustomerHistory();
                    refreshAdminReservations();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Riwayat reservasi tidak dapat dimuat.",
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshCustomerHistory() {
        String[][] rows = new String[customerReservations.size()][8];

        for (int i = 0; i < customerReservations.size(); i++) {
            String[] r = customerReservations.get(i);

            rows[i] = new String[]{
                r[0],
                r[2],
                r[3],
                r[4],
                r[5],
                String.format(
                        "%,.0f",
                        Double.parseDouble(r[6])
                ),
                r[7],
                r[8]
            };
        }

        historyPanel.setReservations(rows);
        refreshCustomerDashboard();
    }

    private void refreshCustomerDashboard() {
        if (customerDashboard == null) return;
        int active = 0;
        int waiting = 0;
        String[][] recent = new String[customerReservations.size()][4];
        for (int i = 0; i < customerReservations.size(); i++) {
            String[] r = customerReservations.get(customerReservations.size() - 1 - i);
            if (!"DIBATALKAN".equals(r[7]) && !"SELESAI".equals(r[7])) active++;
            if ("BELUM_DIBAYAR".equals(r[8]) || "MENUNGGU_VERIFIKASI".equals(r[8])) waiting++;
            recent[i] = new String[]{r[2], r[3], r[4], r[7]};
        }
        customerDashboard.setStats(active, customerReservations.size(), waiting);
        customerDashboard.setRecentReservations(recent);
        refreshAdminReservations();
    }

    // NAVIGATION

    private void showAuth() {
        loginPanel.clearFields();
        rootLayout.show(rootPanel, "AUTH");
    }

    private void showCustomerDashboard(String name) {
        loginPanel.clearFields();
        refreshCustomerReservationsFromDatabase();
        fieldListPanel.refreshFromDatabase();

        customerDashboard = new CustomerDashboard(name);
        refreshCustomerDashboard();

        customerDashboard.setOnAction(actionIndex -> {
            switch (actionIndex) {
                case 0:
                    sidebar.setSelected(1);
                    contentCardLayout.show(contentPanel, "C_FIELDS");
                    break;

                case 1:
                case 2:
                    sidebar.setSelected(1);
                    contentCardLayout.show(contentPanel, "C_FIELDS");
                    break;

                case 3:
                    sidebar.setSelected(2);
                    contentCardLayout.show(contentPanel, "C_HISTORY");
                    break;
                default:
                    if (actionIndex >= 10 && actionIndex <= 13) {
                        String[] sports = {"Badminton", "Futsal", "Basketball", "Tennis"};
                        fieldListPanel.selectSport(sports[actionIndex - 10]);
                        sidebar.setSelected(1);
                        contentCardLayout.show(contentPanel, "C_FIELDS");
                    }
                    break;
            }
        });

        // Rekomendasi lapangan di Home
        refreshCustomerFieldCatalog();

        customerDashboard.setOnBookField(this::loadCustomerFieldDetail);

        // Replace dashboard panel
        contentPanel.add(customerDashboard, "C_DASHBOARD");

        sidebar.build("CUSTOMER", name, index -> {
            String[] pages = {
                "C_DASHBOARD",
                "C_FIELDS",
                "C_HISTORY"
            };

            if (index < pages.length) {
                if (index == 1) fieldListPanel.refreshFromDatabase();
                contentCardLayout.show(contentPanel, pages[index]);
            }
        }, this::logout);

        contentCardLayout.show(contentPanel, "C_DASHBOARD");
        customerDashboard.scrollToTop();
        rootLayout.show(rootPanel, "MAIN");
    }

    private void showAdminDashboard(String name) {
        loginPanel.clearFields();
        refreshAdminReservationsFromDatabase();
        refreshAdminFieldsFromDatabase();

        sidebar.build("ADMIN", name, index -> {
            String[] pages = {
                "A_DASHBOARD",
                "A_FIELDS",
                "A_CATEGORIES",
                "A_SCHEDULE",
                "A_RESERVATIONS",
                "A_PAYMENTS",
                "A_USERS",
                "A_REPORT"
            };

            if (index < pages.length) {
                contentCardLayout.show(contentPanel, pages[index]);
                if (index == 2) manageCategoryPanel.refresh();
                if (index == 5) paymentVerificationPanel.refresh();
                if (index == 6) manageUserPanel.refresh();
            }
        }, this::logout);

        contentCardLayout.show(contentPanel, "A_DASHBOARD");
        rootLayout.show(rootPanel, "MAIN");
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Apakah Anda yakin ingin keluar?",
                "Konfirmasi Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            showAuth();
        }
    }

    private void loadScheduleForSelectedField() {
        if (manageSchedulePanel == null) return;
        String id = manageSchedulePanel.getSelectedFieldId();
        Map<String, String[]> weekly = schedulesByField.get(id);
        if (weekly == null) {
            manageSchedulePanel.setScheduleRows(new String[0][0]);
            return;
        }
        String[][] rows = new String[weekly.size()][3];
        int i=0;
        for (Map.Entry<String,String[]> e : weekly.entrySet()) rows[i++]=new String[]{e.getKey(),e.getValue()[0],e.getValue()[1]};
        manageSchedulePanel.setScheduleRows(rows);
    }

    private void refreshAdminFieldsFromDatabase() {
        SwingWorker<List<Field>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Field> doInBackground() throws Exception {
                return fieldService.findAllFields();
            }

            @Override
            protected void done() {
                try {
                    adminFieldData.clear();
                    for (Field field : get()) {
                        adminFieldData.add(new String[]{
                                String.valueOf(field.getId()),
                                field.getName(),
                                field.getSportType(),
                                String.format(Locale.forLanguageTag("id-ID"), "%,.0f",
                                        field.getPricePerHour()),
                                field.getOpeningTime() == null ? "" : field.getOpeningTime(),
                                field.getClosingTime() == null ? "" : field.getClosingTime(),
                                field.isActive() ? "Tersedia" : "Tidak Tersedia",
                                field.getPhotoPath() == null ? "" : field.getPhotoPath(),
                                field.getLocation() == null ? "" : field.getLocation(),
                                field.getDescription() == null ? "" : field.getDescription(),
                                field.getSurfaceType() == null ? "" : field.getSurfaceType(),
                                field.getFacilities() == null ? "" : field.getFacilities()
                        });
                    }
                    refreshAdminFields();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Data lapangan tidak dapat dimuat dari database.",
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void refreshAdminFields() {
        manageFieldPanel.setFields(adminFieldData.toArray(new String[0][]));
        String[] names = new String[adminFieldData.size()];
        String[] ids = new String[adminFieldData.size()];
        for (int i = 0; i < adminFieldData.size(); i++) {
            String[] row = adminFieldData.get(i);
            ids[i] = row[ManageFieldPanel.F_ID];
            names[i] = row[ManageFieldPanel.F_NAMA];
        }
        manageSchedulePanel.setFieldOptions(names, ids);
        loadScheduleForSelectedField();
        refreshCustomerFieldCatalog();
        refreshAdminDashboardData();
    }

    private void refreshAdminDashboardData() {
        if (adminDashboard == null) return;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                int fields = reportService.countActiveFields();
                int today = reportService.countReservationsToday();
                int waiting = reportService.countWaitingPayments();
                double revenue = reportService.totalPaidRevenue(
                        java.time.LocalDate.now().withDayOfMonth(1),
                        java.time.LocalDate.now());
                java.util.List<String[]> recent = reportService.recentReservations(5);
                SwingUtilities.invokeLater(() -> {
                    adminDashboard.setStats(fields, today, waiting, revenue);
                    adminDashboard.setRecentReservations(
                            recent.toArray(new String[0][]));
                });
                return null;
            }
        };
        worker.execute();
    }

    private String generateFieldId() {
        int number = 1;

        while (true) {
            String id = String.format("f-%03d", number);
            boolean exists = false;

            for (String[] row : adminFieldData) {
                if (row[ManageFieldPanel.F_ID].equals(id)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) return id;
            number++;
        }
    }
}
