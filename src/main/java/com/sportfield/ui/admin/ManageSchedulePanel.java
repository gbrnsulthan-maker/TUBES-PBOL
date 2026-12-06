package com.sportfield.ui.admin;

import com.sportfield.ui.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;

public class ManageSchedulePanel extends JPanel {
    private JComboBox<String> fieldCombo;
    private String[] fieldIds = {};
    private JComboBox<String> dayCombo, openCombo, closeCombo;
    private DefaultTableModel model;
    private JTable table;
    private Runnable onSave;
    private Runnable onFieldChanged;

    public ManageSchedulePanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(28,30,28,30));
        buildUI();
    }

    private void buildUI() {
        JPanel content=new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));

        JLabel title=new JLabel("Jadwal Operasional");
        title.setFont(Theme.FONT_TITLE); title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle=new JLabel("Atur hari dan jam operasional untuk setiap lapangan. Jadwal ini digunakan pelanggan saat mencari slot.");
        subtitle.setFont(Theme.FONT_BODY); subtitle.setForeground(Theme.TEXT_SECONDARY);
        content.add(title); content.add(Box.createVerticalStrut(5)); content.add(subtitle);
        content.add(Box.createVerticalStrut(20));

        JPanel fieldCard=card();
        fieldCard.setLayout(new BorderLayout(12,0));
        JLabel fieldLabel=new JLabel("Lapangan");
        fieldLabel.setFont(Theme.FONT_SUBTITLE); fieldLabel.setForeground(Theme.TEXT_PRIMARY);
        fieldCombo=new JComboBox<>();
        fieldCombo.setFont(Theme.FONT_BODY);
        fieldCombo.addActionListener(e->{ if(onFieldChanged!=null) onFieldChanged.run(); });
        fieldCard.add(fieldLabel,BorderLayout.WEST); fieldCard.add(fieldCombo,BorderLayout.CENTER);
        content.add(fieldCard); content.add(Box.createVerticalStrut(14));

        JPanel editor=card();
        editor.setLayout(new BorderLayout(0,14));
        JLabel editorTitle=new JLabel("Tambah / Ubah Jam Operasional");
        editorTitle.setFont(Theme.FONT_SUBTITLE); editorTitle.setForeground(Theme.TEXT_PRIMARY);
        editor.add(editorTitle,BorderLayout.NORTH);
        JPanel form=new JPanel(new FlowLayout(FlowLayout.LEFT,12,4));
        dayCombo=new JComboBox<>(new String[]{"Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu"});
        String[] times=new String[15];
        for(int i=0;i<15;i++) times[i]=String.format("%02d:00",i+8);
        openCombo=new JComboBox<>(times); closeCombo=new JComboBox<>(times);
        openCombo.setSelectedItem("08:00"); closeCombo.setSelectedItem("22:00");
        form.add(labelled("Hari",dayCombo)); form.add(labelled("Buka",openCombo)); form.add(labelled("Tutup",closeCombo));
        JButton add=new JButton("Tambah Hari"); add.addActionListener(e->addDay());
        form.add(add); editor.add(form,BorderLayout.CENTER);
        content.add(editor); content.add(Box.createVerticalStrut(14));

        JPanel list=card(); list.setLayout(new BorderLayout(0,12));
        JLabel listTitle=new JLabel("Daftar Jadwal Lapangan");
        listTitle.setFont(Theme.FONT_SUBTITLE); listTitle.setForeground(Theme.TEXT_PRIMARY);
        list.add(listTitle,BorderLayout.NORTH);
        model=new DefaultTableModel(new String[]{"Hari","Jam Buka","Jam Tutup","Status"},0){
            public boolean isCellEditable(int r,int c){return false;}
        };
        table=new JTable(model); table.setRowHeight(38); table.setFont(Theme.FONT_BODY);
        table.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int row = table.convertRowIndexToModel(table.getSelectedRow());
                dayCombo.setSelectedItem(String.valueOf(model.getValueAt(row,0)));
                openCombo.setSelectedItem(String.valueOf(model.getValueAt(row,1)));
                closeCombo.setSelectedItem(String.valueOf(model.getValueAt(row,2)));
            }
        });
        list.add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton remove=new JButton("Hapus Hari Terpilih");
        remove.addActionListener(e->{int row=table.getSelectedRow();if(row>=0)model.removeRow(table.convertRowIndexToModel(row));});
        JButton save=new JButton("Simpan Semua Jadwal");
        save.addActionListener(e->{if(onSave!=null)onSave.run();});
        actions.add(remove); actions.add(save); list.add(actions,BorderLayout.SOUTH);
        content.add(list);
        JScrollPane scroll=new JScrollPane(content); scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BG_MAIN); add(scroll,BorderLayout.CENTER);
    }

    private JPanel card(){JPanel p=new JPanel();p.setBackground(Color.WHITE);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),new EmptyBorder(18,20,18,20)));p.setAlignmentX(LEFT_ALIGNMENT);return p;}
    private JPanel labelled(String name,JComponent c){JPanel p=new JPanel();p.setOpaque(false);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));JLabel l=new JLabel(name);l.setFont(Theme.FONT_SMALL);l.setForeground(Theme.TEXT_SECONDARY);p.add(l);p.add(Box.createVerticalStrut(5));c.setPreferredSize(new Dimension(145,36));p.add(c);return p;}

    private void addDay(){
        String day=(String)dayCombo.getSelectedItem(), open=(String)openCombo.getSelectedItem(), close=(String)closeCombo.getSelectedItem();
        if(open==null||close==null||toMinutes(close)<=toMinutes(open)){JOptionPane.showMessageDialog(this,"Jam tutup harus setelah jam buka.","Jadwal tidak valid",JOptionPane.WARNING_MESSAGE);return;}
        for(int i=0;i<model.getRowCount();i++)if(day.equals(model.getValueAt(i,0))){model.setValueAt(open,i,1);model.setValueAt(close,i,2);model.setValueAt("Buka",i,3);return;}
        model.addRow(new Object[]{day,open,close,"Buka"});
    }
    private int toMinutes(String t){String[] a=t.split(":");return Integer.parseInt(a[0])*60+Integer.parseInt(a[1]);}

    public void setFieldOptions(String[] names,String[] ids){
        String prev=getSelectedFieldId();fieldCombo.removeAllItems();fieldIds=ids==null?new String[0]:ids.clone();
        if(names==null||names.length==0){fieldIds=new String[0];fieldCombo.addItem("Belum ada lapangan");fieldCombo.setEnabled(false);model.setRowCount(0);return;}
        fieldCombo.setEnabled(true);int selected=0;
        for(int i=0;i<names.length;i++){fieldCombo.addItem(names[i]);if(i<fieldIds.length&&fieldIds[i].equals(prev))selected=i;}
        fieldCombo.setSelectedIndex(selected);
    }
    public String getSelectedFieldId(){int i=fieldCombo.getSelectedIndex();return i>=0&&i<fieldIds.length?fieldIds[i]:null;}
    public void selectFieldId(String fieldId) {
        if (fieldId == null) return;
        for (int i = 0; i < fieldIds.length; i++) {
            if (fieldId.equals(fieldIds[i])) {
                fieldCombo.setSelectedIndex(i);
                return;
            }
        }
    }
    public void setScheduleRows(String[][] rows){model.setRowCount(0);if(rows!=null)for(String[] r:rows)model.addRow(new Object[]{r[0],r[1],r[2],"Buka"});}
    public String[][] getScheduleRows(){String[][] a=new String[model.getRowCount()][3];for(int i=0;i<a.length;i++)for(int j=0;j<3;j++)a[i][j]=String.valueOf(model.getValueAt(i,j));return a;}
    public void setOnSave(Runnable r){onSave=r;}
    public void setOnFieldChanged(Runnable r){onFieldChanged=r;}
}
