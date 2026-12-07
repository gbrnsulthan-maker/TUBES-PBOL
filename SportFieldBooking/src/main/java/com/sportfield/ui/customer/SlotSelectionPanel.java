package com.sportfield.ui.customer;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class SlotSelectionPanel extends JPanel {

    private List<SportField> fields = List.of();
    private boolean updatingFields;
    private boolean[] slotAvailability;
    private final List<Integer> selectedSlots = new ArrayList<>();
    private long pricePerHour = 0;
    private LocalDate selectedDate = LocalDate.now();
    private YearMonth shownMonth = YearMonth.now();
    private SportField selectedField;

    private Runnable onSearch;
    private Runnable onBook;

    private final JPanel courtCardsPanel = new JPanel(new GridLayout(0, 2, 16, 16));
    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
    private final JPanel dayGrid = new JPanel(new GridLayout(7, 7, 4, 4));
    private final JPanel slotGridPanel = new JPanel(new GridLayout(0, 4, 12, 12));
    private final JLabel emptyLabel = new JLabel("Pilih lapangan dan tanggal untuk melihat slot");
    private final RoundedButton bookButton = new RoundedButton("Lanjutkan Reservasi", RoundedButton.Style.PRIMARY);
    private final JLabel summaryFieldLabel = new JLabel("—");
    private final JLabel summaryDateLabel = new JLabel("—");
    private final JLabel summaryDurationLabel = new JLabel("—");
    private final JLabel summaryPriceLabel = new JLabel("—");
    private final JLabel summarySlotListLabel = new JLabel("—");
    private final JLabel photoLabel = new JLabel();

    private int totalSlots = 14;
    private int startHour = 8;
    private static final int MAX_CONSECUTIVE = 3;
    private String[] slotLabels = new String[totalSlots];

    {
        for (int i = 0; i < totalSlots; i++) {
            int startH = startHour + i;
            int endH = startH + 1;
            slotLabels[i] = String.format("%02d:00 - %02d:00", startH, endH);
        }
    }

    public SlotSelectionPanel() {
        setLayout(new BorderLayout(24, 0));
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(32, 32, 32, 32));

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setOpaque(false);

        JScrollPane leftScroll = new JScrollPane(createLeftContent());
        leftScroll.setBorder(null);
        leftScroll.setOpaque(false);
        leftScroll.getViewport().setOpaque(false);
        leftScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        leftScroll.getVerticalScrollBar().setUnitIncrement(16);
        leftPanel.add(leftScroll, BorderLayout.CENTER);

        add(leftPanel, BorderLayout.CENTER);
        add(createRightPanel(), BorderLayout.EAST);
    }

    private JPanel createLeftContent() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel titleLabel = new JLabel("Cari Jadwal");
        titleLabel.setFont(Theme.FONT_TITLE);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(titleLabel);
        content.add(Box.createVerticalStrut(6));

        JLabel subtitleLabel = new JLabel("Pilih lapangan, tanggal, dan slot untuk reservasi");
        subtitleLabel.setFont(Theme.FONT_BODY);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(subtitleLabel);
        content.add(Box.createVerticalStrut(24));

        JLabel courtTitle = new JLabel("Pilih Lapangan");
        courtTitle.setFont(Theme.FONT_SUBTITLE);
        courtTitle.setForeground(Theme.TEXT_PRIMARY);
        courtTitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(courtTitle);
        content.add(Box.createVerticalStrut(12));

        courtCardsPanel.setOpaque(false);
        courtCardsPanel.setAlignmentX(LEFT_ALIGNMENT);
        courtCardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        content.add(courtCardsPanel);
        content.add(Box.createVerticalStrut(24));

        JLabel calendarTitle = new JLabel("Pilih Tanggal");
        calendarTitle.setFont(Theme.FONT_SUBTITLE);
        calendarTitle.setForeground(Theme.TEXT_PRIMARY);
        calendarTitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(calendarTitle);
        content.add(Box.createVerticalStrut(12));

        JPanel calendarHeader = new JPanel(new BorderLayout(12, 0));
        calendarHeader.setOpaque(false);
        monthLabel.setText("");
        monthLabel.setFont(Theme.FONT_BODY);
        monthLabel.setForeground(Theme.TEXT_PRIMARY);

        RoundedButton prevMonth = new RoundedButton("<", RoundedButton.Style.OUTLINE);
        RoundedButton nextMonth = new RoundedButton(">", RoundedButton.Style.OUTLINE);
        prevMonth.setPreferredSize(new Dimension(36, 32));
        nextMonth.setPreferredSize(new Dimension(36, 32));
        prevMonth.addActionListener(e -> {
            if (shownMonth.isAfter(YearMonth.now())) {
                shownMonth = shownMonth.minusMonths(1);
                rebuildCalendar();
            }
        });
        nextMonth.addActionListener(e -> {
            shownMonth = shownMonth.plusMonths(1);
            rebuildCalendar();
        });

        calendarHeader.add(prevMonth, BorderLayout.WEST);
        calendarHeader.add(monthLabel, BorderLayout.CENTER);
        calendarHeader.add(nextMonth, BorderLayout.EAST);
        calendarHeader.setAlignmentX(LEFT_ALIGNMENT);
        calendarHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        content.add(calendarHeader);
        content.add(Box.createVerticalStrut(12));

        dayGrid.setOpaque(false);
        dayGrid.setAlignmentX(LEFT_ALIGNMENT);
        dayGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));
        content.add(dayGrid);
        rebuildCalendar();
        content.add(Box.createVerticalStrut(24));

        emptyLabel.setFont(Theme.FONT_BODY);
        emptyLabel.setForeground(Theme.TEXT_SECONDARY);
        emptyLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(emptyLabel);
        content.add(Box.createVerticalStrut(12));

        JLabel slotTitle = new JLabel("Pilih Slot Waktu");
        slotTitle.setFont(Theme.FONT_SUBTITLE);
        slotTitle.setForeground(Theme.TEXT_PRIMARY);
        slotTitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(slotTitle);
        content.add(Box.createVerticalStrut(12));

        slotGridPanel.setOpaque(false);
        slotGridPanel.setAlignmentX(LEFT_ALIGNMENT);
        slotGridPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        content.add(slotGridPanel);

        return content;
    }

    private JPanel createRightPanel() {
        CardPanel rightPanel = new CardPanel(16, true, true);
        rightPanel.setLayout(new BorderLayout());
        rightPanel.setBorder(new EmptyBorder(24, 24, 24, 24));
        rightPanel.setPreferredSize(new Dimension(380, 650));
        rightPanel.setMinimumSize(new Dimension(300, 500));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel detailTitle = new JLabel("Ringkasan reservasi");
        detailTitle.setFont(Theme.FONT_SUBTITLE);
        detailTitle.setForeground(Theme.TEXT_PRIMARY);
        detailTitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(detailTitle);
        content.add(Box.createVerticalStrut(16));

        photoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        photoLabel.setAlignmentX(LEFT_ALIGNMENT);
        photoLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        content.add(photoLabel);
        content.add(Box.createVerticalStrut(20));

        summaryFieldLabel.setFont(Theme.FONT_HEADING.deriveFont(18f));
        summaryFieldLabel.setForeground(Theme.TEXT_PRIMARY);
        summaryFieldLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(summaryFieldLabel);
        content.add(Box.createVerticalStrut(10));

        JLabel dateLabel = new JLabel("Tanggal bermain");
        dateLabel.setFont(Theme.FONT_SMALL);
        dateLabel.setForeground(Theme.TEXT_SECONDARY);
        dateLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(dateLabel);

        summaryDateLabel.setFont(Theme.FONT_BODY);
        summaryDateLabel.setForeground(Theme.TEXT_PRIMARY);
        summaryDateLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(summaryDateLabel);
        content.add(Box.createVerticalStrut(14));

        JLabel timeLabel = new JLabel("Jam yang dipilih");
        timeLabel.setFont(Theme.FONT_SMALL);
        timeLabel.setForeground(Theme.TEXT_SECONDARY);
        timeLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(timeLabel);

        summarySlotListLabel.setFont(Theme.FONT_BODY);
        summarySlotListLabel.setForeground(Theme.TEXT_PRIMARY);
        summarySlotListLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(summarySlotListLabel);
        content.add(Box.createVerticalStrut(14));

        JLabel durationLabel = new JLabel("Durasi");
        durationLabel.setFont(Theme.FONT_SMALL);
        durationLabel.setForeground(Theme.TEXT_SECONDARY);
        durationLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(durationLabel);

        summaryDurationLabel.setFont(Theme.FONT_BODY);
        summaryDurationLabel.setForeground(Theme.TEXT_PRIMARY);
        summaryDurationLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(summaryDurationLabel);
        content.add(Box.createVerticalStrut(14));

        JLabel totalLabel = new JLabel("Total biaya");
        totalLabel.setFont(Theme.FONT_SMALL);
        totalLabel.setForeground(Theme.TEXT_SECONDARY);
        totalLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(totalLabel);

        summaryPriceLabel.setFont(Theme.FONT_TITLE.deriveFont(28f));
        summaryPriceLabel.setForeground(Theme.PRIMARY);
        summaryPriceLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(summaryPriceLabel);
        content.add(Box.createVerticalStrut(24));

        bookButton.setPreferredSize(new Dimension(0, 48));
        bookButton.setAlignmentX(LEFT_ALIGNMENT);
        bookButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        bookButton.setEnabled(false);
        bookButton.addActionListener(e -> {
            if (onBook != null) onBook.run();
        });
        content.add(bookButton);

        JScrollPane scrollContent = new JScrollPane(content);
        scrollContent.setBorder(null);
        scrollContent.setOpaque(false);
        scrollContent.getViewport().setOpaque(false);
        scrollContent.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollContent.getVerticalScrollBar().setUnitIncrement(12);

        rightPanel.add(scrollContent, BorderLayout.CENTER);
        return rightPanel;
    }

    public void setFieldOptions(List<SportField> fields) {
        String selectedId = getSelectedFieldId();
        updatingFields = true;
        this.fields = List.copyOf(fields);
        courtCardsPanel.removeAll();

        for (SportField field : fields) {
            courtCardsPanel.add(createCourtCard(field));
        }

        setSelectedFieldId(selectedId);
        courtCardsPanel.revalidate();
        courtCardsPanel.repaint();
        updatingFields = false;
        clearSlots();
    }

    private JPanel createCourtCard(SportField field) {
        CardPanel card = new CardPanel(12, false, true);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(12, 12, 12, 12));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setPreferredSize(new Dimension(140, 100));

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JLabel nameLabel = new JLabel(field.name());
        nameLabel.setFont(Theme.FONT_HEADING.deriveFont(13f));
        nameLabel.setForeground(Theme.TEXT_PRIMARY);
        nameLabel.setAlignmentX(LEFT_ALIGNMENT);
        body.add(nameLabel);
        body.add(Box.createVerticalStrut(4));

        JLabel typeLabel = new JLabel(FieldVisuals.capitalize(field.type().name()));
        typeLabel.setFont(Theme.FONT_SMALL);
        typeLabel.setForeground(Theme.TEXT_SECONDARY);
        typeLabel.setAlignmentX(LEFT_ALIGNMENT);
        body.add(typeLabel);
        body.add(Box.createVerticalStrut(6));

        JLabel priceLabel = new JLabel("Rp " + DisplayFormat.money(field.hourlyRate()) + "/jam");
        priceLabel.setFont(Theme.FONT_BODY);
        priceLabel.setForeground(Theme.PRIMARY);
        priceLabel.setAlignmentX(LEFT_ALIGNMENT);
        body.add(priceLabel);

        card.add(body, BorderLayout.CENTER);
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                selectCourtCard(field);
            }
        });

        return card;
    }

    private void selectCourtCard(SportField field) {
        selectedField = field;
        clearSlots();
        if (!updatingFields && onSearch != null) onSearch.run();
    }

    public void clearSlots() {
        selectedSlots.clear();
        slotAvailability = null;
        slotGridPanel.removeAll();
        updateSummary();
    }

    public void setSelectedDate(LocalDate date) {
        selectedDate = date;
        shownMonth = YearMonth.from(date);
        clearSlots();
        rebuildCalendar();
    }

    public void setSlots(SportField field, LocalDate date, boolean[] available) {
        startHour = field.opening().getHour();
        totalSlots = available.length;
        pricePerHour = field.hourlyRate();
        slotLabels = new String[totalSlots];
        for (int i = 0; i < totalSlots; i++)
            slotLabels[i] = String.format("%02d:00 - %02d:00", startHour + i, startHour + i + 1);
        this.slotAvailability = available;
        this.selectedSlots.clear();

        slotGridPanel.removeAll();
        for (int i = 0; i < totalSlots; i++) {
            final int idx = i;
            if (available != null && i < available.length && available[i]) {
                JButton slotBtn = createSlotButton(slotLabels[i], true);
                slotBtn.addActionListener(e -> toggleSlot(idx));
                slotGridPanel.add(slotBtn);
            } else {
                JButton slotBtn = createSlotButton("Terisi", false);
                slotBtn.setEnabled(false);
                slotGridPanel.add(slotBtn);
            }
        }

        updateSummary();
        slotGridPanel.revalidate();
        slotGridPanel.repaint();
    }

    public String getSelectedFieldId() {
        return selectedField != null ? selectedField.id() : null;
    }

    public void setSelectedFieldId(String id) {
        for (SportField field : fields) {
            if (field.id().equals(id)) {
                selectedField = field;
                return;
            }
        }
    }

    public void selectField(String id) {
        updatingFields = true;
        setSelectedFieldId(id);
        updatingFields = false;
        if (onSearch != null) onSearch.run();
    }

    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    public String getSelectedFieldName() {
        return selectedField != null ? selectedField.name() : "";
    }

    public int getSelectedDuration() {
        return selectedSlots.size();
    }

    public int[] getSelectedSlotIndices() {
        return selectedSlots.stream().mapToInt(Integer::intValue).toArray();
    }

    public int getStartHour() {
        return startHour;
    }

    public long getPricePerHour() {
        return pricePerHour;
    }

    public void setOnSearch(Runnable onSearch) {
        this.onSearch = onSearch;
    }

    public void setOnBook(Runnable onBook) {
        this.onBook = onBook;
    }

    private void toggleSlot(int index) {
        if (selectedSlots.contains(index)) {
            selectedSlots.remove(Integer.valueOf(index));
        } else {
            if (selectedSlots.size() >= MAX_CONSECUTIVE) {
                return;
            }
            if (canAddSlot(index)) {
                selectedSlots.add(index);
                selectedSlots.sort(Integer::compareTo);
            }
        }
        refreshSlotGrid();
        updateSummary();
    }

    private boolean canAddSlot(int index) {
        if (selectedSlots.isEmpty()) return true;

        List<Integer> test = new ArrayList<>(selectedSlots);
        test.add(index);
        test.sort(Integer::compareTo);

        for (int i = 1; i < test.size(); i++) {
            if (test.get(i) - test.get(i - 1) != 1) {
                return false;
            }
        }
        return true;
    }

    private void refreshSlotGrid() {
        Component[] components = slotGridPanel.getComponents();
        for (int i = 0; i < components.length && i < totalSlots; i++) {
            if (components[i] instanceof JButton) {
                JButton btn = (JButton) components[i];
                if (!btn.isEnabled()) continue;

                if (selectedSlots.contains(i)) {
                    btn.setBackground(Theme.PRIMARY);
                    btn.setForeground(Theme.TEXT_WHITE);
                    btn.setText(slotLabels[i]);
                } else {
                    btn.setBackground(Color.WHITE);
                    btn.setForeground(Theme.TEXT_PRIMARY);
                    btn.setText(slotLabels[i]);
                }
            }
        }
        slotGridPanel.repaint();
    }

    private void updateSummary() {
        if (selectedField == null) {
            summaryFieldLabel.setText("—");
            photoLabel.setIcon(null);
        } else {
            summaryFieldLabel.setText(selectedField.name());
            BufferedImage photo = FieldVisuals.loadImageOrDefault(selectedField.photoPath(), selectedField.type().name());
            if (photo != null) {
                BufferedImage thumb = FieldVisuals.roundedCover(photo, 340, 160, 12);
                photoLabel.setIcon(new ImageIcon(thumb));
            }
        }

        summaryDateLabel.setText(selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))));

        if (selectedSlots.isEmpty()) {
            summarySlotListLabel.setText("—");
            summaryDurationLabel.setText("—");
            summaryPriceLabel.setText("—");
            bookButton.setEnabled(false);
        } else {
            StringBuilder slots = new StringBuilder();
            for (int idx : getSelectedSlotIndices()) {
                if (slots.length() > 0) slots.append(", ");
                slots.append(slotLabels[idx]);
            }
            summarySlotListLabel.setText(slots.toString());

            int duration = selectedSlots.size();
            long total = duration * pricePerHour;
            NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("id-ID"));
            summaryDurationLabel.setText(duration + " jam");
            summaryPriceLabel.setText("Rp " + nf.format(total));
            bookButton.setEnabled(true);
        }
    }

    private void rebuildCalendar() {
        Locale locale = Locale.forLanguageTag("id-ID");
        String month = shownMonth.getMonth().getDisplayName(TextStyle.FULL, locale);
        monthLabel.setText(
                month.substring(0, 1).toUpperCase(locale) + month.substring(1) + " " + shownMonth.getYear());
        dayGrid.removeAll();

        for (String day : new String[]{"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"}) {
            JLabel label = new JLabel(day, SwingConstants.CENTER);
            label.setFont(Theme.FONT_SMALL);
            label.setForeground(Theme.TEXT_SECONDARY);
            dayGrid.add(label);
        }

        LocalDate firstDay = shownMonth.atDay(1);
        int startOffset = firstDay.getDayOfWeek().getValue() - 1;
        int daysInMonth = shownMonth.lengthOfMonth();
        LocalDate today = LocalDate.now();

        for (int index = 0; index < 42; index++) {
            int dayNumber = index - startOffset + 1;
            boolean inMonth = dayNumber >= 1 && dayNumber <= daysInMonth;
            LocalDate day = inMonth ? shownMonth.atDay(dayNumber) : null;
            boolean enabled = inMonth && !day.isBefore(today);
            boolean selected = day != null && day.equals(selectedDate);

            JButton dayButton = new JButton(inMonth ? String.valueOf(dayNumber) : "") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (selected) {
                        g2.setColor(Theme.PRIMARY);
                        g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 8, 8);
                    } else if (getModel().isRollover() && isEnabled()) {
                        g2.setColor(Theme.PRIMARY_LIGHT);
                        g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 8, 8);
                    }
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            dayButton.setFont(Theme.FONT_BODY.deriveFont(selected ? Font.BOLD : Font.PLAIN));
            dayButton.setForeground(selected ? Color.WHITE : enabled ? Theme.TEXT_PRIMARY : new Color(190, 194, 200));
            dayButton.setEnabled(enabled);
            dayButton.setOpaque(false);
            dayButton.setContentAreaFilled(false);
            dayButton.setBorderPainted(false);
            dayButton.setFocusPainted(false);
            dayButton.setCursor(enabled ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            if (enabled) {
                dayButton.addActionListener(e -> {
                    selectedDate = day;
                    selectedSlots.clear();
                    rebuildCalendar();
                    if (!updatingFields && onSearch != null) onSearch.run();
                });
            }
            dayGrid.add(dayButton);
        }
        dayGrid.revalidate();
        dayGrid.repaint();
    }

    private JButton createSlotButton(String text, boolean available) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int r = 8;
                if (!isEnabled()) {
                    g2.setColor(new Color(243, 244, 246));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), r, r));
                } else {
                    g2.setColor(getBackground());
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), r, r));

                    if (getBackground().equals(Color.WHITE)) {
                        g2.setColor(new Color(200, 200, 200, 100));
                    } else {
                        g2.setColor(Theme.PRIMARY);
                    }
                    g2.setStroke(new BasicStroke(0.5f));
                    g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, r, r));
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(Theme.FONT_SMALL);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setPreferredSize(new Dimension(80, 40));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        if (available) {
            btn.setBackground(Color.WHITE);
            btn.setForeground(Theme.TEXT_PRIMARY);
        } else {
            btn.setBackground(new Color(243, 244, 246));
            btn.setForeground(Theme.TEXT_SECONDARY);
            btn.setCursor(Cursor.getDefaultCursor());
        }
        return btn;
    }
}
