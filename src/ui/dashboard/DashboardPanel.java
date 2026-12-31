package ui.dashboard;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Role-based dashboard home.
 *  - Four gradient stat cards (with progress bars)
 *  - Left: main list (LOW STOCK for admin/pharmacist, my sales for cashier)
 *  - Right: Notice Board (expiry warnings + latest activity), newest first
 * Owner: FE Dev 1.
 */
public class DashboardPanel extends BasePanel {

    private static final double DAILY_TARGET = 5000.0;   // sales target used for the % bar

    private final StatCard c1, c2, c3, c4;
    private final StyledTable table;
    private final JLabel tableTitle = new JLabel();
    private final JPanel notices = new JPanel();

    public DashboardPanel(UiSession s) {
        super(s, "Home", s.roleLabel() + " dashboard  \u2022  "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")));

        Color[][] g = Theme.CARD_GRADIENTS;
        if (s.isCashier()) {
            c1 = new StatCard("My Sales Today", "Rs. 0", "money", g[0]);
            c2 = new StatCard("My Bills", "0", "cart", g[1]);
            c3 = new StatCard("Rx Ready to Sell", "0", "rx", g[2]);
            c4 = new StatCard("Pending Returns", "0", "return", g[3]);
            table = new StyledTable(new String[]{"Sale #", "Time", "Customer", "Total (Rs.)", "Status"});
            tableTitle.setText("My Sales Today");
        } else {
            c1 = new StatCard("Sales Today", "Rs. 0", "money", g[0]);
            c2 = new StatCard("Low Stock", "0", "box", g[1]);
            c3 = new StatCard("Expiring \u2264 60 Days", "0", "clock", g[2]);
            c4 = new StatCard(s.isAdmin() ? "Active Staff" : "Rx to Verify", "0", s.isAdmin() ? "users" : "rx", g[3]);
            table = new StyledTable(new String[]{"Code", "Medicine", "In stock", "Reorder level", "Status"});
            tableTitle.setText("Low Stock Medicines");
        }

        JPanel tiles = new JPanel(new GridLayout(1, 4, 16, 0));
        tiles.setOpaque(false);
        tiles.add(c1); tiles.add(c2); tiles.add(c3); tiles.add(c4);

        JPanel left = card(new BorderLayout(0, 8));
        tableTitle.setFont(Theme.SUBTITLE);
        left.add(tableTitle, BorderLayout.NORTH);
        left.add(table.inScroll(), BorderLayout.CENTER);

        JPanel right = card(new BorderLayout(0, 8));
        JLabel nb = new JLabel("Notice Board");
        nb.setFont(Theme.SUBTITLE);
        right.add(nb, BorderLayout.NORTH);
        notices.setOpaque(false);
        notices.setLayout(new BoxLayout(notices, BoxLayout.Y_AXIS));
        JScrollPane ns = Glass.clear(new JScrollPane(notices));
        ns.getVerticalScrollBar().setUnitIncrement(14);
        ns.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        right.add(ns, BorderLayout.CENTER);

        JPanel lists = new JPanel(new GridBagLayout());
        lists.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH; gc.weighty = 1;
        gc.gridx = 0; gc.weightx = 0.62; gc.insets = new Insets(0, 0, 0, 16);
        lists.add(left, gc);
        gc.gridx = 1; gc.weightx = 0.38; gc.insets = new Insets(0, 0, 0, 0);
        lists.add(right, gc);

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(tiles, BorderLayout.NORTH);
        body.add(lists, BorderLayout.CENTER);
        setContentPlain(body);
    }

    @Override
    public void refresh() {
        table.clear();
        notices.removeAll();
        LocalDate today = LocalDate.now();

        if (session.isCashier()) {
            // SERVICE: saleService.findByCashierAndDate(session.getUserId(), today)
            double total = 0; int bills = 0;
            for (DemoData.SaleRow s : DemoData.SALES) {
                if (s.cashierId != session.getUserId() || !s.time.toLocalDate().equals(today)) continue;
                total += s.total; bills++;
                DemoData.CustomerRow c = DemoData.customer(s.customerId);
                table.addRow(s.id, s.time.toLocalTime().withNano(0), c == null ? "Walk-in" : c.name,
                        String.format("%.2f", s.total), s.status);
            }
            int verified = 0, rxAll = DemoData.PRESCRIPTIONS.size();
            for (DemoData.RxRow r : DemoData.PRESCRIPTIONS) if ("VERIFIED".equals(r.status)) verified++;
            int pendingRet = 0;
            for (DemoData.ReturnRow r : DemoData.RETURNS) if ("PENDING".equals(r.status)) pendingRet++;
            c1.setValue(String.format("Rs. %,.2f", total));
            c1.setProgress((int) (total * 100 / DAILY_TARGET));
            c2.setValue(String.valueOf(bills));
            c2.setProgress(bills * 10);
            c3.setValue(String.valueOf(verified));
            c3.setProgress(rxAll == 0 ? 0 : verified * 100 / rxAll);
            c4.setValue(String.valueOf(pendingRet));
            c4.setProgress(DemoData.RETURNS.isEmpty() ? 0 : pendingRet * 100 / DemoData.RETURNS.size());
        } else {
            // SERVICE: medicineService.getLowStockMedicines()
            int low = 0, meds = 0;
            for (DemoData.MedicineRow m : DemoData.MEDICINES) {
                if (!m.active) continue;
                meds++;
                int qty = DemoData.availableStock(m.id);
                if (qty <= m.reorderLevel) {
                    low++;
                    table.addRow(m.code, m.brand + " " + m.strength, qty, m.reorderLevel, "LOW STOCK");
                }
            }
            // SERVICE: inventoryService.refreshExpiryStatus(); inventoryService.getExpiringSoon(60)
            int exp = 0, batches = 0;
            for (DemoData.BatchRow b : DemoData.BATCHES) {
                if (b.qtyRemaining == 0 || "WRITTEN_OFF".equals(b.status)) continue;
                batches++;
                long days = ChronoUnit.DAYS.between(today, b.expiry);
                if (days < 0) b.status = "EXPIRED";
                if (days <= 60) exp++;
            }
            double sales = 0;
            for (DemoData.SaleRow s : DemoData.SALES) if (s.time.toLocalDate().equals(today)) sales += s.total;

            c1.setValue(String.format("Rs. %,.2f", sales));
            c1.setProgress((int) (sales * 100 / DAILY_TARGET));
            c2.setValue(String.valueOf(low));
            c2.setProgress(meds == 0 ? 0 : low * 100 / meds);
            c3.setValue(String.valueOf(exp));
            c3.setProgress(batches == 0 ? 0 : exp * 100 / batches);
            if (session.isAdmin()) {
                int active = 0;
                for (DemoData.UserRow u : DemoData.USERS) if (u.active) active++;
                c4.setValue(String.valueOf(active));
                c4.setProgress(active * 100 / Math.max(1, DemoData.USERS.size()));
            } else {
                int pending = 0;
                for (DemoData.RxRow r : DemoData.PRESCRIPTIONS) if ("PENDING".equals(r.status)) pending++;
                c4.setValue(String.valueOf(pending));
                c4.setProgress(pending * 100 / Math.max(1, DemoData.PRESCRIPTIONS.size()));
            }
        }
        buildNotices(today);
        notices.revalidate();
        notices.repaint();
    }

    /** Notice Board: today's stock warnings, then the latest activity from the audit log. */
    private void buildNotices(LocalDate today) {
        notices.add(dateHeader(today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "  \u2022  Today"));
        boolean any = false;
        if (!session.isCashier()) {
            for (DemoData.BatchRow b : DemoData.BATCHES) {
                if (b.qtyRemaining == 0 || "WRITTEN_OFF".equals(b.status)) continue;
                long days = ChronoUnit.DAYS.between(today, b.expiry);
                if (days > 60) continue;
                DemoData.MedicineRow m = DemoData.medicine(b.medicineId);
                notices.add(notice(days < 0 ? "Expired" : "Expiring soon", days < 0 ? Theme.DANGER : Theme.WARNING,
                        days < 0 ? Math.abs(days) + " days ago" : "in " + days + " days",
                        m.brand + " batch " + b.batchNo + " (" + b.qtyRemaining + " units). "
                                + (days < 0 ? "Cannot be sold - write it off." : "Sell these first or return to supplier.")));
                any = true;
            }
        } else {
            for (DemoData.RxRow r : DemoData.PRESCRIPTIONS) {
                if (!"VERIFIED".equals(r.status)) continue;
                notices.add(notice("Prescription ready", Theme.ACCENT, "#" + r.id,
                        DemoData.customer(r.customerId).name + " - verified, load it from Point of Sale (F4)."));
                any = true;
            }
        }
        if (!any) notices.add(notice("All clear", Theme.ACCENT, "", "No urgent notices right now."));

        // SERVICE: auditLogService.latest(6)  (admin sees everyone, others only their own actions)
        notices.add(dateHeader("Recent activity"));
        int shown = 0;
        Color[] tagColors = {new Color(0x7C3AED), new Color(0xDB2777), new Color(0x16A34A), new Color(0x2563EB), new Color(0x0891B2)};
        for (DemoData.AuditRow a : DemoData.AUDIT) {
            if (!session.isAdmin() && a.userId != session.getUserId()) continue;
            notices.add(notice(pretty(a.action), tagColors[shown % tagColors.length], ago(a.time), a.details));
            if (++shown == 6) break;
        }
    }

    private static String pretty(String action) {
        String s = action.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String ago(LocalDateTime t) {
        long m = ChronoUnit.MINUTES.between(t, LocalDateTime.now());
        if (m < 1) return "Now";
        if (m < 60) return m + " min ago";
        if (m < 24 * 60) return (m / 60) + "h ago";
        return t.toLocalDate().toString();
    }

    private JComponent dateHeader(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.BODY_BOLD);
        l.setForeground(Theme.TEXT);
        l.setBorder(BorderFactory.createEmptyBorder(10, 4, 4, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JComponent notice(String title, Color color, String when, String body) {
        String hex = String.format("#%06x", color.getRGB() & 0xFFFFFF);
        JLabel l = new JLabel("<html><div style='width:230px'><b style='color:" + hex + "'>" + title
                + "</b>&nbsp;&nbsp;<span style='color:#94a3b8'>" + when + "</span><br>"
                + "<span style='color:#475569'>" + body + "</span></div></html>");
        l.setFont(Theme.BODY);
        l.setBorder(BorderFactory.createEmptyBorder(4, 4, 6, 4));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }
}
