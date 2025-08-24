package hotelapp;

import java.util.Locale;
import java.util.Random;

public class PaymentGateway {

    public static class Result {
        public final boolean success;
        public final String transactionId;
        public final String message;

        Result(boolean success, String transactionId, String message) {
            this.success = success; this.transactionId = transactionId; this.message = message;
        }
    }

    // Simple Luhn check for card numbers
    public static boolean isValidCard(String number) {
        String n = number.replaceAll("\\s+","");
        if (!n.matches("\\d{12,19}")) return false;
        int sum=0; boolean alt=false;
        for (int i=n.length()-1;i>=0;i--){
            int d = n.charAt(i)-'0';
            if (alt) { d *= 2; if (d>9) d-=9; }
            sum += d; alt = !alt;
        }
        return sum % 10 == 0;
    }

    public static Result payByCard(double amount, String cardNumber, String name, String expiryMMYY) {
        if (!isValidCard(cardNumber)) return new Result(false, null, "Invalid card number (Luhn failed).");
        if (!expiryMMYY.matches("\\d{2}/\\d{2}")) return new Result(false, null, "Invalid expiry format.");
        return new Result(true, txn("CARD"), String.format(Locale.US, "₹%.2f charged to card.", amount));
    }

    public static Result payByUPI(double amount, String upiId) {
        if (!upiId.matches("[\\w.-]+@[\\w]+")) return new Result(false, null, "Invalid UPI id.");
        return new Result(true, txn("UPI"), String.format(Locale.US, "₹%.2f collected via UPI.", amount));
    }

    public static String txn(String prefix) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random r = new Random();
        StringBuilder sb = new StringBuilder(prefix).append("-");
        for (int i=0;i<8;i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }
}
