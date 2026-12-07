package com.sportfield.ui.admin;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;
import com.sportfield.ui.components.FieldVisuals;
import com.sportfield.ui.components.RoundedButton;

import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;

/** Panel CRUD lapangan untuk admin. */
public class ManageFieldPanel extends JPanel {

    public static final String STATUS_TERSEDIA = "Tersedia";
    public static final String STATUS_TIDAK = "Tidak Tersedia";

    public static String normalizeStatus(String status) {
        if (status == null) return STATUS_TIDAK;

        if (status.equalsIgnoreCase("Aktif") || status.equalsIgnoreCase("Tersedia")) {
            return STATUS_TERSEDIA;
        }

        return STATUS_TIDAK;
    }

    private DefaultTableModel tableModel;
    private JTable table;
    private Runnable onAddField;
    private Consumer<String> onEditField;
    private Consumer<String> onDeleteField;

    public ManageFieldPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(Theme.PADDING, Theme.PADDING, Theme.PADDING, Theme.PADDING));
        buildUI();
    }

    private void buildUI() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // ── Header row ──
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        headerRow.setAlignmentX(LEFT_ALIGNMENT);
        headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Kelola Lapangan");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        titlePanel.add(title);

        JLabel subtitle = new JLabel("Tambah, ubah, atau nonaktifkan data lapangan");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        titlePanel.add(subtitle);

        headerRow.add(titlePanel, BorderLayout.WEST);

        RoundedButton addBtn = new RoundedButton("+ Tambah Lapangan", RoundedButton.Style.PRIMARY);
        addBtn.setPreferredSize(new Dimension(200, 40));
        addBtn.addActionListener(e -> {
            if (onAddField != null) onAddField.run();
        });
        headerRow.add(addBtn, BorderLayout.EAST);

        content.add(headerRow);
        content.add(Box.createVerticalStrut(20));

        // ── Table card ──
        CardPanel tableCard = new CardPanel();
        tableCard.setBorder(new EmptyBorder(20, 20, 20, 20));
        tableCard.setLayout(new BorderLayout());
        tableCard.setAlignmentX(LEFT_ALIGNMENT);

        String[] columns = {
            "No", "Nama", "Jenis", "Tarif/Jam", "Jam Operasional", "Status", "Aksi"
        };
        tableModel =
                new DefaultTableModel(columns, 0) {
                    @Override
                    public boolean isCellEditable(int row, int column) {
                        return column == 6; // Only action column
                    }
                };

        table = new JTable(tableModel);
        styleTable(table);

        // Action column with buttons
        table.getColumnModel().getColumn(6).setCellRenderer(new ActionCellRenderer());
        table.getColumnModel().getColumn(6).setCellEditor(new ActionCellEditor());

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setPreferredWidth(80);
        table.getColumnModel().getColumn(6).setPreferredWidth(140);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(Color.WHITE);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        content.add(tableCard);

        add(content, BorderLayout.CENTER);
    }

    private void styleTable(JTable table) {
        table.setFont(Theme.FONT_BODY);
        table.setRowHeight(48);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(Theme.PRIMARY_LIGHT);
        table.setSelectionForeground(Theme.TEXT_PRIMARY);
        table.setBackground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(Theme.BG_MAIN);
        header.setForeground(Theme.TEXT_SECONDARY);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        header.setPreferredSize(new Dimension(0, 44));

        // Alternate row colors
        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable t, Object val, boolean sel, boolean focus, int row, int col) {
                        Component c =
                                super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                        if (!sel) {
                            c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
                        }
                        setBorder(new EmptyBorder(0, 12, 0, 12));

                        // Status badge styling
                        if (col == 5 && val != null) {
                            String status = val.toString();
                            if (status.equals(STATUS_TERSEDIA) || status.equals("Aktif")) {
                                setForeground(Theme.SUCCESS);
                            } else {
                                setForeground(Theme.TEXT_SECONDARY);
                            }
                        } else {
                            setForeground(Theme.TEXT_PRIMARY);
                        }
                        return c;
                    }
                });
    }

    // ── Public API ──

    public void resetTableEditing() {
        if (table != null && table.isEditing() && table.getCellEditor() != null) {
            table.getCellEditor().cancelCellEditing();
        }
    }

    public void setFields(List<SportField> fields) {
        resetTableEditing();
        tableModel.setRowCount(0);
        for (SportField f : fields)
            tableModel.addRow(
                    new Object[] {
                        tableModel.getRowCount() + 1,
                        f.name(),
                        FieldVisuals.capitalize(f.type().name()),
                        "Rp " + DisplayFormat.money(f.hourlyRate()),
                        f.opening() + " - " + f.closing(),
                        f.active() ? STATUS_TERSEDIA : STATUS_TIDAK,
                        f.id()
                    });
    }

    public void setOnAddField(Runnable r) {
        this.onAddField = r;
    }

    public void setOnEditField(Consumer<String> c) {
        this.onEditField = c;
    }

    public void setOnDeleteField(Consumer<String> c) {
        this.onDeleteField = c;
    }

    // ── Action cell renderer ──
    private class ActionCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel editLabel = new JLabel("Edit");
        private final JLabel deleteLabel = new JLabel("Nonaktifkan");

        ActionCellRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 8, 8));
            setOpaque(true);
            editLabel.setFont(Theme.FONT_SMALL);
            editLabel.setForeground(Theme.PRIMARY);
            editLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteLabel.setFont(Theme.FONT_SMALL);
            deleteLabel.setForeground(Theme.DANGER);
            deleteLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            add(editLabel);
            add(new JLabel("|"));
            add(deleteLabel);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            setBackground(
                    sel
                            ? Theme.PRIMARY_LIGHT
                            : (row % 2 == 0 ? Color.WHITE : new Color(249, 250, 251)));
            return this;
        }
    }

    // ── Action cell editor ──
    private class ActionCellEditor extends AbstractCellEditor implements TableCellEditor {
        private String fieldId;

        @Override
        public Object getCellEditorValue() {
            return fieldId;
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable t, Object val, boolean sel, int row, int col) {
            fieldId = val != null ? val.toString() : "";
            final String targetId = fieldId;

            JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
            panel.setBackground(Theme.PRIMARY_LIGHT);

            JLabel editLabel = new JLabel("Edit");
            editLabel.setFont(Theme.FONT_SMALL);
            editLabel.setForeground(Theme.PRIMARY);
            editLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            editLabel.addMouseListener(
                    new java.awt.event.MouseAdapter() {
                        @Override
                        public void mouseClicked(java.awt.event.MouseEvent e) {
                            fireEditingCanceled();
                            SwingUtilities.invokeLater(() -> {
                                if (onEditField != null) onEditField.accept(targetId);
                            });
                        }
                    });

            JLabel deleteLabel = new JLabel("Nonaktifkan");
            deleteLabel.setFont(Theme.FONT_SMALL);
            deleteLabel.setForeground(Theme.DANGER);
            deleteLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            deleteLabel.addMouseListener(
                    new java.awt.event.MouseAdapter() {
                        @Override
                        public void mouseClicked(java.awt.event.MouseEvent e) {
                            fireEditingCanceled();
                            SwingUtilities.invokeLater(() -> {
                                if (onDeleteField != null) onDeleteField.accept(targetId);
                            });
                        }
                    });

            panel.add(editLabel);
            panel.add(new JLabel("|"));
            panel.add(deleteLabel);
            return panel;
        }
    }
}
