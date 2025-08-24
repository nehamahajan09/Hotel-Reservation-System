package hotelapp;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.*;

    public class HotelApp extends JFrame {

        private final HotelService service = new HotelService();

        private final JTable roomTable = new JTable();
        private final JTable bookingTable = new JTable();
        private final JComboBox<RoomType> cbType = new JComboBox<>(RoomType.values());
        private final JSpinner spGuests = new JSpinner(new SpinnerNumberModel(2, 1, 8, 1));
        private final JSpinner spMaxPrice = new JSpinner(new SpinnerNumberModel(10000.0, 500.0, 50000.0, 500.0));
        private final JCheckBox chkOnlyAvailable = new JCheckBox("Only available");
        private final JDateField fromDate = new JDateField(LocalDate.now());
        private final JDateField toDate = new JDateField(LocalDate.now().plusDays(1));
        private final JTextField tfSearch = new JTextField();

        private final JLabel status = new JLabel("Ready.");

        public HotelApp() {
            super("Hotel Reservation System");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setMinimumSize(new Dimension(1180, 720));
            setLocationRelativeTo(null);

            UIUtils.applyAppFont();
            UIUtils.installRoundedLook();

            setLayout(new BorderLayout());
            add(buildTopBar(), BorderLayout.NORTH);
            add(buildTabs(), BorderLayout.CENTER);
            add(buildStatusBar(), BorderLayout.SOUTH);

            // load demo data on first run
            ensureDemoRooms();
            refreshRoomsTable();
            refreshBookingsTable();
        }

        private JComponent buildTopBar() {
            JPanel p = UIUtils.hbox(12,
                    UIUtils.title("🏨  Hotel Reservation System"),
                    Box.createHorizontalStrut(8),
                    UIUtils.badge("v1.0"),
                    new Box.Filler(new Dimension(0,0), new Dimension(9999,0), new Dimension(9999,0)),
                    UIUtils.button("🌓 Theme", e -> { UIUtils.toggleTheme(); SwingUtilities.updateComponentTreeUI(this); pack(); setSize(getWidth()+1, getHeight()+1);})
            );
            p.setBorder(new EmptyBorder(12,12,8,12));
            return p;
        }

        private JTabbedPane buildTabs() {
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Search & Book", buildSearchTab());
            tabs.addTab("My Bookings", buildBookingsTab());
            tabs.addTab("Admin", buildAdminTab());
            return tabs;
        }

        private JComponent buildStatusBar() {
            JPanel p = UIUtils.hbox(8, status);
            p.setBorder(new EmptyBorder(8,12,8,12));
            return p;
        }

        // --- Search & Book tab ----------------------------------------------------
        private JComponent buildSearchTab() {
            JPanel root = new JPanel(new BorderLayout(12,12));
            root.setBorder(new EmptyBorder(12,12,12,12));

            JPanel filters = UIUtils.grid(2, 8, 10,
                    UIUtils.label("From"), fromDate,
                    UIUtils.label("To"), toDate,
                    UIUtils.label("Room Type"), cbType,
                    UIUtils.label("Guests"), spGuests,
                    UIUtils.label("Max Price (₹)"), spMaxPrice,
                    UIUtils.label("Search text"), tfSearch,
                    new JLabel(), chkOnlyAvailable,
                    new JLabel(), UIUtils.button("🔎 Search", e -> refreshRoomsTable())
            );

            root.add(filters, BorderLayout.NORTH);

            roomTable.setFillsViewportHeight(true);
            roomTable.setRowHeight(28);
            roomTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            root.add(new JScrollPane(roomTable), BorderLayout.CENTER);

            JPanel actions = UIUtils.hbox(10,
                    UIUtils.buttonPrimary("Book Selected", e -> onBookSelected()),
                    UIUtils.button("Suggest Alternatives", e -> onSuggest())
            );
            actions.setBorder(new EmptyBorder(8,0,0,0));
            root.add(actions, BorderLayout.SOUTH);

            return root;
        }

        private void refreshRoomsTable() {
            LocalDate f = fromDate.getDate();
            LocalDate t = toDate.getDate();
            if (!t.isAfter(f)) {
                UIUtils.toast(this, "End date must be after start date.");
                return;
            }

            String query = tfSearch.getText().trim().toLowerCase();
            RoomType type = (RoomType) cbType.getSelectedItem();
            int guests = (Integer) spGuests.getValue();
            double maxPrice = (Double) spMaxPrice.getValue();
            boolean onlyAvail = chkOnlyAvailable.isSelected();

            List<Room> rooms = service.searchRooms(type, guests, maxPrice, query, f, t, onlyAvail);
            String[] cols = {"#", "Room No", "Type", "Capacity", "₹/Night", "Available"};
            Object[][] data = new Object[rooms.size()][cols.length];
            for (int i = 0; i < rooms.size(); i++) {
                Room r = rooms.get(i);
                data[i][0] = i+1;
                data[i][1] = r.getNumber();
                data[i][2] = r.getType();
                data[i][3] = r.getCapacity();
                data[i][4] = r.getPricePerNight();
                data[i][5] = service.isAvailable(r.getNumber(), f, t) ? "Yes" : "No";
            }
            roomTable.setModel(new DefaultTableModel(data, cols) {
                public boolean isCellEditable(int r, int c) { return false; }
            });
            UIUtils.fitTable(roomTable);
            status.setText("Found " + rooms.size() + " rooms.");
        }

        private void onSuggest() {
            LocalDate f = fromDate.getDate();
            LocalDate t = toDate.getDate();
            int guests = (Integer) spGuests.getValue();
            var suggestions = service.suggestAlternatives(guests, f, t, 5);
            if (suggestions.isEmpty()) {
                UIUtils.toast(this, "No alternatives found.");
                return;
            }
            StringBuilder sb = new StringBuilder("Closest alternatives:\n\n");
            for (Room r : suggestions) {
                sb.append(String.format("• Room %s — %s, cap %d, ₹%.2f/night\n",
                        r.getNumber(), r.getType(), r.getCapacity(), r.getPricePerNight()));
            }
            UIUtils.showMultiline(this, "Suggestions", sb.toString());
        }

        private void onBookSelected() {
            int sel = roomTable.getSelectedRow();
            if (sel < 0) { UIUtils.toast(this, "Select a room first."); return; }

            String roomNo = roomTable.getValueAt(sel, 1).toString();
            Room room = service.getRoom(roomNo);
            LocalDate f = fromDate.getDate();
            LocalDate t = toDate.getDate();

            if (!service.isAvailable(roomNo, f, t)) {
                UIUtils.toast(this, "Room not available for chosen dates.");
                return;
            }

            BookingDialog dialog = new BookingDialog(this, service, room, f, t);
            dialog.setVisible(true);
            refreshRoomsTable();
            refreshBookingsTable();
        }

        // --- Bookings tab ---------------------------------------------------------
        private JComponent buildBookingsTab() {
            JPanel root = new JPanel(new BorderLayout(12,12));
            root.setBorder(new EmptyBorder(12,12,12,12));

            bookingTable.setFillsViewportHeight(true);
            bookingTable.setRowHeight(28);
            root.add(new JScrollPane(bookingTable), BorderLayout.CENTER);

            JPanel actions = UIUtils.hbox(10,
                    UIUtils.button("View Receipt", e -> onReceipt()),
                    UIUtils.buttonPrimary("Cancel Booking", e -> onCancel())
            );
            actions.setBorder(new EmptyBorder(8,0,0,0));
            root.add(actions, BorderLayout.SOUTH);

            return root;
        }

        private void refreshBookingsTable() {
            List<Booking> all = service.getAllBookings();
            String[] cols = {"#", "Booking ID", "Customer", "Room", "Type", "From", "To", "Nights", "Amount (₹)", "Status"};
            Object[][] data = new Object[all.size()][cols.length];
            for (int i = 0; i < all.size(); i++) {
                Booking b = all.get(i);
                data[i][0] = i+1;
                data[i][1] = b.getId();
                data[i][2] = b.getCustomer().getName();
                data[i][3] = b.getRoomNumber();
                data[i][4] = service.getRoom(b.getRoomNumber()).getType();
                data[i][5] = b.getFromDate();
                data[i][6] = b.getToDate();
                data[i][7] = b.getNights();
                data[i][8] = String.format("%.2f", b.getAmountPaid());
                data[i][9] = b.getStatus();
            }
            bookingTable.setModel(new DefaultTableModel(data, cols) { public boolean isCellEditable(int r, int c){return false;}});
            UIUtils.fitTable(bookingTable);
            status.setText("Total bookings: " + all.size());
        }

        private Booking selectedBooking() {
            int sel = bookingTable.getSelectedRow();
            if (sel < 0) return null;
            String id = bookingTable.getValueAt(sel, 1).toString();
            return service.getBooking(id);
        }

        private void onReceipt() {
            Booking b = selectedBooking();
            if (b == null) { UIUtils.toast(this, "Select a booking."); return; }
            File f = service.exportReceipt(b);
            UIUtils.showMultiline(this, "Receipt exported",
                    "Saved to:\n" + f.getAbsolutePath());
        }

        private void onCancel() {
            Booking b = selectedBooking();
            if (b == null) { UIUtils.toast(this, "Select a booking."); return; }
            if (b.getStatus() == BookingStatus.CANCELLED) {
                UIUtils.toast(this, "Already cancelled.");
                return;
            }
            var conf = JOptionPane.showConfirmDialog(this, "Cancel booking " + b.getId() + "?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (conf == JOptionPane.YES_OPTION) {
                var result = service.cancelBooking(b.getId());
                refreshRoomsTable(); refreshBookingsTable();
                UIUtils.showMultiline(this, "Cancellation",
                        "Status: " + result.status + "\n" +
                                "Refund: ₹" + String.format("%.2f", result.refund) + "\n" +
                                "Message: " + result.message);
            }
        }

        // --- Admin tab ------------------------------------------------------------
        private JComponent buildAdminTab() {
            JPanel root = new JPanel(new BorderLayout(12,12));
            root.setBorder(new EmptyBorder(12,12,12,12));

            JTable t = new JTable();
            root.add(new JScrollPane(t), BorderLayout.CENTER);

            Runnable reload = () -> {
                var rooms = service.getAllRooms();
                String[] cols = {"#", "Room No", "Type", "Capacity", "₹/Night"};
                Object[][] data = new Object[rooms.size()][cols.length];
                for (int i = 0; i < rooms.size(); i++) {
                    Room r = rooms.get(i);
                    data[i][0] = i+1;
                    data[i][1] = r.getNumber();
                    data[i][2] = r.getType();
                    data[i][3] = r.getCapacity();
                    data[i][4] = r.getPricePerNight();
                }
                t.setModel(new DefaultTableModel(data, cols){ public boolean isCellEditable(int r,int c){return false;}});
                UIUtils.fitTable(t);
            };

            // ✅ Declare inputs separately
            JTextField tfNo = new JTextField();
            JComboBox<RoomType> cbT = new JComboBox<>(RoomType.values());
            JSpinner spC = new JSpinner(new SpinnerNumberModel(2,1,8,1));
            JSpinner spP = new JSpinner(new SpinnerNumberModel(3500.0, 500.0, 50000.0, 250.0));

            JButton addBtn = UIUtils.buttonPrimary("➕ Add Room", e -> {
                String no = tfNo.getText().trim();
                if (no.isEmpty()) { UIUtils.toast(this, "Room number required."); return; }
                if (service.getRoom(no) != null) { UIUtils.toast(this, "Room exists."); return; }
                service.addRoom(new Room(no, (RoomType) cbT.getSelectedItem(),
                        (Integer) spC.getValue(), (Double) spP.getValue()));
                tfNo.setText("");
                reload.run();
                refreshRoomsTable();
            });

            JPanel addBox = UIUtils.grid(2,6,10,
                    UIUtils.label("Room No"), tfNo,
                    UIUtils.label("Type"), cbT,
                    UIUtils.label("Capacity"), spC,
                    UIUtils.label("₹/Night"), spP,
                    new JLabel(), addBtn
            );
            root.add(addBox, BorderLayout.NORTH);

            JButton del = UIUtils.button("🗑 Delete Selected", e -> {
                int row = t.getSelectedRow();
                if (row < 0) { UIUtils.toast(this, "Select a row in Admin table."); return; }
                String no = t.getValueAt(row, 1).toString();
                var ok = JOptionPane.showConfirmDialog(this, "Delete room "+no+"?", "Confirm", JOptionPane.YES_NO_OPTION);
                if (ok == JOptionPane.YES_OPTION) {
                    service.deleteRoom(no);
                    reload.run(); refreshRoomsTable();
                }
            });
            root.add(UIUtils.hbox(10, del), BorderLayout.SOUTH);

            reload.run();
            return root;
        }


        private void ensureDemoRooms() {
            if (service.getAllRooms().isEmpty()) {
                service.addRoom(new Room("101", RoomType.STANDARD, 2, 2500));
                service.addRoom(new Room("102", RoomType.STANDARD, 3, 2800));
                service.addRoom(new Room("201", RoomType.DELUXE, 2, 4000));
                service.addRoom(new Room("202", RoomType.DELUXE, 4, 4500));
                service.addRoom(new Room("301", RoomType.SUITE, 4, 8000));
                service.addRoom(new Room("302", RoomType.SUITE, 6, 12000));
            }
        }

        public static void main(String[] args) {
            SwingUtilities.invokeLater(() -> new HotelApp().setVisible(true));
        }
    }


