package hotelapp;

import javax.swing.*;
import java.time.LocalDate;

public class JDateField extends JPanel {
    private final JSpinner day;
    private final JSpinner month;
    private final JSpinner year;

    public JDateField(LocalDate date) {
        setOpaque(false);
        day = new JSpinner(new SpinnerNumberModel(date.getDayOfMonth(), 1, 31, 1));
        month = new JSpinner(new SpinnerNumberModel(date.getMonthValue(), 1, 12, 1));
        year = new JSpinner(new SpinnerNumberModel(date.getYear(), 2024, 2032, 1));

        add(new JLabel("📅"));
        add(day); add(new JLabel("/")); add(month); add(new JLabel("/")); add(year);
    }

    public LocalDate getDate() {
        int d = (Integer) day.getValue();
        int m = (Integer) month.getValue();
        int y = (Integer) year.getValue();
        d = Math.min(d, LocalDate.of(y, m, 1).lengthOfMonth());
        return LocalDate.of(y, m, d);
    }
}
