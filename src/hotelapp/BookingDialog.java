package hotelapp;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;

public class BookingDialog extends JDialog {

    private final HotelService service;
    private final Room room;
    private final LocalDate from;
    private final LocalDate to;

    private final JTextField tfName = new JTextField();
    private final JTextField tfEmail = new JTextField();
    private final JTextField tfPhone = new JTextField();

    private final JComboBox<String> cbPayMode = new JComboBox<>(new String[]{"CARD","UPI"});
    private final JTextField tfCredential = new JTextField();
    private final JTextField tfPromo = new JTextField();

    private final JLabel lbQuote = new JLabel();

    public BookingDialog(Frame owner, HotelService service, Room room, LocalDate from, LocalDate to) {
        super(owner, "Book Room " + room.getNumber(), true);
        this.service = service; this.room = room; this.from = from; this.to = to;

        setSize(560, 520);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(12,12));
        root.setBorder(new EmptyBorder(12,12,12,12));
        setContentPane(root);

        root.add(UIUtils.title("🛏  Room " + room.getNumber() + " — " + room.getType() + " | ₹" + room.getPricePerNight() + "/night"), BorderLayout.NORTH);

        JPanel form = UIUtils.grid(2, 12, 10,
                UIUtils.label("Name"), tfName,
                UIUtils.label("Email"), tfEmail,
                UIUtils.label("Phone"), tfPhone,
                UIUtils.label("Promo code"), tfPromo,
                UIUtils.label("Payment mode"), cbPayMode,
                UIUtils.label("Card/UPI id"), tfCredential
        );
        root.add(form, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        lbQuote.setBorder(new EmptyBorder(8,8,8,8));
        bottom.add(lbQuote, BorderLayout.CENTER);

        JPanel actions = UIUtils.hbox(10,
                UIUtils.button("Price Quote", e -> quote()),
                UIUtils.buttonPrimary("Pay & Confirm", e -> payAndConfirm())
        );
        actions.setBorder(new EmptyBorder(8,0,0,0));
        bottom.add(actions, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        cbPayMode.addActionListener(e -> tfCredential.setToolTipText(cbPayMode.getSelectedItem().equals("CARD") ?
                "Enter 16-digit card number" : "Enter yourname@upi"));
        quote();
    }

    private void quote() {
        var pb = service.quote(room, from, to, tfPromo.getText());
        lbQuote.setText(String.format("<html><b>Quote</b>: Base ₹%.2f − Discount ₹%.2f + Tax ₹%.2f = <b>Total ₹%.2f</b><br/>" +
                        "<i>Promos:</i> WELCOME10 (10%% up to 1500) • WEEKEND5 (5%%)</html>",
                pb.base(), pb.discount(), pb.tax(), pb.total()));
    }

    private void payAndConfirm() {
        if (tfName.getText().isBlank() || tfEmail.getText().isBlank() || tfPhone.getText().isBlank()) {
            UIUtils.toast(this, "Enter customer details."); return;
        }
        Customer c = new Customer(tfName.getText(), tfEmail.getText(), tfPhone.getText());
        try {
            Booking b = service.createBooking(c, room, from, to,
                    cbPayMode.getSelectedItem().toString(), tfCredential.getText(), tfPromo.getText());
            UIUtils.showMultiline(this, "Booking Confirmed",
                    "Booking ID: " + b.getId() + "\nTransaction: " + b.getTransactionId());
            dispose();
        } catch (Exception ex) {
            UIUtils.toast(this, ex.getMessage());
        }
    }
}
