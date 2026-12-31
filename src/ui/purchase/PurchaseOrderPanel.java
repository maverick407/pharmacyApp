package ui.purchase;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/**
 * Purchase Orders list + details (PDF 3.5, 5.4).
 * Pharmacist: create, receive, cancel.   Administrator: view only.
 * Owner: FE Dev 2.
 */
public class PurchaseOrderPanel extends BasePanel {

    private final StyledTable orders = new StyledTable(
            new String[]{"PO #", "Supplier", "Created by", "Order date", "Expected", "Total (Rs.)", "Status"});
    private final StyledTable lines = new StyledTable(
            new String[]{"Medicine", "Qty ordered", "Unit cost (Rs.)", "Line total (Rs.)"});
    private final JComboBox<Object> supplierFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All statuses", "PENDING", "RECEIVED", "CANCELLED"});
    private final DateFilter dates = new DateFilter(this::loadOrders);

    public PurchaseOrderPanel(UiSession s) {
        super(s, "Purchase Orders", s.isPharmacist()
                ? "Create orders, receive deliveries into stock batches, cancel pending orders"
                : "View only");

        supplierFilter.setPreferredSize(new Dimension(220, 32));
        toolbar().add(supplierFilter);
        toolbar().add(statusFilter);
        toolbar().add(dates);
        supplierFilter.addActionListener(e -> loadOrders());
        statusFilter.addActionListener(e -> loadOrders());
        if (s.isPharmacist()) {
            toolbar().add(Box.createHorizontalStrut(20));
            RoundedButton create = RoundedButton.success("+ New Order");
            RoundedButton receive = RoundedButton.primary("Mark as Received");
            RoundedButton cancel = RoundedButton.danger("Cancel Order");
            toolbar().add(create); toolbar().add(receive); toolbar().add(cancel);
            create.addActionListener(e -> { if (CreatePurchaseOrderDialog.show(this, session)) refresh(); });
            receive.addActionListener(e -> receive());
            cancel.addActionListener(e -> cancel());
        }

        orders.getSelectionModel().addListSelectionListener(e -> loadLines());
        setContentPlain(split(JSplitPane.VERTICAL_SPLIT, inCard(orders.inScroll()), titled("Order lines", lines), 0.6));
    }

    private JPanel titled(String title, StyledTable t) {
        JPanel p = card(new BorderLayout(0, 6));
        JLabel l = new JLabel(title);
        l.setFont(Theme.SUBTITLE);
        p.add(l, BorderLayout.NORTH);
        p.add(t.inScroll(), BorderLayout.CENTER);
        return p;
    }

    @Override
    public void refresh() {
        Object sel = supplierFilter.getSelectedItem();
        supplierFilter.removeAllItems();
        supplierFilter.addItem("All suppliers");
        for (DemoData.SupplierRow r : DemoData.SUPPLIERS) supplierFilter.addItem(new SupplierItem(r));
        if (sel != null) supplierFilter.setSelectedItem(sel);
        loadOrders();
    }

    private void loadOrders() {
        orders.clear();
        lines.clear();
        Object sup = supplierFilter.getSelectedItem();
        String st = (String) statusFilter.getSelectedItem();
        // SERVICE: purchaseOrderService.filter(supplierId, status, fromDate, toDate)
        for (DemoData.PoRow po : DemoData.POS) {
            if (sup instanceof SupplierItem && ((SupplierItem) sup).row.id != po.supplierId) continue;
            if (st != null && !st.startsWith("All") && !st.equals(po.status)) continue;
            if (!dates.matches(po.orderDate)) continue;
            orders.addRow(po.id, DemoData.supplier(po.supplierId).name, DemoData.userName(po.createdBy),
                    po.orderDate, po.expectedDate, String.format("%.2f", po.total()), po.status);
        }
    }

    private void loadLines() {
        lines.clear();
        DemoData.PoRow po = selectedPo(false);
        if (po == null) return;
        for (DemoData.PoItem i : po.items) {
            DemoData.MedicineRow m = DemoData.medicine(i.medicineId);
            lines.addRow(m.brand + " " + m.strength, i.qty, String.format("%.2f", i.unitCost),
                    String.format("%.2f", i.qty * i.unitCost));
        }
    }

    private DemoData.PoRow selectedPo(boolean warn) {
        Object id = orders.selectedValue(0);
        if (id == null) { if (warn) Dialogs.warn(this, "Select a purchase order first."); return null; }
        for (DemoData.PoRow po : DemoData.POS) if (po.id == (Integer) id) return po;
        return null;
    }

    private void receive() {
        DemoData.PoRow po = selectedPo(true);
        if (po == null) return;
        if (!"PENDING".equals(po.status)) { Dialogs.warn(this, "Only PENDING orders can be received."); return; }
        if (ReceiveOrderDialog.show(this, session, po)) refresh();
    }

    private void cancel() {
        DemoData.PoRow po = selectedPo(true);
        if (po == null) return;
        if (!"PENDING".equals(po.status)) { Dialogs.warn(this, "Only PENDING orders can be cancelled."); return; }
        if (!Dialogs.confirm(this, "Cancel purchase order #" + po.id + "?")) return;
        // SERVICE: purchaseOrderService.cancel(po.id)
        po.status = "CANCELLED";
        DemoData.log(session.getUserId(), "PO_CANCELLED", "PO #" + po.id + " cancelled on " + LocalDate.now());
        refresh();
    }

    static class SupplierItem {
        final DemoData.SupplierRow row;
        SupplierItem(DemoData.SupplierRow r) { row = r; }
        @Override public String toString() { return row.name; }
        @Override public boolean equals(Object o) { return o instanceof SupplierItem && ((SupplierItem) o).row.id == row.id; }
        @Override public int hashCode() { return row.id; }
    }
}
