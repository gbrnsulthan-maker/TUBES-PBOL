package com.sportfield.ui.admin;

import com.sportfield.service.AuthService;
import com.sportfield.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ManageUserPanel extends JPanel {
    private final AuthService service = new AuthService();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Nama","Email","Telepon","Role","Status","Reservasi","Aksi"},0) {
        @Override public boolean isCellEditable(int row,int column){return column==7;}
    };
    private final JTable table = new JTable(model);

    public ManageUserPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(28,30,28,30));
        JLabel title = new JLabel("Kelola Pengguna");
        title.setFont(Theme.FONT_TITLE); title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Lihat dan ubah status akun pelanggan.");
        subtitle.setFont(Theme.FONT_BODY); subtitle.setForeground(Theme.TEXT_SECONDARY);
        JPanel heading = new JPanel(); heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));
        heading.add(title); heading.add(subtitle); add(heading,BorderLayout.NORTH);

        table.setRowHeight(40); table.setFont(Theme.FONT_BODY);
        table.getTableHeader().setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        table.setFillsViewportHeight(true);
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),new EmptyBorder(16,16,16,16)));
        card.add(new JScrollPane(table),BorderLayout.CENTER);
        JButton toggle = new JButton("Aktifkan / Nonaktifkan");
        toggle.addActionListener(e -> toggleSelected());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false); actions.add(toggle); card.add(actions,BorderLayout.SOUTH);
        add(card,BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        SwingWorker<java.util.List<String[]>,Void> worker = new SwingWorker<>() {
            @Override protected java.util.List<String[]> doInBackground() throws Exception {
                return service.findAllUsers();
            }
            @Override protected void done() {
                try {
                    model.setRowCount(0);
                    for(String[] row:get()) model.addRow(new Object[]{row[0],row[1],row[2],
                            row[3],row[4],row[5],row[6],"Pilih"});
                } catch(Exception ex) {
                    JOptionPane.showMessageDialog(ManageUserPanel.this,
                            "Pengguna tidak dapat dimuat.","Database",JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void toggleSelected() {
        int row=table.getSelectedRow();
        if(row<0){JOptionPane.showMessageDialog(this,"Pilih pengguna terlebih dahulu.");return;}
        long id=Long.parseLong(String.valueOf(model.getValueAt(row,0)));
        boolean active="Aktif".equals(model.getValueAt(row,5));
        SwingWorker<Void,Void> worker=new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception {
                service.setUserActive(id,!active); return null;
            }
            @Override protected void done(){
                try{get();refresh();}catch(Exception ex){
                    JOptionPane.showMessageDialog(ManageUserPanel.this,"Status pengguna gagal diubah.",
                            "Database",JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }
}
