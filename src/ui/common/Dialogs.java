package ui.common;

import javax.swing.*;
import java.awt.*;

/**
 * One place for all message / confirm dialogs, so every screen looks the same.
 * Screens catch the back-end custom exceptions (InvalidInputException,
 * DuplicateRecordException, InsufficientStockException, ExpiredMedicineException,
 * UnauthorizedAccessException) and pass them to {@link #error(Component, Exception)}.
 * Owner: FE Dev 1.
 */
public final class Dialogs {

    private Dialogs() { }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void success(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Warning", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** Shows the exception's simple class name as the title and its message as the body. */
    public static void error(Component parent, Exception ex) {
        JOptionPane.showMessageDialog(parent, ex.getMessage(),
                ex.getClass().getSimpleName(), JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Asks for a short text (for example a rejection reason). Returns null if cancelled. */
    public static String ask(Component parent, String msg) {
        return JOptionPane.showInputDialog(parent, msg, "Input required", JOptionPane.QUESTION_MESSAGE);
    }

    /**
     * Shows a form panel inside an OK / Cancel dialog.
     * @return true if the user pressed OK
     */
    public static boolean form(Component parent, String title, JComponent form) {
        int r = JOptionPane.showConfirmDialog(parent, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return r == JOptionPane.OK_OPTION;
    }

    public static Window windowOf(Component c) {
        return SwingUtilities.getWindowAncestor(c);
    }
}
