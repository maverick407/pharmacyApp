package ui;

import ui.auth.ChangePasswordDialog;
import ui.auth.LoginFrame;
import ui.common.*;
import ui.customers.CustomerPanel;
import ui.dashboard.DashboardPanel;
import ui.pos.PosPanel;
import ui.sales.SalesHistoryPanel;
import ui.users.UserManagementPanel;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main window shell: dark sidebar on the left (menu depends on role),
 * top bar with user info, and a CardLayout that swaps the screens.
 *
 * The menu follows the "Who can access what" table in the PDF (section 2).
 * Owner: FE Dev 1. FE Dev 2's screens come in through {@link ScreenProvider}.
 */
public class MainFrame extends JFrame {

    private final UiSession session;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, BasePanel> screens = new LinkedHashMap<>();
    private final List<JButton> navButtons = new ArrayList<>();

    private final ScreenProvider dev2 = ScreenProvider.find();
    private JPanel sidebar;
    private boolean collapsed;
    private JLabel bellBadge;

    public MainFrame(UiSession session) {
        super("Pharmacy Management System - " + session.roleLabel());
        this.session = session;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1320, 800);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        buildMenu();

        // painted landscape backdrop, with glass panels floating on top of it
        JPanel root = new Glass.Backdrop(new BorderLayout(12, 0));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        sidebar = sidebar();
        root.add(sidebar, BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setOpaque(false);
        right.add(topBar(), BorderLayout.NORTH);
        content.setOpaque(false);
        right.add(content, BorderLayout.CENTER);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);

        show(screens.keySet().iterator().next());
    }

    /** Sidebar icon for each screen. */
    private static String iconFor(String screen) {
        switch (screen) {
            case "Dashboard": return "dashboard";
            case "Users": return "users";
            case "Medicines": return "pill";
            case "Suppliers": return "truck";
            case "Purchase Orders": return "box";
            case "Stock & Alerts": return "alert";
            case "Customers": return "customer";
            case "Point of Sale": return "cart";
            case "Prescriptions": return "rx";
            case "Sales History": return "money";
            case "Returns": return "return";
            case "Reports": return "chart";
            case "Audit Log": return "audit";
            default: return "dot";
        }
    }

    /** Adds a screen owned by FE Dev 2, or a placeholder while that branch is not merged. */
    private void addDev2Screen(String name) {
        BasePanel p = dev2 == null ? null : dev2.create(name, session);
        screens.put(name, p == null ? new PlaceholderPanel(session, name) : p);
    }

    /** Which screens each role sees, in sidebar order. */
    private void buildMenu() {
        screens.put("Dashboard", new DashboardPanel(session));
        switch (session.getRole()) {
            case ADMIN:
                screens.put("Users", new UserManagementPanel(session));
                addDev2Screen("Medicines");
                addDev2Screen("Suppliers");
                addDev2Screen("Purchase Orders");
                addDev2Screen("Stock & Alerts");
                screens.put("Customers", new CustomerPanel(session));
                screens.put("Sales History", new SalesHistoryPanel(session));
                addDev2Screen("Reports");
                addDev2Screen("Audit Log");
                break;
            case PHARMACIST:
                screens.put("Point of Sale", new PosPanel(session));
                screens.put("Sales History", new SalesHistoryPanel(session));
                addDev2Screen("Prescriptions");
                addDev2Screen("Returns");
                addDev2Screen("Stock & Alerts");
                addDev2Screen("Purchase Orders");
                addDev2Screen("Medicines");
                addDev2Screen("Suppliers");
                screens.put("Customers", new CustomerPanel(session));
                addDev2Screen("Reports");
                break;
            default: // CASHIER
                screens.put("Point of Sale", new PosPanel(session));
                screens.put("Sales History", new SalesHistoryPanel(session));
                screens.put("Customers", new CustomerPanel(session));
                addDev2Screen("Prescriptions");
                addDev2Screen("Returns");
                addDev2Screen("Medicines");
                addDev2Screen("Stock & Alerts");
                addDev2Screen("Reports");
        }
        for (Map.Entry<String, BasePanel> e : screens.entrySet()) content.add(e.getValue(), e.getKey());
    }

    private JPanel sidebar() {
        JPanel side = new Glass.Panel(null, 150, 14);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(236, 0));
        side.setBorder(BorderFactory.createEmptyBorder(18, 10, 14, 10));

        JLabel logo = new JLabel("City Pharmacy", logoIcon(), SwingConstants.LEFT);
        logo.setIconTextGap(12);
        logo.setFont(new Font("SansSerif", Font.BOLD, 20));
        logo.setForeground(Theme.TEXT);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 6, 24, 0));
        side.add(logo);

        for (String name : screens.keySet()) {
            JButton b = new JButton(name, Icons.get(iconFor(name), 18, Theme.ICON)) {
                @Override protected void paintComponent(Graphics g) {
                    if (Boolean.TRUE.equals(getClientProperty("active")) || getModel().isRollover()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Boolean.TRUE.equals(getClientProperty("active"))
                                ? new Color(255, 255, 255, 230) : new Color(255, 255, 255, 120));
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        if (Boolean.TRUE.equals(getClientProperty("active"))) {
                            g2.setColor(Theme.LINK);
                            g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4);
                        }
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            b.putClientProperty("screen", name);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setIconTextGap(16);
            b.setFont(Theme.BODY);
            b.setForeground(Theme.TEXT);
            b.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 10));
            b.setFocusPainted(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setOpaque(false);
            b.setRolloverEnabled(true);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> show(name));
            int n = navButtons.size() + 1;
            if (n <= 9) {
                b.setToolTipText(name + "  (Ctrl+" + n + ")");
                getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                        .put(KeyStroke.getKeyStroke("ctrl " + n), "nav" + n);
                getRootPane().getActionMap().put("nav" + n, new AbstractAction() {
                    @Override public void actionPerformed(java.awt.event.ActionEvent e) { show(name); }
                });
            }
            navButtons.add(b);
            side.add(b);
            side.add(Box.createVerticalStrut(2));
        }
        side.add(Box.createVerticalGlue());
        JLabel ver = new JLabel("v1.0  \u2022  OOP Group Project");
        ver.setFont(Theme.SMALL);
        ver.setForeground(new Color(0x475569));
        ver.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        side.add(ver);
        return side;
    }

    /** Rounded green square with a white cross, used as the app logo. */
    private static Icon logoIcon() {
        return new Icon() {
            @Override public int getIconWidth() { return 34; }
            @Override public int getIconHeight() { return 34; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(x, y, new Color(0x22C55E), x + 34, y + 34, new Color(0x0EA5E9)));
                g2.fillRoundRect(x, y, 34, 34, 10, 10);
                Icons.get("cross", 22, Color.WHITE).paintIcon(c, g2, x + 6, y + 6);
                g2.dispose();
            }
        };
    }

    /** Hamburger button: collapses the sidebar to icons only (more room for tables). */
    private void toggleSidebar() {
        collapsed = !collapsed;
        sidebar.setPreferredSize(new Dimension(collapsed ? 64 : 236, 0));
        for (JButton b : navButtons) b.setText(collapsed ? "" : (String) b.getClientProperty("screen"));
        sidebar.getComponent(0).setVisible(!collapsed);
        sidebar.revalidate();
        sidebar.repaint();
    }

    private JComponent iconButton(String icon, String tip, Runnable action) {
        JButton b = new JButton(Icons.get(icon, 20, Theme.ICON));
        b.setToolTipText(tip);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.getAccessibleContext().setAccessibleName(tip);
        b.addActionListener(e -> action.run());
        return b;
    }

    private JPanel topBar() {
        JPanel bar = new Glass.Panel(new BorderLayout(), 170, 14);
        bar.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 14));
        bar.add(iconButton("menu", "Show / hide menu", this::toggleSidebar), BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        // bell with a red badge = number of stock alerts (low stock + expiring)
        JPanel bell = new JPanel(null);
        bell.setOpaque(false);
        bell.setPreferredSize(new Dimension(40, 40));
        JComponent bellBtn = iconButton("bell", "Stock alerts", () -> {
            if (screens.containsKey("Stock & Alerts")) show("Stock & Alerts");
            else Dialogs.info(this, alertCount() + " stock alert(s). Ask a pharmacist to check them.");
        });
        bellBtn.setBounds(0, 4, 36, 34);
        bellBadge = new JLabel("", SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xEF4444));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        bellBadge.setFont(new Font("SansSerif", Font.BOLD, 10));
        bellBadge.setForeground(Color.WHITE);
        bellBadge.setBounds(20, 0, 20, 20);
        bell.add(bellBadge);
        bell.add(bellBtn);
        right.add(bell);

        right.add(iconButton("key", "Change password", () -> ChangePasswordDialog.show(this, session)));
        JButton logout = (JButton) iconButton("logout", "Logout (Ctrl+Q)", this::logout);
        logout.setText("Logout");
        logout.setFont(Theme.BODY);
        logout.setForeground(Theme.TEXT);
        getRootPane().registerKeyboardAction(e -> logout(), KeyStroke.getKeyStroke("ctrl Q"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        right.add(logout);

        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 32));
        right.add(sep);

        JLabel name = new JLabel("<html><div style='text-align:right'><b>" + session.getFullName()
                + "</b><br><span style='color:#64748b'>" + session.roleLabel() + "</span></div></html>");
        name.setFont(Theme.BODY);
        right.add(name);
        right.add(new JLabel(Icons.avatar(session.getFullName(), 38, Theme.LINK)));
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private int alertCount() {
        // SERVICE: medicineService.getLowStockMedicines().size() + inventoryService.getExpiringSoon(60).size()
        int n = 0;
        for (ui.demo.DemoData.MedicineRow m : ui.demo.DemoData.MEDICINES)
            if (m.active && ui.demo.DemoData.availableStock(m.id) <= m.reorderLevel) n++;
        for (ui.demo.DemoData.BatchRow b : ui.demo.DemoData.BATCHES)
            if (b.qtyRemaining > 0 && !"WRITTEN_OFF".equals(b.status)
                    && !b.expiry.isAfter(java.time.LocalDate.now().plusDays(60))) n++;
        return n;
    }

    private void show(String name) {
        screens.get(name).refresh();
        cards.show(content, name);
        for (JButton b : navButtons) {
            b.putClientProperty("active", name.equals(b.getClientProperty("screen")));
            b.setFont(name.equals(b.getClientProperty("screen")) ? Theme.BODY_BOLD : Theme.BODY);
            b.repaint();
        }
        int n = alertCount();
        bellBadge.setText(n > 9 ? "9+" : String.valueOf(n));
        bellBadge.setVisible(n > 0);
    }

    private void logout() {
        if (!Dialogs.confirm(this, "Log out of the system?")) return;
        // SERVICE: authService.logout(session.getUserId());  (writes LOGOUT to audit log)
        ui.demo.DemoData.log(session.getUserId(), "LOGOUT", session.getUsername() + " logged out");
        dispose();
        new LoginFrame().setVisible(true);
    }
}
