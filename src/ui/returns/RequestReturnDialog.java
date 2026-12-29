package ui.returns;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/**
 * Look up the original sale by number, pick the line, quantity and reason.
 * Quantity can never exceed what was sold (minus earlier returns).
 * Owner: FE Dev 2.
 */
public final class RequestReturnDialog {

    private RequestReturnDialog() { }

    public static boolean show(Component parent, UiSession session) {
        String no = Dialogs.ask(parent, "Original sale / receipt number:");
        if (no == null) return false;
        DemoData.SaleRow sale;
        try {
            // SERVICE: saleService.findById(id)
            sale = DemoData.sale(Integer.parseInt(no.trim()));
        } catch (NumberFormatException ex) {
            Dialogs.error(parent, "Sale number must be a number.");
            return false;
        }
        if (sale == null) { Dialogs.error(parent, "Sale #" + no.trim() + " was not found."); return false; }
        return show(parent, session, sale);
    }

    /** Same form when the sale is already known (Sales History screen). */
    public static boolean show(Component parent, UiSession session, DemoData.SaleRow sale) {

        StyledTable lines = new StyledTable(new String[]{"Line", "Medicine", "Batch", "Qty sold", "Already returned", "Unit price"});
        for (DemoData.SaleItem si : sale.items) {
            DemoData.MedicineRow m = DemoData.medicine(si.medicineId);
            DemoData.BatchRow b = DemoData.batch(si.batchId);
            lines.addRow(si.id, m.brand + " " + m.strength, b == null ? "-" : b.batchNo, si.qty,
                    alreadyReturned(sale.id, si.id), String.format("%.2f", si.price));
        }
        if (lines.getRowCount() > 0) lines.setRowSelectionInterval(0, 0);
        JScrollPane sp = lines.inScroll();
        sp.setPreferredSize(new Dimension(620, 160));
        JTextField qty = new JTextField("1", 5);
        JTextField reason = new JTextField(24);

        DemoData.CustomerRow c = DemoData.customer(sale.customerId);
        JPanel f = new FormBuilder()
                .addWide(new JLabel("Sale #" + sale.id + "  \u2022  " + sale.time.toLocalDate()
                        + "  \u2022  " + (c == null ? "Walk-in" : c.name) + String.format("  \u2022  Rs. %.2f", sale.total)))
                .addWide(sp)
                .add("Quantity to return *", qty)
                .add("Reason *", reason)
                .build();

        while (Dialogs.form(parent, "Request return", f)) {
            Object lineId = lines.selectedValue(0);
            if (lineId == null) { Dialogs.error(parent, "Select the sale line being returned."); continue; }
            if (reason.getText().trim().isEmpty()) { Dialogs.error(parent, "Reason is required."); continue; }
            int q;
            try { q = Integer.parseInt(qty.getText().trim()); }
            catch (NumberFormatException ex) { Dialogs.error(parent, "Quantity must be a whole number."); continue; }
            DemoData.SaleItem si = null;
            for (DemoData.SaleItem i : sale.items) if (i.id == (Integer) lineId) si = i;
            int max = si.qty - alreadyReturned(sale.id, si.id);
            if (q <= 0 || q > max) { Dialogs.error(parent, "Quantity must be between 1 and " + max + "."); continue; }

            // SERVICE: returnService.requestReturn(sale, saleItem, q, reason, session user)
            DemoData.ReturnRow r = new DemoData.ReturnRow();
            r.id = DemoData.nextId();
            r.saleId = sale.id;
            r.saleItemId = si.id;
            r.qty = q;
            r.reason = reason.getText().trim();
            r.date = LocalDate.now();
            r.requestedBy = session.getUserId();
            DemoData.RETURNS.add(0, r);
            DemoData.log(session.getUserId(), "RETURN_REQUESTED", "Return #" + r.id + " for sale #" + sale.id);
            Dialogs.success(parent, "Return #" + r.id + " requested. A pharmacist must approve it.");
            return true;
        }
        return false;
    }

    private static int alreadyReturned(int saleId, int saleItemId) {
        int n = 0;
        for (DemoData.ReturnRow r : DemoData.RETURNS)
            if (r.saleId == saleId && r.saleItemId == saleItemId && !"REJECTED".equals(r.status)) n += r.qty;
        return n;
    }
}
