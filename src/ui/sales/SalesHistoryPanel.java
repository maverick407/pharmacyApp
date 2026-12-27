package ui.sales;

import ui.common.*;
import ui.demo.DemoData;
import ui.pos.ReceiptDialog;

import javax.swing.*;
import java.awt.*;

/**
 * Search sales by date, cashier, customer or receipt number (PDF 3.9).
 * All roles can look a sale up, because returns start from the original sale (PDF 5.5).
 * Only the Administrator sees the money total of the list.
 * Owner: FE Dev 1.
 */
public class SalesHistoryPanel extends BasePanel {

    private static final long serialVersionUID = 1L;

    private final StyledTable sales = new StyledTable(new String[]{"Sale #", "Date & time", "Cashier", "Customer",
            "Rx #", "Discount (Rs.)", "Total (Rs.)", "Payment", "Status"});
    private final StyledTable items = new StyledTable(new String[]{"Medicine", "Batch #", "Qty", "Unit (Rs.)", "Line total (Rs.)"});
    private final JTextField search = searchField("Customer, phone or sale #...");
    private final JComboBox<Object> cashier = new JComboBox<>();
    private final DateFilter dates = new DateFilter(this::load);
    private final JLabel summary = new JLabel(" ");
    private boolean filling;

    public SalesHistoryPanel(UiSession s) {
        super(s, "Sales History", "Search sales by date, cashier, customer or receipt number");

        cashier.setPreferredSize(new Dimension(180, 32));
        RoundedButton receipt = RoundedButton.primary("View Receipt");
        toolbar().add(search);
        toolbar().add(cashier);
        toolbar().add(dates);
        toolbar().add(receipt);
        liveSearch(search, this::load);
        search.addActionListener(e -> load());
        cashier.addActionListener(e -> { if (!filling) load(); });
        receipt.addActionListener(e -> showReceipt());
        sales.onDoubleClick(this::showReceipt);
        ScreenProvider dev2 = ScreenProvider.find();      // the return form belongs to FE Dev 2
        if (!s.isAdmin() && dev2 != null) {
            RoundedButton ret = RoundedButton.warning("Request Return");
            toolbar().add(ret);
            ret.addActionListener(e -> {
                DemoData.SaleRow sale = selected(true);
                if (sale != null && dev2.requestReturn(this, session, sale.id)) load();
            });
        }

        sales.getSelectionModel().addListSelectionListener(e -> showItems());
        JPanel bottom = card(new BorderLayout(0, 6));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel t = new JLabel("Sale items");
        t.setFont(Theme.SUBTITLE);
        summary.setForeground(Theme.TEXT_MUTED);
        head.add(t, BorderLayout.WEST);
        head.add(summary, BorderLayout.EAST);
        bottom.add(head, BorderLayout.NORTH);
        bottom.add(items.inScroll(), BorderLayout.CENTER);
        setContentPlain(split(JSplitPane.VERTICAL_SPLIT, inCard(sales.inScroll()), bottom, 0.6));
    }

    @Override
    public void refresh() {
        filling = true;
        Object sel = cashier.getSelectedItem();
        cashier.removeAllItems();
        cashier.addItem("All cashiers");
        // SERVICE: userService.findAll()
        for (DemoData.UserRow u : DemoData.USERS) if (!"ADMIN".equals(u.role)) cashier.addItem(new UserItem(u));
        if (sel != null) cashier.setSelectedItem(sel);
        filling = false;
        load();
    }

    private void load() {
        sales.clear();
        items.clear();
        String q = search.getText().trim().toLowerCase();
        Object who = cashier.getSelectedItem();
        double total = 0;
        // SERVICE: saleService.search(fromDate, toDate, cashierId, customerQuery)
        for (DemoData.SaleRow s : DemoData.SALES) {
            DemoData.CustomerRow c = DemoData.customer(s.customerId);
            String name = c == null ? "Walk-in" : c.name;
            if (!q.isEmpty() && !name.toLowerCase().contains(q) && !String.valueOf(s.id).contains(q)
                    && (c == null || !c.phone.contains(q))) continue;
            if (who instanceof UserItem && ((UserItem) who).row.id != s.cashierId) continue;
            if (!dates.matches(s.time.toLocalDate())) continue;
            sales.addRow(s.id, s.time.withNano(0).toString().replace('T', ' '), DemoData.userName(s.cashierId), name,
                    s.rxId == null ? "-" : s.rxId, String.format("%.2f", s.discount), String.format("%.2f", s.total),
                    s.payment, s.status);
            total += s.total;
        }
        int n = sales.model().getRowCount();
        summary.setText(!dates.isValidRange() ? "Check the From / To dates"
                : n + " sale(s)" + (session.isAdmin() ? String.format("  \u2022  Rs. %.2f", total) : ""));
    }

    private void showItems() {
        items.clear();
        DemoData.SaleRow s = selected(false);
        if (s == null) return;
        for (DemoData.SaleItem i : s.items) {
            DemoData.MedicineRow m = DemoData.medicine(i.medicineId);
            DemoData.BatchRow b = DemoData.batch(i.batchId);
            items.addRow(m.brand + " " + m.strength, b == null ? "-" : b.batchNo, i.qty,
                    String.format("%.2f", i.price), String.format("%.2f", i.lineTotal()));
        }
    }

    private void showReceipt() {
        DemoData.SaleRow s = selected(true);
        if (s != null) ReceiptDialog.show(this, s);
    }

    private DemoData.SaleRow selected(boolean warn) {
        Object id = sales.selectedValue(0);
        if (id == null) { if (warn) Dialogs.warn(this, "Select a sale first."); return null; }
        return DemoData.sale((Integer) id);
    }

    private static class UserItem {
        final DemoData.UserRow row;
        UserItem(DemoData.UserRow r) { row = r; }
        @Override public String toString() { return row.fullName; }
        @Override public boolean equals(Object o) { return o instanceof UserItem && ((UserItem) o).row.id == row.id; }
        @Override public int hashCode() { return row.id; }
    }
}
