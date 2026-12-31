package ui.common;

import javax.swing.*;
import java.awt.*;

/**
 * "Frosted glass" building blocks: a soft landscape-style backdrop and
 * translucent rounded panels that sit on top of it.
 * Owner: FE Dev 1.
 */
public final class Glass {

    private Glass() { }

    /** Translucent rounded panel. alpha 0-255 controls how "frosted" it is. */
    public static class Panel extends JPanel {
        private final int alpha;
        private final int arc;

        public Panel(LayoutManager lm) { this(lm, 200, 14); }

        public Panel(LayoutManager lm, int alpha, int arc) {
            super(lm);
            this.alpha = alpha;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.setColor(new Color(255, 255, 255, Math.min(255, alpha + 40)));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Full-window background: sky, distant hills and a calm lake, all painted (no image files). */
    public static class Backdrop extends JPanel {
        public Backdrop(LayoutManager lm) {
            super(lm);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            int horizon = (int) (h * 0.58);
            g2.setPaint(new GradientPaint(0, 0, Theme.SKY_TOP, 0, horizon, Theme.SKY_BOTTOM));
            g2.fillRect(0, 0, w, horizon);
            // far hills
            g2.setColor(Theme.HILL_FAR);
            g2.fillPolygon(new int[]{0, 0, w / 6, w / 3, w / 2, w * 2 / 3, w * 5 / 6, w, w},
                    new int[]{horizon, horizon - h / 7, horizon - h / 5, horizon - h / 9, horizon - h / 6,
                            horizon - h / 12, horizon - h / 5, horizon - h / 8, horizon}, 9);
            // near hills
            g2.setColor(Theme.HILL_NEAR);
            g2.fillPolygon(new int[]{0, 0, w / 8, w / 4, w * 3 / 5, w * 4 / 5, w, w},
                    new int[]{horizon, horizon - h / 10, horizon - h / 14, horizon - h / 30,
                            horizon - h / 40, horizon - h / 12, horizon - h / 7, horizon}, 8);
            // lake
            g2.setPaint(new GradientPaint(0, horizon, Theme.LAKE_TOP, 0, h, Theme.LAKE_BOTTOM));
            g2.fillRect(0, horizon, w, h - horizon);
            // soft reflection of the hills on the water
            g2.setColor(new Color(Theme.HILL_NEAR.getRed(), Theme.HILL_NEAR.getGreen(), Theme.HILL_NEAR.getBlue(), 60));
            g2.fillPolygon(new int[]{0, 0, w / 8, w / 4, w * 3 / 5, w * 4 / 5, w, w},
                    new int[]{horizon, horizon + h / 14, horizon + h / 20, horizon + h / 45,
                            horizon + h / 60, horizon + h / 18, horizon + h / 10, horizon}, 8);
            g2.dispose();
        }
    }

    /** Diagonal gradient rounded panel used by the dashboard stat cards. */
    public static class Gradient extends JPanel {
        private final Color from, to;

        public Gradient(LayoutManager lm, Color from, Color to) {
            super(lm);
            this.from = from; this.to = to;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, from, getWidth(), getHeight(), to));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Makes a scroll pane see-through so the glass card behind it shows. */
    public static JScrollPane clear(JScrollPane sp) {
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setViewportBorder(null);
        if (sp.getViewport().getView() instanceof JComponent)
            ((JComponent) sp.getViewport().getView()).setBorder(BorderFactory.createEmptyBorder());
        return sp;
    }
}
