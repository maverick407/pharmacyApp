package ui.common;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Flat rounded button used on every screen.
 * Owner: FE Dev 1.
 */
public class RoundedButton extends JButton {

    private Color base;
    private Color hover;
    private boolean over;

    public RoundedButton(String text) {
        this(text, Theme.PRIMARY);
    }

    public RoundedButton(String text, Color base) {
        super(text);
        setColors(base);
        setForeground(Color.WHITE);
        setFont(Theme.BODY_BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { over = true;  repaint(); }
            @Override public void mouseExited(MouseEvent e)  { over = false; repaint(); }
        });
    }

    public final void setColors(Color base) {
        this.base = base;
        this.hover = base.darker();
        repaint();
    }

    /** Convenience factories for the common button styles. */
    public static RoundedButton primary(String t) { return new RoundedButton(t, Theme.PRIMARY); }
    public static RoundedButton success(String t) { return new RoundedButton(t, Theme.ACCENT); }
    public static RoundedButton danger(String t)  { return new RoundedButton(t, Theme.DANGER); }
    public static RoundedButton warning(String t) { return new RoundedButton(t, Theme.WARNING); }
    public static RoundedButton neutral(String t) { return new RoundedButton(t, Theme.NEUTRAL); }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fill = !isEnabled() ? new Color(203, 213, 225) : (over ? hover : base);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
        g2.dispose();
        super.paintComponent(g);
    }
}
