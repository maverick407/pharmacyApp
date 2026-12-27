package ui.common;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Small vector icon set drawn with Java2D, so the project needs no image files
 * or icon libraries. Every icon is drawn in a 24 x 24 box and scaled.
 * <pre>  new JLabel(Icons.get("cart", 18, Theme.TEXT))  </pre>
 * Owner: FE Dev 1.
 */
public final class Icons {

    private Icons() { }

    public static Icon get(String name, int size, Color color) {
        return new VectorIcon(name, size, color);
    }

    private static final class VectorIcon implements Icon {
        private final String name;
        private final int size;
        private final Color color;

        VectorIcon(String name, int size, Color color) {
            this.name = name; this.size = size; this.color = color;
        }

        @Override public int getIconWidth()  { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.scale(size / 24.0, size / 24.0);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g2, name);
            g2.dispose();
        }
    }

    private static void draw(Graphics2D g, String name) {
        switch (name) {
            case "dashboard":
                g.fill(new RoundRectangle2D.Double(3, 3, 8, 10, 2, 2));
                g.fill(new RoundRectangle2D.Double(13, 3, 8, 6, 2, 2));
                g.fill(new RoundRectangle2D.Double(3, 15, 8, 6, 2, 2));
                g.fill(new RoundRectangle2D.Double(13, 11, 8, 10, 2, 2));
                break;
            case "users":
                g.fill(new Ellipse2D.Double(5, 4, 7, 7));
                g.fill(new Arc2D.Double(2, 13, 13, 14, 0, 180, Arc2D.CHORD));
                g.fill(new Ellipse2D.Double(14, 6, 5.5, 5.5));
                g.fill(new Arc2D.Double(13, 14, 10, 11, 0, 180, Arc2D.CHORD));
                break;
            case "customer":
                g.fill(new Ellipse2D.Double(8, 3, 8, 8));
                g.fill(new Arc2D.Double(4, 13, 16, 16, 0, 180, Arc2D.CHORD));
                break;
            case "pill": {
                AffineTransform old = g.getTransform();
                g.rotate(Math.toRadians(-45), 12, 12);
                g.draw(new RoundRectangle2D.Double(3, 8, 18, 8, 8, 8));
                g.fill(new Arc2D.Double(3, 8, 8, 8, 90, 180, Arc2D.CHORD));
                g.fill(new Rectangle2D.Double(7, 8, 5, 8));
                g.setTransform(old);
                break;
            }
            case "truck":
                g.draw(new Rectangle2D.Double(2, 6, 12, 10));
                g.draw(new Path2D.Double() {{ moveTo(14, 9); lineTo(19, 9); lineTo(22, 13); lineTo(22, 16); lineTo(14, 16); }});
                g.fill(new Ellipse2D.Double(4.5, 15.5, 5, 5));
                g.fill(new Ellipse2D.Double(15.5, 15.5, 5, 5));
                break;
            case "cart":
                g.draw(new Path2D.Double() {{ moveTo(2, 3); lineTo(5, 3); lineTo(7.5, 15); lineTo(19, 15); lineTo(21, 7); lineTo(6, 7); }});
                g.fill(new Ellipse2D.Double(7, 17.5, 4, 4));
                g.fill(new Ellipse2D.Double(16, 17.5, 4, 4));
                break;
            case "rx":
                g.draw(new RoundRectangle2D.Double(4, 4, 16, 18, 3, 3));
                g.fill(new RoundRectangle2D.Double(8, 2, 8, 4, 2, 2));
                g.draw(new Line2D.Double(12, 9, 12, 17));
                g.draw(new Line2D.Double(8, 13, 16, 13));
                break;
            case "box":
                g.draw(new Path2D.Double() {{ moveTo(12, 2); lineTo(21, 7); lineTo(21, 17); lineTo(12, 22); lineTo(3, 17); lineTo(3, 7); closePath(); }});
                g.draw(new Path2D.Double() {{ moveTo(3, 7); lineTo(12, 12); lineTo(21, 7); moveTo(12, 12); lineTo(12, 22); }});
                break;
            case "return":
                g.draw(new Path2D.Double() {{ moveTo(9, 4); lineTo(4, 9); lineTo(9, 14); }});
                g.draw(new Path2D.Double() {{ moveTo(4, 9); lineTo(15, 9); curveTo(19, 9, 21, 12, 21, 15); curveTo(21, 18, 19, 21, 15, 21); lineTo(10, 21); }});
                break;
            case "chart":
                g.fill(new RoundRectangle2D.Double(3, 12, 4, 9, 1.5, 1.5));
                g.fill(new RoundRectangle2D.Double(10, 6, 4, 15, 1.5, 1.5));
                g.fill(new RoundRectangle2D.Double(17, 9, 4, 12, 1.5, 1.5));
                break;
            case "audit":
                g.draw(new RoundRectangle2D.Double(4, 3, 16, 18, 3, 3));
                g.draw(new Line2D.Double(8, 8, 16, 8));
                g.draw(new Line2D.Double(8, 12, 16, 12));
                g.draw(new Line2D.Double(8, 16, 13, 16));
                break;
            case "bell":
                g.fill(new Path2D.Double() {{ moveTo(12, 3); curveTo(7.5, 3, 6, 6.5, 6, 10); lineTo(6, 15); lineTo(4, 18); lineTo(20, 18); lineTo(18, 15); lineTo(18, 10); curveTo(18, 6.5, 16.5, 3, 12, 3); closePath(); }});
                g.fill(new Ellipse2D.Double(9.5, 18.5, 5, 4));
                break;
            case "menu":
                g.draw(new Line2D.Double(3, 6, 21, 6));
                g.draw(new Line2D.Double(3, 12, 21, 12));
                g.draw(new Line2D.Double(3, 18, 21, 18));
                break;
            case "logout":
                g.draw(new Path2D.Double() {{ moveTo(10, 4); lineTo(5, 4); lineTo(5, 20); lineTo(10, 20); }});
                g.draw(new Line2D.Double(10, 12, 21, 12));
                g.draw(new Path2D.Double() {{ moveTo(17, 8); lineTo(21, 12); lineTo(17, 16); }});
                break;
            case "key":
                g.draw(new Ellipse2D.Double(3, 9, 8, 8));
                g.draw(new Path2D.Double() {{ moveTo(11, 13); lineTo(21, 13); moveTo(18, 13); lineTo(18, 17); moveTo(21, 13); lineTo(21, 16); }});
                break;
            case "money":
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g.draw(new Path2D.Double() {{ moveTo(15.5, 8.5); curveTo(14, 6.5, 8.5, 6.5, 8.5, 9.5); curveTo(8.5, 12.5, 15.5, 11.5, 15.5, 14.5); curveTo(15.5, 17.5, 9.5, 17.5, 8, 15.5); }});
                g.draw(new Line2D.Double(12, 5, 12, 19));
                break;
            case "alert":
                g.draw(new Path2D.Double() {{ moveTo(12, 3); lineTo(22, 20); lineTo(2, 20); closePath(); }});
                g.draw(new Line2D.Double(12, 9, 12, 14));
                g.fill(new Ellipse2D.Double(11, 16, 2, 2));
                break;
            case "clock":
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g.draw(new Path2D.Double() {{ moveTo(12, 6); lineTo(12, 12); lineTo(16, 14); }});
                break;
            case "plus":
                g.draw(new Line2D.Double(12, 5, 12, 19));
                g.draw(new Line2D.Double(5, 12, 19, 12));
                break;
            case "edit":
                g.draw(new Path2D.Double() {{ moveTo(4, 20); lineTo(4, 16); lineTo(16, 4); lineTo(20, 8); lineTo(8, 20); closePath(); }});
                break;
            case "trash":
                g.draw(new Line2D.Double(3, 6, 21, 6));
                g.draw(new Path2D.Double() {{ moveTo(9, 6); lineTo(9, 3); lineTo(15, 3); lineTo(15, 6); }});
                g.draw(new Path2D.Double() {{ moveTo(5, 6); lineTo(6.5, 21); lineTo(17.5, 21); lineTo(19, 6); }});
                break;
            case "search":
                g.draw(new Ellipse2D.Double(3, 3, 13, 13));
                g.draw(new Line2D.Double(14.5, 14.5, 21, 21));
                break;
            case "chevron":
                g.draw(new Path2D.Double() {{ moveTo(9, 6); lineTo(15, 12); lineTo(9, 18); }});
                break;
            case "cross":
                g.fill(new RoundRectangle2D.Double(9, 3, 6, 18, 2, 2));
                g.fill(new RoundRectangle2D.Double(3, 9, 18, 6, 2, 2));
                break;
            default:
                g.draw(new Ellipse2D.Double(4, 4, 16, 16));
        }
    }

    /** Circle with a person's initials, used as an avatar in the top bar and tables. */
    public static Icon avatar(String name, int size, Color bg) {
        String[] parts = name.replace("Dr.", "").trim().split("\\s+");
        String ini = (parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "")).toUpperCase();
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillOval(x, y, size, size);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, size * 2 / 5)));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(ini, x + (size - fm.stringWidth(ini)) / 2, y + (size + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
    }
}
