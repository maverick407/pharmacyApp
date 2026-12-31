package ui.common;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

/**
 * Shared colours, fonts and borders for the whole Swing UI.
 * Owner: FE Dev 1 (UI Theme & Shared Swing Components).
 * FE Dev 2 must reuse these values instead of hard-coding colours.
 */
public final class Theme {

    private Theme() { }

    // ---- Brand colours ----
    // Semantic palette from the "20-Year Swing Architect" guide: colour carries meaning,
    // and is always paired with a text label / symbol (never colour alone).
    public static final Color PRIMARY      = new Color(0x0F4C81);   // deep blue: trust, focus, commit
    public static final Color PRIMARY_DARK = new Color(0x0B3A63);
    public static final Color ACCENT       = new Color(0x15803D);   // forest green: success / valid
    public static final Color DANGER       = new Color(0xB91C1C);   // crimson: destructive, errors
    public static final Color WARNING      = new Color(0xB45309);   // muted amber: pending, thresholds
    public static final Color INFO         = new Color(0x1D4ED8);
    public static final Color NEUTRAL      = new Color(0x64748B);

    // ---- Surfaces ----
    public static final Color BG           = new Color(0xF8FAFC);       // neutral canvas
    public static final Color CARD         = Color.WHITE;
    public static final Color SIDEBAR      = new Color(0x1E293B);       // neutral dark canvas
    public static final Color SIDEBAR_HOVER= new Color(30, 41, 59);
    public static final Color BORDER       = new Color(226, 232, 240);
    public static final Color TEXT         = new Color(15, 23, 42);
    public static final Color TEXT_MUTED   = new Color(100, 116, 139);
    public static final Color TABLE_ALT    = new Color(248, 250, 252);
    public static final Color TABLE_SELECT = new Color(0xDBEAFE);       // light blue selection

    // ---- Glass dashboard look ----
    public static final Color SKY_TOP     = new Color(0x9DB9C9);
    public static final Color SKY_BOTTOM  = new Color(0xD3E2E8);
    public static final Color HILL_FAR    = new Color(0xB7CBD2);
    public static final Color HILL_NEAR   = new Color(0x7E9F95);
    public static final Color LAKE_TOP    = new Color(0x8FB3BE);
    public static final Color LAKE_BOTTOM = new Color(0x4F7F8E);
    public static final Color LINK        = new Color(0x1D4ED8);         // breadcrumb blue
    public static final Color ICON        = new Color(0x3F4A5A);

    /** Gradient pairs for the four dashboard cards (purple, blue, amber, green). */
    public static final Color[][] CARD_GRADIENTS = {
            {new Color(0xA855F7), new Color(0xEC6FCF)},
            {new Color(0x4F6FE0), new Color(0x7BA3F0)},
            {new Color(0xC98A3E), new Color(0xE8C66A)},
            {new Color(0x3FB950), new Color(0xA3E07A)}
    };

    // ---- Fonts ----
    public static final Font TITLE    = new Font("SansSerif", Font.BOLD, 22);
    public static final Font SUBTITLE = new Font("SansSerif", Font.BOLD, 15);
    public static final Font BODY     = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BODY_BOLD= new Font("SansSerif", Font.BOLD, 13);
    public static final Font SMALL    = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font BIG_NUM  = new Font("SansSerif", Font.BOLD, 26);
    public static final Font MONO     = new Font("Monospaced", Font.PLAIN, 13);

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    /** Spacing scale (4 / 8 / 16 px) so every screen has the same rhythm. */
    public static final int S = 4, M = 8, L = 16;

    public static Border padding(int p) {
        return BorderFactory.createEmptyBorder(p, p, p, p);
    }

    /** Call once at start-up (before any frame is created). */
    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // fall back to default look and feel
        }
        UIManager.put("control", BG);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("Table.scrollPaneBorder", BorderFactory.createEmptyBorder());
        UIManager.put("nimbusBase", new Color(0x8AA0B4));        // soft slate for combos, tabs, scrollbars
        UIManager.put("nimbusBlueGrey", new Color(0xD5DEE6));
        UIManager.put("nimbusFocus", PRIMARY);
        UIManager.put("nimbusSelectionBackground", PRIMARY);
        UIManager.put("defaultFont", BODY);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BODY_BOLD);
    }
}
