package ui;

import ui.auth.LoginFrame;
import ui.common.Theme;

import javax.swing.*;

/**
 * Entry point. Run this class in NetBeans (Run File / set as Main Class).
 * Owner: FE Dev 1.
 */
public class PharmacyApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
