package hotelapp;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public class Booking {
    private final String id;
    private final Customer customer;
    private final String roomNumber;
    private final LocalDate fromDate;
    private final LocalDate toDate;
    private final int nights;
    private final double amountPaid;
    private BookingStatus status = BookingStatus.CONFIRMED;
    private final String transactionId;
    private final LocalDate createdAt;

    public Booking(Customer customer, String roomNumber, LocalDate fromDate, LocalDate toDate,
                   double amountPaid, String transactionId) {
        this.id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.customer = customer;
        this.roomNumber = roomNumber;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.nights = (int) ChronoUnit.DAYS.between(fromDate, toDate);
        this.amountPaid = amountPaid;
        this.transactionId = transactionId;
        this.createdAt = LocalDate.now();
    }

    // for loading
    public Booking(String id, Customer customer, String roomNumber, LocalDate fromDate, LocalDate toDate,
                   int nights, double amountPaid, BookingStatus status, String transactionId, LocalDate createdAt) {
        this.id = id; this.customer = customer; this.roomNumber = roomNumber;
        this.fromDate = fromDate; this.toDate = toDate; this.nights = nights;
        this.amountPaid = amountPaid; this.status = status; this.transactionId = transactionId; this.createdAt = createdAt;
    }

    public String getId(){ return id; }
    public Customer getCustomer(){ return customer; }
    public String getRoomNumber(){ return roomNumber; }
    public LocalDate getFromDate(){ return fromDate; }
    public LocalDate getToDate(){ return toDate; }
    public int getNights(){ return nights; }
    public double getAmountPaid(){ return amountPaid; }
    public BookingStatus getStatus(){ return status; }
    public void setStatus(BookingStatus s){ this.status = s; }
    public String getTransactionId(){ return transactionId; }
    public LocalDate getCreatedAt(){ return createdAt; }
}
