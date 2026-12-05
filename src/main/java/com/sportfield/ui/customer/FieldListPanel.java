package com.sportfield.ui.customer;

import com.sportfield.model.Field;
import com.sportfield.model.FieldSearchCriteria;
import com.sportfield.service.FieldService;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.IconManager;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedTextField;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

public class FieldListPanel extends JPanel {
    private final FieldService fieldService = new FieldService();
    private final RoundedTextField searchField;
    private final JPanel categoryPanel;
    private final JScrollPane categoryScrollPane;
    private final JPanel cardsPanel;
    private final JScrollPane cardsScrollPane;
    private final JLabel countLabel;
    private int currentResultCount;
    private JLabel errorDetailLabel;
    private RoundedButton clearButton;
    private final CardLayout centerLayout;
    private final JPanel centerPanel;
    private final Timer searchTimer;
    private final List<CategoryChip> categoryChips = new ArrayList<>();
    private final List<CardImage> cardImages = new ArrayList<>();
    private SwingWorker<List<String>, Void> categoryWorker;
    private SwingWorker<List<Field>, Void> searchWorker;
    private long searchVersion;
    private Consumer<String> onFieldSelected;
    private java.util.function.BiConsumer<String, Boolean> onFieldAction;

    public FieldListPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG_MAIN);
        setBorder(new EmptyBorder(18, 24, 16, 24));

        searchField = createSearchField();

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);
        header.add(createHero());
        header.add(Box.createVerticalStrut(12));
        header.add(createSearchCard());
        header.add(Box.createVerticalStrut(8));

        categoryPanel = new JPanel();
        categoryPanel.setOpaque(false);
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.X_AXIS));
        categoryPanel.setBorder(new EmptyBorder(3, 2, 3, 2));
        categoryScrollPane = new JScrollPane(categoryPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS);
        categoryScrollPane.setBorder(null);
        categoryScrollPane.setOpaque(false);
        categoryScrollPane.getViewport().setOpaque(false);
        categoryScrollPane.getViewport().setScrollMode(JViewport.BLIT_SCROLL_MODE);
        categoryScrollPane.setPreferredSize(new Dimension(700, 56));
        categoryScrollPane.setMinimumSize(new Dimension(0, 56));
        categoryScrollPane.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        categoryScrollPane.getHorizontalScrollBar().setUnitIncrement(32);
        categoryScrollPane.addMouseWheelListener(this::scrollCategories);
        categoryScrollPane.getViewport().addMouseWheelListener(this::scrollCategories);
        categoryPanel.addMouseWheelListener(this::scrollCategories);
        categoryScrollPane.setAlignmentX(LEFT_ALIGNMENT);
        header.add(categoryScrollPane);
        header.add(Box.createVerticalStrut(10));

        JPanel resultHeader = new JPanel(new BorderLayout());
        resultHeader.setOpaque(false);
        resultHeader.setAlignmentX(LEFT_ALIGNMENT);
        resultHeader.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Jelajahi Lapangan");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Temukan tempat olahraga yang sesuai dengan pilihanmu.");
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        heading.add(title);
        heading.add(subtitle);
        resultHeader.add(heading, BorderLayout.WEST);

        countLabel = new JLabel("0 lapangan");
        countLabel.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        countLabel.setForeground(Theme.TEXT_SECONDARY);
        resultHeader.add(countLabel, BorderLayout.EAST);
        header.add(resultHeader);
        add(header, BorderLayout.NORTH);

        cardsPanel = new JPanel(new GridLayout(0, 3, 16, 16));
        cardsPanel.setOpaque(false);
        cardsScrollPane = new JScrollPane(cardsPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        cardsScrollPane.setBorder(null);
        cardsScrollPane.setOpaque(false);
        cardsScrollPane.getViewport().setOpaque(false);
        cardsScrollPane.getViewport().setBackground(Theme.BG_MAIN);
        cardsScrollPane.getVerticalScrollBar().setUnitIncrement(20);
        cardsScrollPane.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                updateGridColumns();
            }
        });

        centerLayout = new CardLayout();
        centerPanel = new JPanel(centerLayout);
        centerPanel.setOpaque(false);
        centerPanel.add(cardsScrollPane, "cards");
        centerPanel.add(createLoadingPanel(), "loading");
        centerPanel.add(createEmptyPanel(), "empty");
        centerPanel.add(createErrorPanel(), "error");
        add(centerPanel, BorderLayout.CENTER);

        searchTimer = new Timer(300, e -> runSearch());
        searchTimer.setRepeats(false);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                boolean hasText = !searchField.getText().isBlank();
                clearButton.setEnabled(hasText);
                clearButton.setVisible(hasText);
                clearButton.getParent().revalidate();
                searchTimer.restart();
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                changed();
            }
        });

        buildCategoryChips(List.of(), "Semua Olahraga");
        updateGridColumns();
    }

    private CardPanel createHero() {
        CardPanel hero = new CardPanel();
        hero.setLayout(new BorderLayout());
        hero.setBackground(new Color(231, 243, 235));
        hero.setBorder(new EmptyBorder(16, 20, 16, 20));
        hero.setAlignmentX(LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        hero.setPreferredSize(new Dimension(800, 118));

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Temukan Lapangan Favoritmu");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel description = new JLabel("Cari dan pesan lapangan olahraga dengan mudah.");
        description.setFont(Theme.FONT_BODY);
        description.setForeground(Theme.TEXT_SECONDARY);
        copy.add(title);
        copy.add(Box.createVerticalStrut(5));
        copy.add(description);
        hero.add(copy, BorderLayout.CENTER);

        JPanel illustration = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(Theme.PRIMARY);
                g2.drawRoundRect(8, 8, getWidth() - 16, getHeight() - 16, 10, 10);
                g2.drawLine(getWidth() / 2, 8, getWidth() / 2, getHeight() - 8);
                g2.drawOval(getWidth() / 2 - 15, getHeight() / 2 - 15, 30, 30);
                g2.dispose();
            }
        };
        illustration.setOpaque(false);
        illustration.setPreferredSize(new Dimension(110, 72));
        hero.add(illustration, BorderLayout.EAST);
        return hero;
    }

    private CardPanel createSearchCard() {
        CardPanel searchCard = new CardPanel();
        searchCard.setLayout(new BorderLayout(8, 0));
        searchCard.setBorder(new EmptyBorder(8, 10, 8, 10));
        searchCard.setAlignmentX(LEFT_ALIGNMENT);
        searchCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        searchCard.setPreferredSize(new Dimension(800, 64));
        searchCard.add(searchField, BorderLayout.CENTER);

        clearButton = new RoundedButton("", RoundedButton.Style.OUTLINE);
        clearButton.setIcon(IconManager.get(IconManager.Name.CLOSE, Theme.TEXT_SECONDARY, 16));
        clearButton.setPreferredSize(new Dimension(42, 46));
        clearButton.setEnabled(false);
        clearButton.setVisible(false);
        clearButton.setToolTipText("Hapus pencarian");
        clearButton.addActionListener(e -> resetSearch());
        searchCard.add(clearButton, BorderLayout.EAST);
        return searchCard;
    }

    private RoundedTextField createSearchField() {
        Icon searchIcon = IconManager.get(IconManager.Name.SEARCH, Theme.TEXT_SECONDARY, 18);
        RoundedTextField field = new RoundedTextField(
                "Cari nama lapangan atau jenis olahraga...") {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                searchIcon.paintIcon(this, graphics, 13,
                        (getHeight() - searchIcon.getIconHeight()) / 2);
            }
        };
        field.setFont(Theme.FONT_BODY);
        field.setBorder(new EmptyBorder(12, 42, 12, 16));
        field.setPreferredSize(new Dimension(300, 46));
        field.setGlassStyle(false);
        return field;
    }

    private void updateGridColumns() {
        int width = cardsScrollPane.getViewport().getExtentSize().width;
        if (width <= 0) width = cardsScrollPane.getWidth();
        if (width <= 0) return;
        int columns = width < 800 ? 1 : width < 1100 ? 2 : 3;
        GridLayout layout = (GridLayout) cardsPanel.getLayout();
        if (layout.getColumns() != columns) {
            layout.setColumns(columns);
        }
        int cardWidth = Math.max(220, (width - (columns - 1) * 16) / columns);
        int photoHeight = Math.max(124, cardWidth * 9 / 16);
        int cardHeight = photoHeight + 280;
        for (CardImage cardImage : cardImages) {
            cardImage.photo().setPreferredSize(new Dimension(cardWidth, photoHeight));
            cardImage.photo().setMinimumSize(new Dimension(0, photoHeight));
            cardImage.card().setPreferredSize(new Dimension(cardWidth, cardHeight));
            cardImage.card().setMinimumSize(new Dimension(0, cardHeight));
        }
        int rows = (cardsPanel.getComponentCount() + columns - 1) / columns;
        cardsPanel.setPreferredSize(new Dimension(width,
                rows == 0 ? 0 : rows * cardHeight + (rows - 1) * 16));
        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private void scrollCategories(MouseWheelEvent event) {
        JScrollBar horizontal = categoryScrollPane.getHorizontalScrollBar();
        if (!horizontal.isVisible()) return;
        int increment = Math.max(32, horizontal.getUnitIncrement(
                event.getWheelRotation() < 0 ? -1 : 1));
        horizontal.setValue(horizontal.getValue() + event.getWheelRotation() * increment);
        event.consume();
    }

    private void scrollChipIntoView(JToggleButton chip) {
        SwingUtilities.invokeLater(() -> categoryPanel.scrollRectToVisible(chip.getBounds()));
    }

    private String resultSummary(int count) {
        String category = getSelectedCategory();
        String summary = count + " lapangan";
        if (category != null && !"Semua Olahraga".equalsIgnoreCase(category)) {
            summary += "  |  " + category;
        }
        return summary;
    }

    private JPanel createLoadingPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(300, 220));
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Memuat lapangan...");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("Mengambil data terbaru dari database.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setPreferredSize(new Dimension(180, 6));
        progress.setMaximumSize(new Dimension(180, 6));
        progress.setAlignmentX(CENTER_ALIGNMENT);
        box.add(title);
        box.add(Box.createVerticalStrut(5));
        box.add(subtitle);
        box.add(Box.createVerticalStrut(14));
        box.add(progress);
        panel.add(box);
        return panel;
    }

    private JPanel createEmptyPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(300, 220));
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Lapangan tidak ditemukan.");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("Silakan coba kata kunci atau kategori olahraga lainnya.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        RoundedButton reset = new RoundedButton("Reset Pencarian", RoundedButton.Style.PRIMARY);
        reset.setAlignmentX(CENTER_ALIGNMENT);
        reset.addActionListener(e -> resetSearch());
        box.add(title);
        box.add(Box.createVerticalStrut(5));
        box.add(subtitle);
        box.add(Box.createVerticalStrut(12));
        box.add(reset);
        panel.add(box);
        return panel;
    }

    private JPanel createErrorPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(300, 240));
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Data lapangan tidak dapat dimuat.");
        title.setFont(Theme.FONT_SUBTITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(CENTER_ALIGNMENT);
        errorDetailLabel = new JLabel("Periksa koneksi MySQL lalu coba lagi.");
        errorDetailLabel.setFont(Theme.FONT_BODY);
        errorDetailLabel.setForeground(Theme.TEXT_SECONDARY);
        errorDetailLabel.setAlignmentX(CENTER_ALIGNMENT);
        RoundedButton retry = new RoundedButton("Coba Lagi", RoundedButton.Style.PRIMARY);
        retry.setAlignmentX(CENTER_ALIGNMENT);
        retry.addActionListener(e -> runSearch());
        box.add(title);
        box.add(Box.createVerticalStrut(6));
        box.add(errorDetailLabel);
        box.add(Box.createVerticalStrut(12));
        box.add(retry);
        panel.add(box);
        return panel;
    }

    private void refreshCategories() {
        if (categoryWorker != null) categoryWorker.cancel(true);
        String selectedCategory = getSelectedCategory();
        categoryWorker = new SwingWorker<>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return fieldService.getSports();
            }

            @Override
            protected void done() {
                if (isCancelled()) return;
                try {
                    buildCategoryChips(get(), selectedCategory);
                    runSearch();
                } catch (Exception e) {
                    buildCategoryChips(List.of(), "Semua Olahraga");
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    String detail = cause.getMessage() == null
                            ? "Periksa koneksi dan struktur database."
                            : cause.getMessage();
                    JLabel error = new JLabel("<html>Kategori gagal dimuat: "
                            + escape(detail) + "</html>", IconManager.get(
                            IconManager.Name.WARNING, Theme.WARNING, 16), SwingConstants.LEFT);
                    error.setFont(Theme.FONT_SMALL);
                    error.setForeground(Theme.TEXT_SECONDARY);
                    RoundedButton retry = new RoundedButton("Coba lagi", RoundedButton.Style.OUTLINE);
                    retry.setPreferredSize(new Dimension(95, 30));
                    retry.addActionListener(event -> refreshCategories());
                    categoryPanel.add(error);
                    categoryPanel.add(retry);
                    categoryPanel.revalidate();
                    categoryPanel.repaint();
                }
            }
        };
        categoryWorker.execute();
    }

    private void buildCategoryChips(List<String> sports, String selectedCategory) {
        String requestedCategory = selectedCategory;
        boolean selectedExists = requestedCategory == null
                || "Semua Olahraga".equalsIgnoreCase(requestedCategory)
                || sports.stream().anyMatch(sport -> sport != null
                        && sport.equalsIgnoreCase(requestedCategory));
        if (!selectedExists) selectedCategory = "Semua Olahraga";
        categoryChips.clear();
        categoryPanel.removeAll();
        addCategoryChip("Semua", "Semua Olahraga",
                selectedCategory == null || "Semua Olahraga".equalsIgnoreCase(selectedCategory));
        Set<String> seen = new HashSet<>();
        for (String sport : sports) {
            if (sport == null || sport.isBlank()
                    || "Semua Olahraga".equalsIgnoreCase(sport)
                    || !seen.add(sport.trim().toLowerCase(Locale.ROOT))) continue;
            String label = "Gym & Fitness".equalsIgnoreCase(sport.trim()) ? "Gym" : sport.trim();
            addCategoryChip(label, sport.trim(),
                    selectedCategory != null && selectedCategory.equalsIgnoreCase(sport.trim()));
        }
        categoryPanel.revalidate();
        categoryPanel.repaint();
        for (CategoryChip category : categoryChips) {
            if (category.button().isSelected()) {
                scrollChipIntoView(category.button());
                break;
            }
        }
    }

    private void addCategoryChip(String label, String databaseValue, boolean selected) {
        JToggleButton chip = new JToggleButton(label);
        chip.setSelected(selected);
        chip.setOpaque(true);
        chip.setContentAreaFilled(true);
        chip.setBorderPainted(false);
        chip.setFocusPainted(false);
        chip.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        chip.setMargin(new Insets(6, 11, 6, 11));
        int textWidth = chip.getFontMetrics(chip.getFont()).stringWidth(label);
        chip.setPreferredSize(new Dimension(Math.max(74, textWidth + 26), 32));
        chip.setMaximumSize(chip.getPreferredSize());
        styleChip(chip);

        CategoryChip categoryChip = new CategoryChip(chip, databaseValue);
        categoryChips.add(categoryChip);
        chip.addActionListener(e -> {
            for (CategoryChip item : categoryChips) {
                item.button.setSelected(item == categoryChip);
                styleChip(item.button);
            }
            scrollChipIntoView(chip);
            countLabel.setText(resultSummary(currentResultCount));
            runSearch();
        });
        chip.addMouseWheelListener(this::scrollCategories);
        if (!categoryChips.isEmpty()) categoryPanel.add(Box.createHorizontalStrut(8));
        categoryPanel.add(chip);
    }

    private void styleChip(JToggleButton chip) {
        if (chip.isSelected()) {
            chip.setBackground(Theme.PRIMARY);
            chip.setForeground(Color.WHITE);
        } else {
            chip.setBackground(Color.WHITE);
            chip.setForeground(Theme.TEXT_PRIMARY);
        }
        chip.setBorder(BorderFactory.createLineBorder(
                chip.isSelected() ? Theme.PRIMARY : Theme.BORDER));
    }

    private String getSelectedCategory() {
        for (CategoryChip category : categoryChips) {
            if (category.button.isSelected()) return category.databaseValue;
        }
        return "Semua Olahraga";
    }

    private void resetSearch() {
        searchTimer.stop();
        searchField.setText("");
        searchTimer.stop();
        if (!categoryChips.isEmpty()) {
            CategoryChip first = categoryChips.get(0);
            for (CategoryChip category : categoryChips) {
                category.button.setSelected(category == first);
                styleChip(category.button);
            }
        }
        runSearch();
    }

    private void runSearch() {
        if (searchWorker != null) searchWorker.cancel(true);
        long requestVersion = ++searchVersion;
        centerLayout.show(centerPanel, "loading");
        FieldSearchCriteria criteria = new FieldSearchCriteria();
        criteria.setKeyword(searchField.getText().trim());
        criteria.setSportCategory(getSelectedCategory());
        criteria.setSortBy("Nama A-Z");

        searchWorker = new SwingWorker<>() {
            @Override
            protected List<Field> doInBackground() throws Exception {
                List<Field> fields = fieldService.searchFields(criteria);
                for (Field field : fields) FieldVisuals.loadImage(field.getPhotoPath());
                return fields;
            }

            @Override
            protected void done() {
                if (isCancelled() || requestVersion != searchVersion) return;
                try {
                    renderFields(get());
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    String message = cause.getMessage();
                    errorDetailLabel.setText(message == null || message.isBlank()
                            ? "Periksa koneksi MySQL lalu coba lagi."
                            : "<html><div style='width:340px'>Gagal memuat data: "
                                    + escape(message) + "</div></html>");
                    centerLayout.show(centerPanel, "error");
                }
            }
        };
        searchWorker.execute();
    }

    private void renderFields(List<Field> fields) {
        cardsPanel.removeAll();
        cardImages.clear();
        currentResultCount = fields.size();
        countLabel.setText(resultSummary(currentResultCount));
        cardsScrollPane.getViewport().setViewPosition(new Point(0, 0));
        if (fields.isEmpty()) {
            centerLayout.show(centerPanel, "empty");
            cardsPanel.revalidate();
            cardsPanel.repaint();
            return;
        }

        centerLayout.show(centerPanel, "cards");
        for (Field field : fields) cardsPanel.add(createFieldCard(field));
        updateGridColumns();
        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private JPanel createFieldCard(Field field) {
        CardPanel card = new CardPanel(14, true);
        card.setLayout(new BorderLayout());
        card.setPreferredSize(new Dimension(320, 438));
        card.setMinimumSize(new Dimension(0, 438));

        JComponent photo = FieldVisuals.photoView(field.getPhotoPath(),
                field.getSportType(), 12);
        photo.setPreferredSize(new Dimension(320, 180));
        photo.setMinimumSize(new Dimension(0, 150));
        cardImages.add(new CardImage(card, photo));
        card.add(photo, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(10, 14, 4, 14));

        JLabel badge = new JLabel(field.getSportType() == null
                ? "Olahraga" : field.getSportType().toUpperCase(Locale.ROOT));
        badge.setOpaque(true);
        badge.setBackground(Theme.PRIMARY_LIGHT);
        badge.setForeground(Theme.PRIMARY);
        badge.setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        badge.setBorder(new EmptyBorder(3, 8, 3, 8));
        badge.setAlignmentX(LEFT_ALIGNMENT);
        body.add(badge);
        body.add(Box.createVerticalStrut(5));

        JTextArea name = wrappedText(field.getName(), 2, Theme.TEXT_PRIMARY,
                new Font("Segoe UI", Font.BOLD, 15));
        name.setPreferredSize(new Dimension(280, 38));
        name.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        name.setToolTipText(field.getName());
        body.add(name);
        body.add(Box.createVerticalStrut(4));
        body.add(infoLine(IconManager.Name.MAP_PIN, field.getLocation()));
        body.add(infoLine(null, field.getSurfaceType()));
        if (field.getFacilities() != null && !field.getFacilities().isBlank()) {
            String facilities = field.getFacilities().trim();
            String shortFacilities = facilities.length() > 44
                    ? facilities.substring(0, 41) + "..." : facilities;
            JPanel facilityLine = infoLine(IconManager.Name.FIELD,
                    "Fasilitas: " + shortFacilities);
            facilityLine.setToolTipText(facilities);
            body.add(facilityLine);
        }
        body.add(Box.createVerticalStrut(5));

        JLabel price = new JLabel(field.getPricePerHour() > 0
                ? formatPrice(field.getPricePerHour()) + " / jam" : "Harga belum tersedia");
        price.setFont(new Font("Segoe UI", Font.BOLD, 16));
        price.setForeground(Theme.PRIMARY);
        price.setAlignmentX(LEFT_ALIGNMENT);
        body.add(price);

        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(4, 14, 12, 14));
        actions.setPreferredSize(new Dimension(0, 54));
        RoundedButton detail = new RoundedButton("Lihat Detail", RoundedButton.Style.OUTLINE);
        detail.setIcon(IconManager.get(IconManager.Name.VIEW, Theme.PRIMARY, 15));
        RoundedButton booking = new RoundedButton("Booking", RoundedButton.Style.PRIMARY);
        booking.setIcon(IconManager.get(IconManager.Name.BOOKING, Color.WHITE, 15));
        booking.setEnabled(field.isActive() && field.getPricePerHour() > 0);
        booking.setToolTipText(booking.isEnabled() ? null : "Lapangan tidak tersedia untuk booking.");
        detail.setPreferredSize(new Dimension(0, 38));
        booking.setPreferredSize(new Dimension(0, 38));
        detail.addActionListener(e -> {
            if (onFieldSelected != null) onFieldSelected.accept(String.valueOf(field.getId()));
        });
        booking.addActionListener(e -> {
            if (onFieldAction != null) onFieldAction.accept(String.valueOf(field.getId()), true);
        });
        actions.add(detail);
        actions.add(booking);
        card.add(body, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel infoLine(IconManager.Name iconName, String value) {
        JPanel line = new JPanel(new BorderLayout(6, 0));
        line.setOpaque(false);
        line.setAlignmentX(LEFT_ALIGNMENT);
        line.setPreferredSize(new Dimension(0, 34));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        if (iconName != null) {
            JLabel icon = new JLabel(IconManager.get(iconName, Theme.TEXT_SECONDARY, 14));
            line.add(icon, BorderLayout.WEST);
        }
        JTextArea text = wrappedText(value == null || value.isBlank() ? "-" : value,
                2, Theme.TEXT_SECONDARY, Theme.FONT_SMALL);
        text.setToolTipText(value);
        line.add(text, BorderLayout.CENTER);
        return line;
    }

    private JTextArea wrappedText(String value, int rows, Color color, Font font) {
        JTextArea text = new JTextArea(value == null ? "" : value);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setRows(rows);
        text.setColumns(24);
        text.setFont(font);
        text.setForeground(color);
        text.setBorder(null);
        text.setAlignmentX(LEFT_ALIGNMENT);
        return text;
    }

    private String formatPrice(double value) {
        java.text.NumberFormat format = java.text.NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("id-ID"));
        return "Rp " + format.format(Math.round(value));
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public void refreshFromDatabase() {
        refreshCategories();
        runSearch();
    }

    public void setFields(String[][] fields) {
        refreshFromDatabase();
    }

    public void selectSport(String sport) {
        JToggleButton selectedButton = null;
        for (CategoryChip category : categoryChips) {
            boolean selected = sport == null || sport.isBlank()
                    ? "Semua Olahraga".equalsIgnoreCase(category.databaseValue)
                    : category.databaseValue.equalsIgnoreCase(sport);
            category.button.setSelected(selected);
            styleChip(category.button);
            if (selected) selectedButton = category.button;
        }
        if (selectedButton == null && !categoryChips.isEmpty()) {
            CategoryChip allSports = categoryChips.get(0);
            allSports.button.setSelected(true);
            styleChip(allSports.button);
            selectedButton = allSports.button;
        }
        if (selectedButton != null) scrollChipIntoView(selectedButton);
        countLabel.setText(resultSummary(currentResultCount));
        runSearch();
    }

    public void setOnFieldSelected(Consumer<String> listener) {
        onFieldSelected = listener;
    }

    public void setOnFieldAction(java.util.function.BiConsumer<String, Boolean> listener) {
        onFieldAction = listener;
    }

    private record CategoryChip(JToggleButton button, String databaseValue) {
    }

    private record CardImage(CardPanel card, JComponent photo) {
    }
}
