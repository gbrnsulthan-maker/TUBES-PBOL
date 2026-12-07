package com.sportfield;

import com.sportfield.database.Database;
import com.sportfield.model.*;
import com.sportfield.service.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

public final class RestoredFeaturesTest {
    private static int checks;
    private static void check(boolean value,String label) { if(!value)throw new AssertionError(label);checks++; }
    private static void rejected(Runnable action) { try {action.run();}catch(IllegalArgumentException e){checks++;return;}throw new AssertionError("Expected rejection"); }
    public static void main(String[] args) throws Exception {
        Database db=TestDatabases.create(Files.createTempDirectory("sportfield-restored-"));db.initialize();
        AuthService auth=new AuthService(db);auth.createInitialAdmin();User admin=auth.login("admin@sportfield.com","admin123");
        User customer=auth.register("Customer Test","customer@example.com","081234567890","secret123","secret123");
        FieldService fields=new FieldService(db);fields.seedFields();BookingService bookings=new BookingService(db);
        rejected(()->auth.setUserActive(customer,customer.id(),false));
        auth.setUserActive(admin,customer.id(),false);rejected(()->auth.login(customer.email(),"secret123"));rejected(()->bookings.list(customer));
        rejected(()->auth.setUserActive(admin,admin.id(),false));auth.setUserActive(admin,customer.id(),true);
        check(auth.login(customer.email(),"secret123").active(),"Reactivate customer");
        fields.saveCategory(admin,null,"Padel",true);
        SportField field=fields.save(admin,new SportField(null,"Padel Indoor",SportField.SportType.valueOf("PADEL"),150000,LocalTime.of(8,0),LocalTime.of(22,0),true,"Court description","","Bandung","Parkir, ruang ganti","INDOOR"));
        check(fields.list().stream().anyMatch(f->f.id().equals(field.id())&&f.location().equals("Bandung")&&f.facilities().contains("Parkir")),"Field metadata persistence");
        fields.saveCategory(admin,"PADEL","PADEL TENNIS",true);
        check(fields.list().stream().anyMatch(f->f.id().equals(field.id())&&f.type().name().equals("PADEL TENNIS")),"Category rename cascades");
        LocalDate day=LocalDate.now().plusDays(2);BookingRequest request=new BookingRequest(field.id(),day,LocalTime.of(10,0),1,150000);
        fields.saveCategory(admin,"PADEL TENNIS","PADEL TENNIS",false);rejected(()->bookings.book(customer,request,PaymentMethod.QRIS));
        check(!bookings.availability(field.id(),day).slots()[2],"Inactive category unavailable");
        fields.saveCategory(admin,"PADEL TENNIS","PADEL TENNIS",true);
        List<OpeningHours> hours=new ArrayList<>(fields.schedule(field.id()));int index=day.getDayOfWeek().getValue()-1;
        hours.set(index,new OpeningHours(index+1,LocalTime.of(9,0),LocalTime.of(18,0),true));fields.saveSchedule(admin,field.id(),hours);
        rejected(()->bookings.book(customer,request,PaymentMethod.QRIS));
        check(!bookings.availability(field.id(),day).slots()[0],"Closed day unavailable");
        hours.set(index,new OpeningHours(index+1,LocalTime.of(9,0),LocalTime.of(18,0),false));fields.saveSchedule(admin,field.id(),hours);
        check(bookings.availability(field.id(),day).field().opening().equals(LocalTime.of(9,0)),"Weekday-specific opening");
        Reservation qris=bookings.book(customer,request,PaymentMethod.QRIS);
        check(qris.payment().status()==Payment.Status.BELUM_DIBAYAR,"QRIS waits for verification");
        rejected(()->bookings.verifyPayment(customer,qris.id(),true,""));rejected(()->bookings.verifyPayment(admin,qris.id(),false,""));
        bookings.verifyPayment(admin,qris.id(),false,"Pembayaran belum masuk");
        check(bookings.paymentHistory(admin).get(0).note().equals("Pembayaran belum masuk"),"Rejection history");
        check(bookings.list(customer).get(0).payment().status()==Payment.Status.BELUM_DIBAYAR,"Rejected payment remains unpaid");
        bookings.verifyPayment(admin,qris.id(),true,"Diterima");
        check(bookings.list(customer).get(0).payment().status()==Payment.Status.LUNAS,"Admin approves QRIS");
        rejected(()->bookings.verifyPayment(admin,qris.id(),true,"duplicate"));
        hours.set(index,new OpeningHours(index+1,LocalTime.of(11,0),LocalTime.of(18,0),false));rejected(()->fields.saveSchedule(admin,field.id(),hours));
        bookings.cancel(customer,qris.id());
        check(bookings.list(customer).get(0).status()==Reservation.Status.PENGAJUAN_PEMBATALAN,"Paid booking requests cancellation");
        check(!bookings.availability(field.id(),day).slots()[1],"Request retains occupied slot");
        rejected(()->bookings.approveCancellation(customer,qris.id()));bookings.approveCancellation(admin,qris.id());
        check(bookings.availability(field.id(),day).slots()[1],"Approval releases slot");
        check(bookings.list(customer).get(0).status()==Reservation.Status.DIBATALKAN,"Approved cancellation persisted");
        rejected(()->bookings.approveCancellation(admin,qris.id()));
        Reservation transfer=bookings.book(customer,request,PaymentMethod.TRANSFER);
        check(transfer.payment().status()==Payment.Status.BELUM_DIBAYAR,"Transfer no automatic payment");
        check(bookings.paymentHistory(admin).size()==2,"Audit history retained");
        System.out.println("PASS: "+checks+" restored-feature MySQL checks");
    }
}
