package com.sportfield.ui.admin;
import com.sportfield.model.*;
import com.sportfield.ui.Theme;
import java.awt.*;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Jam operasional mingguan; perubahan diperiksa terhadap reservasi aktif oleh service. */
public class ManageSchedulePanel extends JPanel {
 private final JComboBox<String> fieldCombo=new JComboBox<>();
 private List<SportField> fields=List.of();
 private Map<String,List<OpeningHours>> schedules=Map.of();
 private final DefaultTableModel model=new DefaultTableModel(new String[]{"Hari","Buka","Tutup","Libur"},0){
  public boolean isCellEditable(int r,int c){return c>0;}
  public Class<?> getColumnClass(int c){return c==3?Boolean.class:String.class;}
 };
 private final JTable table=new JTable(model);
 private Runnable onSave;
 public ManageSchedulePanel(){
  super(new BorderLayout(16,24));setBackground(Theme.BG_MAIN);setBorder(BorderFactory.createEmptyBorder(24,24,24,24));
  JPanel top=new JPanel(new GridLayout(0,1,0,12));top.setOpaque(false);
  JLabel title=new JLabel("Jadwal operasional mingguan");title.setFont(Theme.FONT_TITLE);top.add(title);top.add(fieldCombo);add(top,BorderLayout.NORTH);
  String[] hours=new String[24];for(int h=0;h<24;h++)hours[h]=String.format("%02d:00",h);
  table.setRowHeight(48);table.setFont(Theme.FONT_BODY);table.setShowGrid(false);table.getTableHeader().setReorderingAllowed(false);
  table.getColumnModel().getColumn(1).setCellEditor(new DefaultCellEditor(new JComboBox<>(hours)));
  table.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(new JComboBox<>(hours)));
  add(new JScrollPane(table));JButton save=new JButton("Simpan jadwal");save.addActionListener(e->{if(table.isEditing())table.getCellEditor().stopCellEditing();if(onSave!=null)onSave.run();});
  JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.setOpaque(false);actions.add(save);add(actions,BorderLayout.SOUTH);
  fieldCombo.addActionListener(e->showSelected());
 }
 public void setFieldOptions(List<SportField> fields){String id=getSelectedFieldId();this.fields=List.copyOf(fields);fieldCombo.removeAllItems();for(SportField f:fields)fieldCombo.addItem(f.name());for(int i=0;i<fields.size();i++)if(fields.get(i).id().equals(id))fieldCombo.setSelectedIndex(i);showSelected();}
 public void setSchedules(Map<String,List<OpeningHours>> schedules){this.schedules=Map.copyOf(schedules);showSelected();}
 private void showSelected(){int i=fieldCombo.getSelectedIndex();if(i<0||i>=fields.size())return;SportField f=fields.get(i);List<OpeningHours> rows=schedules.get(f.id());if(rows==null)setSchedule(f.opening().toString(),f.closing().toString());else setHours(rows);}
 private void setHours(List<OpeningHours> rows){model.setRowCount(0);String[] days={"Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu"};for(OpeningHours h:rows)model.addRow(new Object[]{days[h.weekday()-1],h.opening().toString(),h.closing().toString(),h.closed()});}
 public List<OpeningHours> getHours(){if(table.isEditing())table.getCellEditor().stopCellEditing();java.util.ArrayList<OpeningHours> rows=new java.util.ArrayList<>();for(int i=0;i<7;i++)rows.add(new OpeningHours(i+1,LocalTime.parse(model.getValueAt(i,1).toString()),LocalTime.parse(model.getValueAt(i,2).toString()),Boolean.TRUE.equals(model.getValueAt(i,3))));return List.copyOf(rows);}
 public void setSchedule(String open,String close){java.util.ArrayList<OpeningHours> rows=new java.util.ArrayList<>();for(int d=1;d<=7;d++)rows.add(new OpeningHours(d,LocalTime.parse(open),LocalTime.parse(close),false));setHours(rows);}
 public String getSelectedFieldId(){int i=fieldCombo.getSelectedIndex();return i>=0&&i<fields.size()?fields.get(i).id():null;}
 public String getJamBuka(){return model.getValueAt(0,1).toString();}
 public String getJamTutup(){return model.getValueAt(0,2).toString();}
 public void setOnSave(Runnable callback){onSave=callback;}
}
