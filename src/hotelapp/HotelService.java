package hotelapp;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

public class HotelService {

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private final Map<String, Booking> bookings = new LinkedHashMap<>();

    private final Path dataDir = Path.of(System.getProperty("user.home"), "hotelapp-data");
    private final Path roomsCsv = dataDir.resolve("rooms.csv");
    private final Path bookingsCsv = dataDir.resolve("bookings.csv");

    public HotelService() {
        try { Files.createDirectories(dataDir); } catch (IOException ignored) {}
        load();
    }

    // ---------- Rooms ----------
    public void addRoom(Room r){ rooms.put(r.getNumber(), r); saveRooms(); }
    public void deleteRoom(String number){ rooms.remove(number); saveRooms(); }
    public Room getRoom(String number){ return rooms.get(number); }
    public List<Room> getAllRooms(){ return new ArrayList<>(rooms.values()); }

    // ---------- Search ----------
    public List<Room> searchRooms(RoomType type, int guests, double maxPrice, String query,
                                  LocalDate from, LocalDate to, boolean onlyAvailable) {
        return rooms.values().stream()
                .filter(r -> r.getType()==type)
                .filter(r -> r.getCapacity()>=guests)
                .filter(r -> r.getPricePerNight()<=maxPrice)
                .filter(r -> query.isEmpty() || r.getNumber().contains(query))
                .filter(r -> !onlyAvailable || isAvailable(r.getNumber(), from, to))
                .sorted(Comparator.comparingDouble(Room::getPricePerNight))
                .collect(Collectors.toList());
    }

    public boolean isAvailable(String roomNo, LocalDate from, LocalDate to) {
        for (Booking b : bookings.values()) {
            if (!b.getRoomNumber().equals(roomNo)) continue;
            if (b.getStatus() == BookingStatus.CANCELLED) continue;
            // date overlap check: [from, to)
            boolean overlap = !(to.compareTo(b.getFromDate()) <= 0 || from.compareTo(b.getToDate()) >= 0);
            if (overlap) return false;
        }
        return true;
    }

    public List<Room> suggestAlternatives(int guests, LocalDate from, LocalDate to, int limit) {
        return rooms.values().stream()
                .filter(r -> r.getCapacity()>=guests)
                .filter(r -> isAvailable(r.getNumber(), from, to))
                .sorted(Comparator.comparingInt(Room::getCapacity).thenComparing(Room::getPricePerNight))
                .limit(limit)
                .collect(Collectors.toList());
    }

    // ---------- Bookings ----------
    public record PriceBreakdown(double base, double tax, double discount, double total) {}
    public PriceBreakdown quote(Room room, LocalDate from, LocalDate to, String promoCode) {
        int nights = (int) ChronoUnit.DAYS.between(from, to);
        double base = room.getPricePerNight() * nights;
        double discount = 0.0;
        if (promoCode != null) {
            String p = promoCode.trim().toUpperCase();
            if (p.equals("WELCOME10")) discount = Math.min(base * 0.10, 1500);
            if (p.equals("WEEKEND5")) discount = base * 0.05;
        }
        double taxable = Math.max(base - discount, 0);
        double tax = taxable * 0.12; // 12% GST mock
        double total = taxable + tax;
        return new PriceBreakdown(base, tax, discount, total);
    }

    public Booking createBooking(Customer c, Room room, LocalDate from, LocalDate to,
                                 String paymentMode, String credential, String promo) {
        if (!isAvailable(room.getNumber(), from, to)) throw new IllegalStateException("Room not available");
        PriceBreakdown pb = quote(room, from, to, promo);
        PaymentGateway.Result pr;
        if ("CARD".equals(paymentMode)) pr = PaymentGateway.payByCard(pb.total, credential, c.getName(), "12/29");
        else pr = PaymentGateway.payByUPI(pb.total, credential);
        if (!pr.success) throw new IllegalStateException("Payment failed: " + pr.message);

        Booking b = new Booking(c, room.getNumber(), from, to, pb.total, pr.transactionId);
        bookings.put(b.getId(), b);
        saveBookings();
        return b;
    }

    public Booking getBooking(String id){ return bookings.get(id); }
    public List<Booking> getAllBookings(){ return bookings.values().stream()
            .sorted(Comparator.comparing(Booking::getCreatedAt).reversed()).collect(Collectors.toList()); }

    public static class CancelResult {
        public final String status; public final double refund; public final String message;
        public CancelResult(String status, double refund, String message) {
            this.status=status; this.refund=refund; this.message=message;
        }
    }

    public CancelResult cancelBooking(String id) {
        Booking b = bookings.get(id);
        if (b==null) return new CancelResult("NotFound", 0, "Booking not found.");
        if (b.getStatus() == BookingStatus.CANCELLED) return new CancelResult("AlreadyCancelled", 0, "Already cancelled.");

        // policy: if cancelled within 24h of creation -> full refund, else 90% refund (10% fee)
        double refund = b.getCreatedAt().plusDays(1).isAfter(LocalDate.now()) ? b.getAmountPaid() : b.getAmountPaid()*0.90;
        b.setStatus(BookingStatus.CANCELLED);
        saveBookings();
        return new CancelResult("Cancelled", refund, "Refund will be processed to original payment method.");
    }

    public File exportReceipt(Booking b) {
        File f = dataDir.resolve("receipt_" + b.getId() + ".txt").toFile();
        Room r = rooms.get(b.getRoomNumber());
        try (PrintWriter out = new PrintWriter(new FileWriter(f))) {
            out.println("=== HOTEL RESERVATION RECEIPT ===");
            out.println("Booking ID    : " + b.getId());
            out.println("Transaction   : " + b.getTransactionId());
            out.println("Customer      : " + b.getCustomer().getName() + " | " + b.getCustomer().getPhone());
            out.println("Email         : " + b.getCustomer().getEmail());
            out.println("Room          : " + r.getNumber() + " (" + r.getType() + ")");
            out.println("Dates         : " + b.getFromDate() + " to " + b.getToDate() + " (" + b.getNights() + " nights)");
            out.println(String.format("Amount Paid   : ₹%.2f", b.getAmountPaid()));
            out.println("Status        : " + b.getStatus());
            out.println("=================================");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return f;
    }

    // ---------- Persistence (CSV) ----------
    private void load() {
        rooms.clear(); bookings.clear();
        // rooms
        if (Files.exists(roomsCsv)) {
            try (BufferedReader br = Files.newBufferedReader(roomsCsv)) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty() || line.startsWith("#")) continue;
                    String[] p = line.split(",", -1);
                    rooms.put(p[0], new Room(p[0], RoomType.valueOf(p[1]), Integer.parseInt(p[2]), Double.parseDouble(p[3])));
                }
            } catch (Exception ignored) {}
        }
        // bookings
        if (Files.exists(bookingsCsv)) {
            try (BufferedReader br = Files.newBufferedReader(bookingsCsv)) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty() || line.startsWith("#")) continue;
                    String[] p = line.split(",", -1);
                    Booking b = new Booking(
                            p[0],
                            new Customer(p[1], p[2], p[3]),
                            p[4],
                            LocalDate.parse(p[5]),
                            LocalDate.parse(p[6]),
                            Integer.parseInt(p[7]),
                            Double.parseDouble(p[8]),
                            BookingStatus.valueOf(p[9]),
                            p[10],
                            LocalDate.parse(p[11])
                    );
                    bookings.put(b.getId(), b);
                }
            } catch (Exception ignored) {}
        }
    }

    private void saveRooms() {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(roomsCsv))) {
            out.println("#number,type,capacity,pricePerNight");
            for (Room r : rooms.values()) {
                out.printf("%s,%s,%d,%.2f%n", r.getNumber(), r.getType(), r.getCapacity(), r.getPricePerNight());
            }
        } catch (IOException ignored) {}
    }

    private void saveBookings() {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(bookingsCsv))) {
            out.println("#id,custName,custEmail,custPhone,room,from,to,nights,amount,status,txn,createdAt");
            for (Booking b : bookings.values()) {
                out.printf("%s,%s,%s,%s,%s,%s,%s,%d,%.2f,%s,%s,%s%n",
                        b.getId(), b.getCustomer().getName(), b.getCustomer().getEmail(), b.getCustomer().getPhone(),
                        b.getRoomNumber(), b.getFromDate(), b.getToDate(), b.getNights(), b.getAmountPaid(),
                        b.getStatus(), b.getTransactionId(), b.getCreatedAt());
            }
        } catch (IOException ignored) {}
    }
}
