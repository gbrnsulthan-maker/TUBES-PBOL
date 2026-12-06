package com.sportfield.ui.customer;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Katalog lapangan olahraga bergaya Airbnb/Playtomic: foto utama, info ringkas, pencarian & filter. */
public class FieldListPanel extends JPanel {

    private final JPanel cardsContainer;
    private final JPanel emptyStatePanel;
    private final JTextField searchField;

    private Consumer<String> onFieldSelected;
    private Consumer<String> onFilterChanged;
    private List<SportField> currentFields = List.of();
    private String selectedSport = "";

    public FieldListPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(24, Theme.PADDING_LG, 24, Theme.PADDING_LG));

        JPanel topSection = new JPanel();
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));
        topSection.setOpaque(false);
        topSection.setBorder(new EmptyBorder(0, 0, 16, 0));

        JLabel titleLabel = new JLabel("Katalog Lapangan");
        titleLabel.setFont(Theme.FONT_TITLE);
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Pilih lapangan yang sesuai untuk melihat jadwal tersedia");
        subtitleLabel.setFont(Theme.FONT_BODY);
        subtitleLabel.setForeground(Theme.TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JPanel searchRow = new JPanel(new BorderLayout(12, 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(LEFT_ALIGNMENT);
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        searchField = new JTextField();
        searchField.setFont(Theme.FONT_BODY);
        searchField.setForeground(Theme.TEXT_PRIMARY);
        searchField.putClientProperty(
                "JTextField.placeholderText", "Cari nama lapangan atau jenis olahraga...");
        searchField.setPreferredSize(new Dimension(300, 36));
        searchField
                .getDocument()
                .addDocumentListener(
                        new javax.swing.event.DocumentListener() {
                            @Override
                            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                                refreshFieldCards();
                            }

                            @Override
                            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                                refreshFieldCards();
                            }

                            @Override
                            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                                refreshFieldCards();
                            }
                        });
        searchRow.add(searchField, BorderLayout.WEST);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        filterRow.setOpaque(false);
        ButtonGroup filterGroup = new ButtonGroup();
        addSportChip(filterRow, filterGroup, "Semua", "", true);
        addSportChip(filterRow, filterGroup, "Futsal", "FUTSAL", false);
        addSportChip(filterRow, filterGroup, "Badminton", "BADMINTON", false);
        addSportChip(filterRow, filterGroup, "Basket", "BASKETBALL", false);
        addSportChip(filterRow, filterGroup, "Tennis", "TENNIS", false);
        searchRow.add(filterRow, BorderLayout.CENTER);

        topSection.add(titleLabel);
        topSection.add(Box.createVerticalStrut(4));
        topSection.add(subtitleLabel);
        topSection.add(Box.createVerticalStrut(14));
        topSection.add(searchRow);
        add(topSection, BorderLayout.NORTH);

        cardsContainer = new JPanel(new GridLayout(0, 3, 18, 18));
        cardsContainer.setOpaque(false);

        JPanel gridHolder = new JPanel(new BorderLayout());
        gridHolder.setOpaque(false);
        gridHolder.add(cardsContainer, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(gridHolder);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        emptyStatePanel = new JPanel(new GridBagLayout());
        emptyStatePanel.setOpaque(false);
        JLabel emptyLabel = new JLabel("Tidak ada lapangan yang sesuai dengan pencarian.");
        emptyLabel.setFont(Theme.FONT_BODY);
        emptyLabel.setForeground(Theme.TEXT_SECONDARY);
        emptyStatePanel.add(emptyLabel);

        JPanel centerStack = new JPanel(new CardLayout());
        centerStack.setOpaque(false);
        centerStack.add(scrollPane, "GRID");
        centerStack.add(emptyStatePanel, "EMPTY");
        add(centerStack, BorderLayout.CENTER);
    }

    private void addSportChip(
            JPanel parent, ButtonGroup group, String label, String sportCode, boolean selected) {
        JToggleButton chip = new JToggleButton(label, selected);
        chip.setFont(Theme.FONT_SMALL);
        chip.setFocusPainted(false);
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.setBorder(new EmptyBorder(6, 14, 6, 14));
        updateChipStyle(chip);
        chip.addActionListener(
                e -> {
                    selectedSport = sportCode;
                    for (int i = 0; i < parent.getComponentCount(); i++) {
                        if (parent.getComponent(i) instanceof JToggleButton b) updateChipStyle(b);
                    }
                    if (onFilterChanged != null) onFilterChanged.accept(sportCode);
                    refreshFieldCards();
                });
        group.add(chip);
        parent.add(chip);
    }

    private static void updateChipStyle(JToggleButton chip) {
        if (chip.isSelected()) {
            chip.setBackground(Theme.PRIMARY);
            chip.setForeground(Color.WHITE);
        } else {
            chip.setBackground(Theme.BG_WHITE);
            chip.setForeground(Theme.TEXT_PRIMARY);
        }
    }

    public void setFields(List<SportField> fields) {
        this.currentFields = List.copyOf(fields);
        refreshFieldCards();
    }

    public void setOnFieldSelected(Consumer<String> onSelect) {
        this.onFieldSelected = onSelect;
    }

    public void setOnFilterChanged(Consumer<String> onFilter) {
        this.onFilterChanged = onFilter;
    }

    private void refreshFieldCards() {
        cardsContainer.removeAll();
        String query =
                searchField.getText() == null
                        ? ""
                        : searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<SportField> filtered =
                currentFields.stream()
                        .filter(
                                f ->
                                        selectedSport.isEmpty()
                                                || f.type().name().equalsIgnoreCase(selectedSport))
                        .filter(
                                f ->
                                        query.isEmpty()
                                                || f.name().toLowerCase(Locale.ROOT).contains(query)
                                                || f.type().name().toLowerCase(Locale.ROOT).contains(query)
                                                || f.description().toLowerCase(Locale.ROOT).contains(query))
                        .toList();

        CardLayout cl = (CardLayout) ((JPanel) getComponent(1)).getLayout();
        if (filtered.isEmpty()) {
            cl.show((JPanel) getComponent(1), "EMPTY");
        } else {
            for (SportField f : filtered) {
                cardsContainer.add(createFieldCard(f));
            }
            cl.show((JPanel) getComponent(1), "GRID");
        }
        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    private CardPanel createFieldCard(SportField f) {
        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(10, 10, 12, 10));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel photo =
                new JLabel(FieldVisuals.thumbnail(f.photoPath(), f.type().name(), 290, 165, 8));
        photo.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(photo, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 2, 10, 2));

        JLabel name = new JLabel(f.name());
        name.setFont(Theme.FONT_HEADING);
        name.setForeground(Theme.TEXT_PRIMARY);
        name.setAlignmentX(LEFT_ALIGNMENT);

        JLabel meta =
                new JLabel(
                        FieldVisuals.capitalize(f.type().name())
                                + "  ·  "
                                + f.opening()
                                + " - "
                                + f.closing());
        meta.setFont(Theme.FONT_SMALL);
        meta.setForeground(Theme.TEXT_SECONDARY);
        meta.setAlignmentX(LEFT_ALIGNMENT);

        JLabel rate = new JLabel("Rp " + DisplayFormat.money(f.hourlyRate()) + " / jam");
        rate.setFont(new Font("Segoe UI", Font.BOLD, 14));
        rate.setForeground(Theme.TEXT_PRIMARY);
        rate.setAlignmentX(LEFT_ALIGNMENT);

        body.add(name);
        body.add(Box.createVerticalStrut(3));
        body.add(meta);
        body.add(Box.createVerticalStrut(8));
        body.add(rate);
        card.add(body, BorderLayout.CENTER);

        RoundedButton detailBtn = new RoundedButton("Lihat Detail", RoundedButton.Style.OUTLINE);
        detailBtn.setPreferredSize(new Dimension(0, 34));
        detailBtn.addActionListener(
                e -> {
                    if (onFieldSelected != null) onFieldSelected.accept(f.id());
                });
        card.add(detailBtn, BorderLayout.SOUTH);

        card.addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (onFieldSelected != null) onFieldSelected.accept(f.id());
                    }
                });
        return card;
    }
}
