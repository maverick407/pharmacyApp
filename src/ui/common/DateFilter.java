package ui.common;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * "From / To" date filter for list screens. An empty box means no limit.
 * A wrong date (or From after To) turns red and matches nothing.
 * Owner: FE Dev 1 (shared, FE Dev 2 uses it too).
 */
public class DateFilter extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JTextField from = new JTextField(8);
    private final JTextField to = new JTextField(8);

    public DateFilter(Runnable reload) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 0));
        setOpaque(false);
        add(new JLabel("From"));
        add(from);
        add(new JLabel("To"));
        add(to);
        for (JTextField f : new JTextField[]{from, to}) {
            f.addActionListener(e -> reload.run());
            BasePanel.liveSearch(f, reload);
        }
        from.getAccessibleContext().setAccessibleName("From date");
        to.getAccessibleContext().setAccessibleName("To date");
        isValidRange();
    }

    /** Checks both boxes and marks wrong ones in red. */
    public final boolean isValidRange() {
        boolean okFrom = isDate(from), okTo = isDate(to);
        boolean order = true;
        if (okFrom && okTo) {
            LocalDate f = value(from), t = value(to);
            order = f == null || t == null || !f.isAfter(t);
        }
        mark(from, okFrom && order, order);
        mark(to, okTo && order, order);
        return okFrom && okTo && order;
    }

    public boolean matches(LocalDate d) {
        if (!isValidRange()) return false;
        LocalDate f = value(from), t = value(to);
        return (f == null || !d.isBefore(f)) && (t == null || !d.isAfter(t));
    }

    private static void mark(JTextField f, boolean ok, boolean order) {
        f.setForeground(ok ? Theme.TEXT : Theme.DANGER);
        f.setToolTipText(ok ? "yyyy-mm-dd (empty = no limit)"
                : order ? "Date must be yyyy-mm-dd" : "'From' must not be after 'To'");
    }

    private static boolean isDate(JTextField f) {
        try { value(f); return true; }
        catch (DateTimeParseException ex) { return false; }
    }

    private static LocalDate value(JTextField f) {
        String s = f.getText().trim();
        return s.isEmpty() ? null : LocalDate.parse(s);
    }
}
