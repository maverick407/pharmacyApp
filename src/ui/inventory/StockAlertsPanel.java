package ui.inventory;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Stock Batches & Expiry / Low-Stock Alerts panel (PDF 3.6, 5.6).
 * Pharmacist can write off expired / damaged batches. Cashier: view only.
 * Owner: FE Dev 2.
 */
public class StockAlertsPanel extends BasePanel {

    private final StyledTable batches = new StyledTable(new String[]{"ID", "Batch #", "Medicine", "Supplier",
            "Expiry", "Days left", "Received", "Qty received", "Qty left", "Cost (Rs.)", "Status"});
    private final StyledTable lowStock = new StyledTable(new String[]{"Code", "Medicine", "Available", "Reorder level", "Status"});
    private final StyledTable expiring = new StyledTable(new String[]{"ID", "Batch #", "Medicine", "Expiry", "Days left", "Qty left", "Status"});
    private final JTextField search = searchField("Medicine name or batch #...");
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "ACTIVE", "EXPIRED", "DEPLETED", "WRITTEN_OFF"});
    private final JTabbedPane tabs = new JTabbedPane();

    public StockAlertsPanel(UiSession s) {
        super(s, "Stock & Alerts", s.isCashier() ? "View only - stock batches and alerts"
                : "Stock batches, LOW STOCK and EXPIRING SOON lists (60 days)");

        RoundedButton find = RoundedButton.neutral("Search");
        toolbar().add(search);
        toolbar().add(statusFilter);
        toolbar().add(find);
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        liveSearch(search, this::refresh);
        statusFilter.addActionListener(e -> refresh());
        if (s.isPharmacist()) {
            toolbar().add(Box.createHorizontalStrut(20));
            RoundedButton writeOff = RoundedButton.danger("Write Off Batch");
            toolbar().add(writeOff);
            writeOff.addActionListener(e -> writeOff());
        }

        tabs.setFont(Theme.BODY_BOLD);
        tabs.addTab("All batches", wrap(batches));
        tabs.addTab("Low stock", wrap(lowStock));
        tabs.addTab("Expiring soon / Expired", wrap(expiring));
        setContent(tabs);
    }

    private JComponent wrap(StyledTable t) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(Theme.padding(8));
        p.setOpaque(false);
        p.add(t.inScroll());
        return p;
    }

    @Override
    public void refresh() {
        batches.clear(); lowStock.clear(); expiring.clear();
        LocalDate today = LocalDate.now();
        String q = search.getText().trim().toLowerCase();
        String st = (String) statusFilter.getSelectedItem();

        // SERVICE: inventoryService.refreshExpiryStatus();  (ACTIVE batches past expiry -> EXPIRED)
        //          stockBatchService.findAll() / search(q, status)
        int expCount = 0;
        for (DemoData.BatchRow b : DemoData.BATCHES) {
            if ("ACTIVE".equals(b.status) && b.expiry.isBefore(today)) b.status = "EXPIRED";
            DemoData.MedicineRow m = DemoData.medicine(b.medicineId);
            long days = ChronoUnit.DAYS.between(today, b.expiry);
            boolean match = (q.isEmpty() || m.brand.toLowerCase().contains(q) || b.batchNo.toLowerCase().contains(q))
                    && (st == null || st.startsWith("All") || st.equals(b.status));
            if (match)
                batches.addRow(b.id, b.batchNo, m.brand + " " + m.strength, DemoData.supplier(b.supplierId).name,
                        b.expiry, days, b.received, b.qtyReceived, b.qtyRemaining, String.format("%.2f", b.cost), b.status);
            if (days <= 60 && b.qtyRemaining > 0 && !"WRITTEN_OFF".equals(b.status)) {
                expCount++;
                expiring.addRow(b.id, b.batchNo, m.brand, b.expiry, days, b.qtyRemaining, days < 0 ? "EXPIRED" : "EXPIRING SOON");
            }
        }
        // SERVICE: medicineService.getLowStockMedicines()
        int lowCount = 0;
        for (DemoData.MedicineRow m : DemoData.MEDICINES) {
            int qty = DemoData.availableStock(m.id);
            if (m.active && qty <= m.reorderLevel) {
                lowCount++;
                lowStock.addRow(m.code, m.brand + " " + m.strength, qty, m.reorderLevel, "LOW STOCK");
            }
        }
        tabs.setTitleAt(1, "Low stock (" + lowCount + ")");
        tabs.setTitleAt(2, "Expiring soon / Expired (" + expCount + ")");
    }

    private void writeOff() {
        Object id = tabs.getSelectedIndex() == 2 ? expiring.selectedValue(0) : batches.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a batch in 'All batches' or 'Expiring soon' first."); return; }
        DemoData.BatchRow b = DemoData.batch((Integer) id);
        if (WriteOffDialog.show(this, session, b)) refresh();
    }
}
