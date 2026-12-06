package com.sportfield.ui.admin;

import com.sportfield.service.PaymentService;
import com.sportfield.ui.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class PaymentVerificationPanel extends JPanel {
    private final PaymentService service = new PaymentService();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID","Reservasi","Kode","Customer","Lapangan","Metode","Jumlah","Status","Catatan"},0) {
        @Override public boolean isCellEditable(int row,int column){return false;}
    };
    private final JTable table = new JTable(model);
    private Runnable onPaymentUpdated;

    public PaymentVerificationPanel() {
        setBackground(Theme.BG_MAIN);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(28,30,28,30));
        JLabel title=new JLabel("Verifikasi Pembayaran");
        title.setFont(Theme.FONT_TITLE); title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle=new JLabel("Setujui atau tolak pembayaran customer.");
        subtitle.setFont(Theme.FONT_BODY); subtitle.setForeground(Theme.TEXT_SECONDARY);
        JPanel heading=new JPanel();heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading,BoxLayout.Y_AXIS));
        heading.add(title);heading.add(subtitle);add(heading,BorderLayout.NORTH);

        table.setRowHeight(42);table.setFont(Theme.FONT_BODY);
        table.getTableHeader().setFont(Theme.FONT_SMALL.deriveFont(Font.BOLD));
        JPanel card=new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),new EmptyBorder(16,16,16,16)));
        card.add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton approve=new JButton("Setujui"); JButton reject=new JButton("Tolak");
        approve.addActionListener(e->verify(true)); reject.addActionListener(e->verify(false));
        actions.add(approve);actions.add(reject);card.add(actions,BorderLayout.SOUTH);
        add(card,BorderLayout.CENTER);
        refresh();
    }

    public void setOnPaymentUpdated(Runnable callback) {
        this.onPaymentUpdated = callback;
    }

    public void refresh() {
        SwingWorker<java.util.List<String[]>,Void> worker=new SwingWorker<>() {
            @Override protected java.util.List<String[]> doInBackground() throws Exception{
                return service.findAll();
            }
            @Override protected void done(){
                try{
                    model.setRowCount(0);
                    for(String[] r:get()) {
                        String note = r.length > 9 && r[9] != null && !r[9].isBlank() ? r[9] : "-";
                        model.addRow(new Object[]{
                                r[0],r[1],r[2],r[3],r[4],r[5],r[6],r[7],note});
                    }
                }catch(Exception ex){
                    JOptionPane.showMessageDialog(PaymentVerificationPanel.this,
                            "Pembayaran tidak dapat dimuat.","Database",JOptionPane.ERROR_MESSAGE);
                }
            }
        };worker.execute();
    }

    private void verify(boolean approve) {
        int row=table.getSelectedRow();
        if(row<0){JOptionPane.showMessageDialog(this,"Pilih pembayaran terlebih dahulu.");return;}
        long id=Long.parseLong(String.valueOf(model.getValueAt(row,0)));
        String code=String.valueOf(model.getValueAt(row,2));
        String status=String.valueOf(model.getValueAt(row,7));
        if(!"PENDING".equals(status)&&!"WAITING_VERIFICATION".equals(status)){
            JOptionPane.showMessageDialog(this,"Pembayaran ini sudah diproses.");return;
        }
        String note="";
        if(approve){
            int confirm=JOptionPane.showConfirmDialog(this,
                    "Setujui pembayaran untuk reservasi "+code+"?",
                    "Konfirmasi Persetujuan",JOptionPane.YES_NO_OPTION);
            if(confirm!=JOptionPane.YES_OPTION)return;
        }else{
            note=JOptionPane.showInputDialog(this,"Alasan penolakan:");
            if(note==null||note.isBlank())return;
        }
        String rejectionNote = note;
        SwingWorker<Void,Void> worker=new SwingWorker<>() {
            @Override protected Void doInBackground() throws Exception{
                service.verify(id,approve,rejectionNote);return null;
            }
            @Override protected void done(){
                try{
                    get();
                    refresh();
                    if (onPaymentUpdated != null) onPaymentUpdated.run();
                    JOptionPane.showMessageDialog(PaymentVerificationPanel.this,
                            approve?"Pembayaran disetujui.":"Pembayaran ditolak.");
                }catch(Exception ex){
                    Throwable cause=ex.getCause()==null?ex:ex.getCause();
                    JOptionPane.showMessageDialog(PaymentVerificationPanel.this,
                            "Gagal memproses pembayaran: "+cause.getMessage(),
                            "Database",JOptionPane.ERROR_MESSAGE);
                }
            }
        };worker.execute();
    }
}
