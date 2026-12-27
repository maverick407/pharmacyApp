package ui.common;

import javax.swing.*;
import java.awt.*;

/**
 * Gradient dashboard tile: title, big number, a faded icon on the right and a
 * thin progress bar with a percentage underneath.
 * Owner: FE Dev 1.
 */
public class StatCard extends Glass.Gradient {

    private final JLabel value = new JLabel();
    private final JLabel percent = new JLabel();
    private int progress;

    public StatCard(String caption, String initial, String iconName, Color[] gradient) {
        super(new BorderLayout(0, 6), gradient[0], gradient[1]);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 12));
        setPreferredSize(new Dimension(220, 112));

        JLabel title = new JLabel(caption);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(Color.WHITE);
        value.setText(initial);
        value.setFont(new Font("SansSerif", Font.PLAIN, 24));
        value.setForeground(Color.WHITE);

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(title);
        text.add(value);

        JLabel icon = new JLabel(Icons.get(iconName, 46, new Color(255, 255, 255, 120)));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(text, BorderLayout.CENTER);
        top.add(icon, BorderLayout.EAST);
        add(top, BorderLayout.CENTER);

        JPanel bar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                int y = getHeight() / 2 - 2;
                g2.setColor(new Color(255, 255, 255, 90));
                g2.fillRect(0, y, getWidth(), 4);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, y, getWidth() * progress / 100, 4);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        percent.setFont(Theme.SMALL);
        percent.setForeground(Color.WHITE);
        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setOpaque(false);
        bottom.add(bar, BorderLayout.CENTER);
        bottom.add(percent, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        setProgress(0);
    }

    public void setValue(String v) { value.setText(v); }

    /** 0-100, shown as the bar and the % text. */
    public void setProgress(int pct) {
        progress = Math.max(0, Math.min(100, pct));
        percent.setText(progress + "%");
        repaint();
    }
}
