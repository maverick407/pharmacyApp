package ui.returns;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/**
 * Returns: Request (Cashier / Pharmacist) and Approve / Reject (Pharmacist only). PDF 3.10, 5.5.
 * Owner: FE Dev 2.
 */
public class ReturnsPanel extends BasePanel {

    private final StyledTable table = new StyledTable(new String[]{"Return #", "Sale #", "Medicine", "Qty", "Reason",
            "Date", "Requested by", "Approved by", "Refund (Rs.)", "Restocked", "Status"});
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All statuses", "PENDING", "APPROVED", "REJECTED"});

    public ReturnsPanel(UiSession s) {
        super(s, "Returns", s.isPharmacist()
                ? "Approve or reject return requests; restock resellable items"
                : "Find the original sale and request a return");

        RoundedButton request = RoundedButton.success("+ Request Return");
        toolbar().add(statusFilter);
        toolbar().add(Box.createHorizontalStrut(20));
        toolbar().add(request);
        statusFilter.addActionListener(e -> refresh());
        request.addActionListener(e -> { if (RequestReturnDialog.show(this, session)) refresh(); });

        if (s.isPharmacist()) {
            RoundedButton approve = RoundedButton.primary("\u2714 Approve");
            RoundedButton reject = RoundedButton.danger("\u2716 Reject");
            toolbar().add(approve);
            toolbar().add(reject);
            approve.addActionListener(e -> approve());
            reject.addActionListener(e -> reject());
        }
        setContent(table.inScroll());
    }

    @Override
    public void refresh() {
        table.clear();
        String st = (String) statusFilter.getSelectedItem();
        // SERVICE: returnService.findAll() / findByStatus(st)
        for (DemoData.ReturnRow r : DemoData.RETURNS) {
            if (st != null && !st.startsWith("All") && !st.equals(r.status)) continue;
            DemoData.SaleItem si = item(r);
            DemoData.MedicineRow m = DemoData.medicine(si.medicineId);
            table.addRow(r.id, r.saleId, m.brand, r.qty, r.reason, r.date, DemoData.userName(r.requestedBy),
                    DemoData.userName(r.approvedBy), r.refund == 0 ? "-" : String.format("%.2f", r.refund),
                    "APPROVED".equals(r.status) ? (r.restocked ? "Yes" : "No") : "-", r.status);
        }
    }

    static DemoData.SaleItem item(DemoData.ReturnRow r) {
        for (DemoData.SaleItem si : DemoData.sale(r.saleId).items) if (si.id == r.saleItemId) return si;
        return null;
    }

    private DemoData.ReturnRow selected() {
        Object id = table.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a return request first."); return null; }
        for (DemoData.ReturnRow r : DemoData.RETURNS) if (r.id == (Integer) id) return r;
        return null;
    }

    private void approve() {
        DemoData.ReturnRow r = selected();
        if (r == null) return;
        if (!"PENDING".equals(r.status)) { Dialogs.warn(this, "Only PENDING returns can be approved."); return; }
        DemoData.SaleItem si = item(r);
        DemoData.BatchRow b = DemoData.batch(si.batchId);
        DemoData.MedicineRow m = DemoData.medicine(si.medicineId);
        boolean batchExpired = b == null || b.expiry.isBefore(LocalDate.now()) || "WRITTEN_OFF".equals(b.status);

        JCheckBox resellable = new JCheckBox("Item is resellable (sealed, undamaged)");
        resellable.setEnabled(!batchExpired);
        double refund = r.qty * si.price;
        JPanel f = new FormBuilder()
                .add("Medicine", new JLabel(m.brand + " " + m.strength))
                .add("Batch", new JLabel(b == null ? "-" : b.batchNo + "  (expires " + b.expiry + ")"))
                .add("Quantity", new JLabel(String.valueOf(r.qty)))
                .add("Reason", new JLabel(r.reason))
                .add("Refund (Rs.)", new JLabel(String.format("%.2f", refund)))
                .add("", resellable)
                .addWide(FormBuilder.hint(batchExpired
                        ? "Batch is expired - the item will NOT be restocked."
                        : "If resellable, the quantity goes back into its batch."))
                .build();
        if (!Dialogs.form(this, "Approve return #" + r.id, f)) return;

        // SERVICE: returnService.approve(r.id, resellable.isSelected(), session user)
        //          -> refund from sale line price, restock if allowed, sale status PARTIALLY_RETURNED / RETURNED
        r.status = "APPROVED";
        r.approvedBy = session.getUserId();
        r.refund = refund;
        r.restocked = resellable.isSelected() && !batchExpired;
        if (r.restocked) {
            b.qtyRemaining += r.qty;
            if ("DEPLETED".equals(b.status)) b.status = "ACTIVE";
        }
        DemoData.SaleRow sale = DemoData.sale(r.saleId);
        int sold = 0, returned = 0;
        for (DemoData.SaleItem i : sale.items) sold += i.qty;
        for (DemoData.ReturnRow o : DemoData.RETURNS)
            if (o.saleId == sale.id && "APPROVED".equals(o.status)) returned += o.qty;
        sale.status = returned >= sold ? "RETURNED" : "PARTIALLY_RETURNED";
        DemoData.log(session.getUserId(), "RETURN_APPROVED",
                String.format("Return #%d refund Rs. %.2f restocked=%s", r.id, refund, r.restocked));
        Dialogs.success(this, String.format("Return approved. Refund Rs. %.2f%s", refund, r.restocked ? " (restocked)" : ""));
        refresh();
    }

    private void reject() {
        DemoData.ReturnRow r = selected();
        if (r == null) return;
        if (!"PENDING".equals(r.status)) { Dialogs.warn(this, "Only PENDING returns can be rejected."); return; }
        if (!Dialogs.confirm(this, "Reject return #" + r.id + "?")) return;
        // SERVICE: returnService.reject(r.id, session user)
        r.status = "REJECTED";
        r.approvedBy = session.getUserId();
        DemoData.log(session.getUserId(), "RETURN_REJECTED", "Return #" + r.id);
        refresh();
    }
}
