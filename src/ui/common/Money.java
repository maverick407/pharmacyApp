package ui.common;

/**
 * Reads a money amount typed by the user. Double.parseDouble accepts "NaN",
 * "Infinity" and "5d", so the format is checked first.
 * Owner: FE Dev 1.
 */
public final class Money {

    private Money() { }

    /** @throws NumberFormatException if the text is not a plain amount such as 150 or 150.50 */
    public static double parse(String text) {
        String t = text.trim();
        if (!t.matches("\\d{1,9}(\\.\\d{1,2})?"))
            throw new NumberFormatException("Not a valid amount: " + text);
        return Double.parseDouble(t);
    }
}
