package ui.purchase;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Receive a delivery: for each order line enter batch number, expiry date and
 * quantity received. The service then creates the Stock Batches (PDF 5.4).
 * Expiry date must be in the future.
 * Owner: FE Dev 2.
 */
public final class ReceiveOrderDialog {

    private ReceiveOrderDialog() { }

    public static boolean show(Component parent, UiSession session, DemoData.PoRow po) {
        String[] cols = {"Medicine", "Ordered", "Batch number *", "Expiry (yyyy-mm-dd) *", "Qty received *"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c >= 2; }
        };
        for (DemoData.PoItem i : po.items) {
            DemoData.MedicineRow m = DemoData.medicine(i.medicineId);
            model.addRow(new Object[]{m.brand + " " + m.strength, i.qty, "",
                    LocalDate.now().plusYears(1).toString(), String.valueOf(i.qty)});
        }
        JTable t = new JTable(model);
        t.setRowHeight(28);
        t.setFont(Theme.BODY);
        t.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(720, 200));

        JPanel p = new FormBuilder()
                .addWide(new JLabel("PO #" + po.id + "  \u2022  " + DemoData.supplier(po.supplierId).name))
                .addWide(sp)
                .addWide(FormBuilder.hint("Double-click a cell to type. Expiry date must be after today."))
                .build();

        while (Dialogs.form(parent, "Receive purchase order", p)) {
            if (t.isEditing()) t.getCellEditor().stopCellEditing();
            try {
                // validate every line first, then save
                for (int r = 0; r < model.getRowCount(); r++) {
                    String batch = model.getValueAt(r, 2).toString().trim();
                    if (batch.isEmpty()) throw new IllegalArgumentException("Line " + (r + 1) + ": batch number is required.");
                    LocalDate exp = LocalDate.parse(model.getValueAt(r, 3).toString().trim());
                    if (!exp.isAfter(LocalDate.now()))
                        throw new IllegalArgumentException("Line " + (r + 1) + ": expiry date must be in the future.");
                    int q = Integer.parseInt(model.getValueAt(r, 4).toString().trim());
                    if (q <= 0) throw new IllegalArgumentException("Line " + (r + 1) + ": quantity must be > 0.");
                }
            } catch (DateTimeParseException ex) {
                Dialogs.error(parent, "InvalidInputException: expiry date must be yyyy-mm-dd."); continue;
            } catch (NumberFormatException ex) {
                Dialogs.error(parent, "InvalidInputException: quantity must be a whole number."); continue;
            } catch (IllegalArgumentException ex) {
                Dialogs.error(parent, "InvalidInputException: " + ex.getMessage()); continue;
            }

            // SERVICE: inventoryService.receiveOrder(po, List<ReceivedLine>)  -> creates StockBatch rows, PO RECEIVED, audit log
            for (int r = 0; r < model.getRowCount(); r++) {
                DemoData.PoItem item = po.items.get(r);
                DemoData.BatchRow b = new DemoData.BatchRow();
                b.id = DemoData.nextId();
                b.medicineId = item.medicineId;
                b.supplierId = po.supplierId;
                b.batchNo = model.getValueAt(r, 2).toString().trim();
                b.expiry = LocalDate.parse(model.getValueAt(r, 3).toString().trim());
                b.qtyReceived = b.qtyRemaining = Integer.parseInt(model.getValueAt(r, 4).toString().trim());
                b.cost = item.unitCost;
                b.received = LocalDate.now();
                DemoData.BATCHES.add(b);
            }
            po.status = "RECEIVED";
            DemoData.log(session.getUserId(), "PO_RECEIVED", "PO #" + po.id + " received, " + po.items.size() + " batches created");
            Dialogs.success(parent, "Order received. " + po.items.size() + " stock batch(es) created.");
            return true;
        }
        return false;
    }
}
