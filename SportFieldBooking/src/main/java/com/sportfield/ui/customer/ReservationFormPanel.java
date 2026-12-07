package com.sportfield.ui.customer;

import com.sportfield.model.SportField;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedTextField;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class ReservationFormPanel extends JPanel {

    private JLabel detailFieldNameLabel;
    private JLabel detailFieldTypeLabel;
    private JLabel detailDateLabel;
    private JLabel detailTimeLabel;
    private JLabel detailDurationLabel;
    private JLabel detailPricePerHourLabel;
    private JLabel summaryFieldNameLabel;
    private JLabel summaryFieldTypeLabel;
    private JLabel opHoursLabel;
    private JLabel summaryDateLabel;
    private JLabel summaryTimeLabel;
    private JLabel summaryDurationLabel;
    private JLabel summaryPricePerHourLabel;
    private JLabel summaryDurationCostLabel;
    private JLabel detailTotalLabel;
    private JLabel summaryTotalLabel;
    private JLabel photoLabel;

    private final JRadioButton qrisRadio = new JRadioButton("QRIS (simulasi, verifikasi admin)");
    private JRadioButton cashRadio;
    private JRadioButton transferRadio;
    private CardPanel cashMethodPanel;
    private CardPanel transferMethodPanel;
    private JPanel transferFields;
    private RoundedTextField bankNameField;
    private RoundedTextField accountField;

    private RoundedButton confirmBtn;

    private Runnable onConfirm;
    private Runnable onBack;
    private SportField selectedField;

    public ReservationFormPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(32, 32, 32, 32));
        buildUI();
    }

    private void buildUI() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JButton backBtn = new JButton("← Kembali");
        backBtn.setFont(Theme.FONT_BODY);
        backBtn.setForeground(Theme.PRIMARY);
        backBtn.setContentAreaFilled(false);
        backBtn.setBorder(new EmptyBorder(0, 0, 0, 0));
        backBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backBtn.addActionListener(e -> {
            if (onBack != null) onBack.run();
        });
        topBar.add(backBtn, BorderLayout.WEST);

        add(topBar, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 24));
        content.setOpaque(false);

        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setOpaque(false);

        JLabel title = new JLabel("Konfirmasi Reservasi");
        title.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 26f));
        title.setForeground(Theme.TEXT_PRIMARY);
        title.setAlignmentX(LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(6));

        JLabel subtitle = new JLabel("Periksa detail dan pilih metode pembayaran.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);
        heading.add(subtitle);
        content.add(heading, BorderLayout.NORTH);

        JPanel columns = new JPanel(new BorderLayout(24, 0));
        columns.setOpaque(false);

        columns.add(buildLeftPanel(), BorderLayout.CENTER);
        columns.add(buildRightPanel(), BorderLayout.EAST);
        content.add(columns, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel buildLeftPanel() {
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        CardPanel detailsCard = new CardPanel(16, true, true);
        detailsCard.setLayout(new BoxLayout(detailsCard, BoxLayout.Y_AXIS));
        detailsCard.setBorder(new EmptyBorder(20, 20, 20, 20));
        detailsCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel detailHeader = new JLabel("Detail Reservasi");
        detailHeader.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 18f));
        detailHeader.setForeground(Theme.TEXT_PRIMARY);
        detailHeader.setAlignmentX(LEFT_ALIGNMENT);
        detailsCard.add(detailHeader);
        detailsCard.add(Box.createVerticalStrut(14));

        detailFieldNameLabel = addDetailRow(detailsCard, "Lapangan", "-");
        detailFieldTypeLabel = addDetailRow(detailsCard, "Jenis", "-");
        detailDateLabel = addDetailRow(detailsCard, "Tanggal", "-");
        detailTimeLabel = addDetailRow(detailsCard, "Jam", "-");
        detailDurationLabel = addDetailRow(detailsCard, "Durasi", "-");
        detailPricePerHourLabel = addDetailRow(detailsCard, "Harga per jam", "-");

        detailsCard.add(Box.createVerticalStrut(4));

        JSeparator sep1 = new JSeparator();
        sep1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep1.setForeground(Theme.BORDER);
        detailsCard.add(sep1);
        detailsCard.add(Box.createVerticalStrut(12));

        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.setAlignmentX(LEFT_ALIGNMENT);
        totalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JLabel totalTitle = new JLabel("Total Pembayaran");
        totalTitle.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 16f));
        totalTitle.setForeground(Theme.TEXT_PRIMARY);

        detailTotalLabel = new JLabel("Rp 0", SwingConstants.RIGHT);
        detailTotalLabel.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 24f));
        detailTotalLabel.setForeground(Theme.PRIMARY);

        totalRow.add(totalTitle, BorderLayout.WEST);
        totalRow.add(detailTotalLabel, BorderLayout.EAST);
        detailsCard.add(totalRow);
        left.add(detailsCard);
        left.add(Box.createVerticalStrut(18));

        CardPanel paymentCard = new CardPanel(16, true, true);
        paymentCard.setLayout(new BoxLayout(paymentCard, BoxLayout.Y_AXIS));
        paymentCard.setBorder(new EmptyBorder(18, 18, 18, 18));
        paymentCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel methodHeader = new JLabel("Metode Pembayaran");
        methodHeader.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 18f));
        methodHeader.setForeground(Theme.TEXT_PRIMARY);
        methodHeader.setAlignmentX(LEFT_ALIGNMENT);
        paymentCard.add(methodHeader);
        paymentCard.add(Box.createVerticalStrut(14));

        ButtonGroup group = new ButtonGroup();

        cashRadio = new JRadioButton();
        cashRadio.setOpaque(false);
        cashRadio.setSelected(true);
        cashRadio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        transferRadio = new JRadioButton();
        transferRadio.setOpaque(false);
        transferRadio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        group.add(cashRadio);
        group.add(transferRadio);

        cashMethodPanel = createMethodPanel(
                cashRadio, "Tunai", "Bayar di lokasi saat bermain.");
        transferMethodPanel = createMethodPanel(
                transferRadio, "Transfer bank", "Pembayaran dikonfirmasi melalui admin.");

        paymentCard.add(cashMethodPanel);
        paymentCard.add(Box.createVerticalStrut(8));
        paymentCard.add(transferMethodPanel);
        qrisRadio.setFont(Theme.FONT_BODY);qrisRadio.setOpaque(false);qrisRadio.setAlignmentX(LEFT_ALIGNMENT);
        paymentCard.add(qrisRadio);
        group.add(qrisRadio);
        qrisRadio.addActionListener(e -> {transferFields.setVisible(false);confirmBtn.setText("Buat Reservasi");updateMethodPanelStyles();});
        paymentCard.add(Box.createVerticalStrut(12));
        updateMethodPanelStyles();

        transferFields = new JPanel();
        transferFields.setLayout(new BoxLayout(transferFields, BoxLayout.Y_AXIS));
        transferFields.setOpaque(false);
        transferFields.setAlignmentX(LEFT_ALIGNMENT);
        transferFields.setVisible(false);

        JLabel bankLabel = new JLabel("Nama Bank");
        bankLabel.setFont(Theme.FONT_SMALL);
        bankLabel.setForeground(Theme.TEXT_SECONDARY);
        bankLabel.setAlignmentX(LEFT_ALIGNMENT);
        transferFields.add(bankLabel);
        transferFields.add(Box.createVerticalStrut(6));

        bankNameField = new RoundedTextField("Opsional");
        bankNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        bankNameField.setAlignmentX(LEFT_ALIGNMENT);
        transferFields.add(bankNameField);
        transferFields.add(Box.createVerticalStrut(12));

        JLabel accLabel = new JLabel("Nomor Rekening");
        accLabel.setFont(Theme.FONT_SMALL);
        accLabel.setForeground(Theme.TEXT_SECONDARY);
        accLabel.setAlignmentX(LEFT_ALIGNMENT);
        transferFields.add(accLabel);
        transferFields.add(Box.createVerticalStrut(6));

        accountField = new RoundedTextField("Opsional");
        accountField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        accountField.setAlignmentX(LEFT_ALIGNMENT);
        transferFields.add(accountField);

        paymentCard.add(transferFields);

        cashRadio.addActionListener(e -> {
            transferFields.setVisible(false);
            confirmBtn.setText("Buat Reservasi");
            updateMethodPanelStyles();
            left.revalidate();
            left.repaint();
        });

        transferRadio.addActionListener(e -> {
            transferFields.setVisible(true);
            confirmBtn.setText("Buat Reservasi");
            updateMethodPanelStyles();
            left.revalidate();
            left.repaint();
        });

        left.add(paymentCard);

        return left;
    }

    private CardPanel createMethodPanel(JRadioButton radio, String title, String desc) {
        CardPanel panel = new CardPanel(12, false, true);
        panel.setLayout(new BorderLayout(12, 0));
        panel.setBorder(new EmptyBorder(11, 11, 11, 11));
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 14f));
        titleLabel.setForeground(Theme.TEXT_PRIMARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(titleLabel);
        content.add(Box.createVerticalStrut(2));

        JLabel descLabel = new JLabel(desc);
        descLabel.setFont(Theme.FONT_SMALL);
        descLabel.setForeground(Theme.TEXT_SECONDARY);
        descLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(descLabel);

        panel.add(radio, BorderLayout.WEST);
        panel.add(content, BorderLayout.CENTER);

        radio.addActionListener(e -> updateMethodPanelStyles());

        panel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                radio.doClick();
            }
        });

        return panel;
    }

    private void updateMethodPanelStyles() {
        styleMethodPanel(cashMethodPanel, cashRadio.isSelected());
        styleMethodPanel(transferMethodPanel, transferRadio.isSelected());
    }

    private void styleMethodPanel(CardPanel panel, boolean selected) {
        if (panel == null) return;
        panel.setBackground(selected ? Theme.PRIMARY_LIGHT : Theme.BG_CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        selected ? Theme.PRIMARY : Theme.BORDER, 1, true),
                new EmptyBorder(10, 10, 10, 10)));
    }

    private JLabel addDetailRow(JPanel parent, String label, String value) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_BODY);
        lbl.setForeground(Theme.TEXT_SECONDARY);

        JLabel val = new JLabel(value);
        val.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 14f));
        val.setForeground(Theme.TEXT_PRIMARY);

        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        parent.add(row);
        parent.add(Box.createVerticalStrut(6));

        return val;
    }

    private JPanel buildRightPanel() {
        CardPanel right = new CardPanel(16, true, true);
        right.setLayout(new BorderLayout());
        right.setBorder(new EmptyBorder(18, 18, 18, 18));
        right.setPreferredSize(new Dimension(364, 550));
        right.setMinimumSize(new Dimension(300, 450));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        photoLabel = new JLabel();
        photoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        photoLabel.setAlignmentX(LEFT_ALIGNMENT);
        photoLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 172));
        content.add(photoLabel);
        content.add(Box.createVerticalStrut(16));

        summaryFieldNameLabel = new JLabel("—");
        summaryFieldNameLabel.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 18f));
        summaryFieldNameLabel.setForeground(Theme.TEXT_PRIMARY);
        summaryFieldNameLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(summaryFieldNameLabel);
        content.add(Box.createVerticalStrut(6));

        JPanel typeOpHours = new JPanel(new BorderLayout());
        typeOpHours.setOpaque(false);
        typeOpHours.setAlignmentX(LEFT_ALIGNMENT);
        typeOpHours.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        summaryFieldTypeLabel = new JLabel("—");
        summaryFieldTypeLabel.setFont(Theme.FONT_BODY);
        summaryFieldTypeLabel.setForeground(Theme.TEXT_SECONDARY);

        opHoursLabel = new JLabel("—");
        opHoursLabel.setFont(Theme.FONT_BODY);
        opHoursLabel.setForeground(Theme.TEXT_SECONDARY);

        typeOpHours.add(summaryFieldTypeLabel, BorderLayout.WEST);
        typeOpHours.add(opHoursLabel, BorderLayout.EAST);
        content.add(typeOpHours);
        content.add(Box.createVerticalStrut(10));

        JLabel ringkasanHeader = new JLabel("Ringkasan");
        ringkasanHeader.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 15f));
        ringkasanHeader.setForeground(Theme.TEXT_PRIMARY);
        ringkasanHeader.setAlignmentX(LEFT_ALIGNMENT);
        content.add(ringkasanHeader);
        content.add(Box.createVerticalStrut(6));

        summaryDateLabel = addSummaryRow(content, "Tanggal bermain", "-");
        summaryTimeLabel = addSummaryRow(content, "Jam bermain", "-");
        summaryDurationLabel = addSummaryRow(content, "Durasi", "-");

        content.add(Box.createVerticalStrut(8));

        JLabel costHeader = new JLabel("Rincian Biaya");
        costHeader.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 15f));
        costHeader.setForeground(Theme.TEXT_PRIMARY);
        costHeader.setAlignmentX(LEFT_ALIGNMENT);
        content.add(costHeader);
        content.add(Box.createVerticalStrut(6));

        summaryPricePerHourLabel = addSummaryRow(content, "Tarif per jam", "-");
        summaryDurationCostLabel = addSummaryRow(content, "Durasi", "-");
        content.add(Box.createVerticalStrut(0));

        JSeparator sep = new JSeparator();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setForeground(Theme.BORDER);
        content.add(sep);
        content.add(Box.createVerticalStrut(8));

        JPanel totalFinalRow = new JPanel(new BorderLayout());
        totalFinalRow.setOpaque(false);
        totalFinalRow.setAlignmentX(LEFT_ALIGNMENT);
        totalFinalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JLabel totalFinalTitle = new JLabel("Total Pembayaran");
        totalFinalTitle.setFont(Theme.FONT_SUBTITLE.deriveFont(Font.BOLD, 16f));
        totalFinalTitle.setForeground(Theme.TEXT_PRIMARY);

        summaryTotalLabel = new JLabel("Rp 0", SwingConstants.RIGHT);
        summaryTotalLabel.setFont(Theme.FONT_TITLE.deriveFont(Font.BOLD, 24f));
        summaryTotalLabel.setForeground(Theme.PRIMARY);

        totalFinalRow.add(totalFinalTitle, BorderLayout.WEST);
        totalFinalRow.add(summaryTotalLabel, BorderLayout.EAST);
        content.add(totalFinalRow);

        content.add(Box.createVerticalStrut(12));

        confirmBtn = new RoundedButton("Buat Reservasi", RoundedButton.Style.PRIMARY);
        confirmBtn.setPreferredSize(new Dimension(0, 48));
        confirmBtn.setAlignmentX(LEFT_ALIGNMENT);
        confirmBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        confirmBtn.addActionListener(e -> {
            if (onConfirm != null) onConfirm.run();
        });
        content.add(confirmBtn);

        right.add(content, BorderLayout.CENTER);
        return right;
    }

    private JLabel addSummaryRow(JPanel parent, String label, String value) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        JLabel lbl = new JLabel(label);
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_SECONDARY);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(Theme.FONT_BODY.deriveFont(Font.BOLD, 13f));
        valueLabel.setForeground(Theme.TEXT_PRIMARY);

        row.add(lbl, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        parent.add(row);
        parent.add(Box.createVerticalStrut(3));
        return valueLabel;
    }

    public void setReservationDetails(
            String fieldName,
            String type,
            String date,
            String time,
            int duration,
            long pricePerHour,
            long discount,
            long total,
            String photoPath,
            String opHours) {
        String price = "Rp " + DisplayFormat.money(pricePerHour);
        String durationText = duration + " jam";
        String totalText = "Rp " + DisplayFormat.money(total);
        String displayType = type.isEmpty()
                ? type
                : type.substring(0, 1).toUpperCase(Locale.ROOT)
                        + type.substring(1).toLowerCase(Locale.ROOT);

        detailFieldNameLabel.setText(fieldName);
        detailFieldTypeLabel.setText(displayType);
        detailDateLabel.setText(date);
        detailTimeLabel.setText(time);
        detailDurationLabel.setText(durationText);
        detailPricePerHourLabel.setText(price);
        detailTotalLabel.setText(totalText);

        summaryFieldNameLabel.setText(fieldName);
        summaryFieldTypeLabel.setText(displayType);
        summaryDateLabel.setText(date);
        summaryTimeLabel.setText(time);
        summaryDurationLabel.setText(durationText);
        summaryPricePerHourLabel.setText(price);
        summaryDurationCostLabel.setText(durationText);
        summaryTotalLabel.setText(totalText);
        opHoursLabel.setText(opHours);

        if (photoPath != null) {
            BufferedImage photo = FieldVisuals.loadImageOrDefault(photoPath, type);
            if (photo != null) {
                BufferedImage thumb = FieldVisuals.roundedCover(photo, 328, 172, 12);
                photoLabel.setIcon(new ImageIcon(thumb));
            }
        }
    }

    public String getSelectedPaymentMethod() {
        return cashRadio.isSelected() ? "TUNAI" : qrisRadio.isSelected() ? "QRIS" : "TRANSFER";
    }

    public void setOnConfirm(Runnable onConfirm) {
        this.onConfirm = onConfirm;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }
}
