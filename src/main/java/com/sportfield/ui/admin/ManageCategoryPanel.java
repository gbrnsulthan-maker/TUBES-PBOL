package com.sportfield.ui.admin;

import com.sportfield.service.FieldService;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.RoundedButton;
import com.sportfield.ui.components.RoundedTextField;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ManageCategoryPanel extends JPanel {
    private final FieldService service = new FieldService();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Kategori","Status","Aksi"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return column == 3; }
    };
    private final JTable table = new JTable(model);

    public ManageCategoryPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(28,30,28,30));

        JLabel title = new JLabel("Kelola Kategori Olahraga");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Kategori aktif otomatis tersedia pada halaman Customer.");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));
        heading.add(title); heading.add(subtitle);
        add(heading, BorderLayout.NORTH);

        JPanel card = new JPanel(new BorderLayout(12,12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(16,16,16,16)));
        table.setRowHeight(40);
        table.setFont(Theme.FONT_BODY);
        table.getTableHeader().setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        table.setFillsViewportHeight(true);
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0));
        form.setOpaque(false);
        RoundedTextField name = new RoundedTextField("Nama kategori baru");
        name.setPreferredSize(new Dimension(260,42));
        RoundedButton add = new RoundedButton("Tambah Kategori", RoundedButton.Style.PRIMARY);
        add.setPreferredSize(new Dimension(170,40));
        add.addActionListener(e -> {
            try {
                service.createSport(name.getText().trim());
                name.setText("");
                refresh();
                JOptionPane.showMessageDialog(this,"Kategori berhasil ditambahkan.","Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,"Gagal menambah kategori: "
                        + ex.getMessage(),"Database",JOptionPane.ERROR_MESSAGE);
            }
        });
        form.add(name); form.add(add);
        card.add(form, BorderLayout.NORTH);
        add(card, BorderLayout.CENTER);

    }

    public void refresh() {
        SwingWorker<java.util.List<String[]>,Void> worker = new SwingWorker<>() {
            @Override protected java.util.List<String[]> doInBackground() throws Exception {
                return service.getAllSportsWithStatus();
            }
            @Override protected void done() {
                try {
                    model.setRowCount(0);
                    for (String[] row : get()) model.addRow(new Object[]{row[0],row[1],row[2],"Aktif"});
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    String detail = cause.getMessage() == null
                            ? "Periksa koneksi dan struktur database."
                            : cause.getMessage();
                    JOptionPane.showMessageDialog(ManageCategoryPanel.this,
                            "Kategori tidak dapat dimuat: " + detail,
                            "Database", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
}
