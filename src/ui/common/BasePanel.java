package ui.common;

import javax.swing.*;
import java.awt.*;

/**
 * Parent class of every screen shown in the main window.
 * Gives each screen the same header (title + subtitle), a toolbar row for
 * search fields and buttons, and a content area.
 *
 * Sub-classes call {@link #toolbar()} to add controls and {@link #setContent(JComponent)}
 * to place their main table/form. {@link #refresh()} is called every time the
 * screen is opened from the sidebar, so data is reloaded from the service layer.
 * Owner: FE Dev 1 (FE Dev 2 extends it for all inventory / report screens).
 */
public abstract class BasePanel extends JPanel {

    protected final UiSession session;
    private final JPanel toolbar;   // wraps to a second row in small windows
    private final JPanel body;

    protected BasePanel(UiSession session, String title, String subtitle) {
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setOpaque(false);                       // the glass backdrop shows through
        setBorder(BorderFactory.createEmptyBorder(14, 22, 18, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(Theme.TITLE);
        t.setForeground(Theme.TEXT);
        JLabel s = new JLabel(subtitle);
        s.setFont(Theme.BODY);
        s.setForeground(new Color(0x475569));
        JLabel crumb = new JLabel("Dashboard / " + title);
        crumb.setFont(Theme.BODY_BOLD);
        crumb.setForeground(Theme.LINK);
        t.setFont(new Font("SansSerif", Font.BOLD, 20));
        JPanel titles = new JPanel(new GridLayout(3, 1));
        titles.setOpaque(false);
        titles.add(crumb);
        titles.add(t);
        titles.add(s);
        head.add(titles, BorderLayout.NORTH);

        toolbar = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 4));
        toolbar.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) { toolbar.revalidate(); }
        });
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        head.add(toolbar, BorderLayout.SOUTH);
        add(head, BorderLayout.NORTH);

        body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        add(body, BorderLayout.CENTER);
    }

    protected JPanel toolbar() { return toolbar; }

    /** Places the screen's main component inside one frosted glass card. */
    protected void setContent(JComponent c) {
        if (c instanceof JScrollPane) Glass.clear((JScrollPane) c);
        if (c instanceof JTabbedPane) c.setOpaque(false);
        JPanel glass = new Glass.Panel(new BorderLayout());
        glass.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        glass.add(c, BorderLayout.CENTER);
        setContentPlain(glass);
    }

    /** Places a component with no card around it (for screens that build their own cards). */
    protected void setContentPlain(JComponent c) {
        body.removeAll();
        body.add(c, BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }

    /** Reload data. Called when the screen becomes visible. */
    public void refresh() { }

    /** Small helper: a white rounded "card" panel. */
    public static JPanel card(LayoutManager lm) {
        JPanel p = new Glass.Panel(lm);
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        return p;
    }

    /** Wraps any component in a glass card. */
    public static JPanel inCard(JComponent c) {
        JPanel p = card(new BorderLayout());
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    /** Split pane with an invisible divider, so two glass cards just float with a gap. */
    public static JSplitPane split(int orientation, JComponent a, JComponent b, double weight) {
        JSplitPane sp = new JSplitPane(orientation, a, b);
        sp.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                javax.swing.plaf.basic.BasicSplitPaneDivider d = new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override public void paint(Graphics g) { }
                };
                d.setBorder(null);
                return d;
            }
        });
        sp.setResizeWeight(weight);
        sp.setDividerSize(14);
        sp.setBorder(null);
        sp.setOpaque(false);
        return sp;
    }

    /** A text field with grey placeholder text. */
    public static JTextField searchField(String placeholder) {
        JTextField f = new JTextField(18) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(Theme.TEXT_MUTED);
                    g2.setFont(Theme.BODY);
                    Insets in = getInsets();
                    g2.drawString(placeholder, in.left + 2, getHeight() / 2 + 5);
                    g2.dispose();
                }
            }
        };
        f.setPreferredSize(new Dimension(240, 34));
        f.getAccessibleContext().setAccessibleName(placeholder);
        f.setToolTipText(placeholder + "  (results update as you type)");
        return f;
    }

    /**
     * Real-time search (DocumentListener). Waits 250 ms after the last key so the
     * table is not reloaded on every single keystroke.
     */
    public static void liveSearch(JTextField field, Runnable reload) {
        Timer t = new Timer(250, e -> reload.run());
        t.setRepeats(false);
        field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { t.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { t.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { t.restart(); }
        });
    }

    /** Binds a keyboard shortcut (e.g. "F2", "ctrl N") anywhere inside this screen. */
    protected void shortcut(String key, Runnable action) {
        String id = "sc_" + key;
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), id);
        getActionMap().put(id, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { if (isShowing()) action.run(); }
        });
    }

    protected JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY_BOLD);
        return l;
    }
}
