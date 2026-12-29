package ui.purchase;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Create a purchase order with several medicine lines (status PENDING).
 * "Add low-stock items" fills the lines from the LOW STOCK list (PDF 5.4).
 * Owner: FE Dev 2.
 */
public final class CreatePurchaseOrderDialog {

    private CreatePurchaseOrderDialog() { }

    /** @return true if an order was created */
    public static boolean show(Component parent, UiSession session) {
        JComboBox<PurchaseOrderPanel.SupplierItem> supplier = new JComboBox<>();
        for (DemoData.SupplierRow r : DemoData.SUPPLIERS)
            if (r.active) supplier.addItem(new PurchaseOrderPanel.SupplierItem(r));
        JTextField expected = new JTextField(LocalDate.now().plusDays(7).toString());

        JComboBox<MedItem> medicine = new JComboBox<>();
        for (DemoData.MedicineRow m : DemoData.MEDICINES) if (m.active) medicine.addItem(new MedItem(m));
        JTextField qty = new JTextField("100", 6);
        JTextField cost = new JTextField(6);

        StyledTable linesTable = new StyledTable(new String[]{"ID", "Medicine", "Qty", "Unit cost (Rs.)", "Line total (Rs.)"});
        JLabel total = new JLabel("Total: Rs. 0.00");
        total.setFont(Theme.SUBTITLE);

        RoundedButton addLine = RoundedButton.success("Add line");
        RoundedButton addLow = RoundedButton.warning("Add low-stock items");
        RoundedButton remove = RoundedButton.danger("Remove line");

        Runnable recalc = () -> {
            double t = 0;
            for (int r = 0; r < linesTable.model().getRowCount(); r++)
                t += Double.parseDouble(linesTable.model().getValueAt(r, 4).toString());
            total.setText(String.format("Total: Rs. %.2f", t));
        };

        addLine.addActionListener(e -> {
            try {
                MedItem mi = (MedItem) medicine.getSelectedItem();
                int q = Integer.parseInt(qty.getText().trim());
                double c = Money.parse(cost.getText());
                if (q <= 0 || c <= 0) throw new NumberFormatException();
                linesTable.addRow(mi.row.id, mi.toString(), q, String.format("%.2f", c), String.format("%.2f", q * c));
                recalc.run();
            } catch (NumberFormatException ex) {
                Dialogs.error(parent, "Quantity must be a whole number > 0 and unit cost a number > 0.");
            }
        });
        addLow.addActionListener(e -> {
            // SERVICE: medicineService.getLowStockMedicines()
            for (DemoData.MedicineRow m : DemoData.MEDICINES) {
                if (!m.active || DemoData.availableStock(m.id) > m.reorderLevel) continue;
                if (hasLine(linesTable, m.id)) continue;      // pressing the button twice must not double the order
                int q = Math.max(m.reorderLevel * 2, 50);
                double c = Math.round(m.price * 0.7 * 100) / 100.0;
                linesTable.addRow(m.id, new MedItem(m).toString(), q, String.format("%.2f", c), String.format("%.2f", q * c));
            }
            recalc.run();
        });
        remove.addActionListener(e -> {
            int r = linesTable.selectedModelRow();
            if (r >= 0) { linesTable.model().removeRow(r); recalc.run(); }
        });

        JPanel lineEntry = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        lineEntry.add(medicine); lineEntry.add(new JLabel("Qty")); lineEntry.add(qty);
        lineEntry.add(new JLabel("Unit cost")); lineEntry.add(cost); lineEntry.add(addLine);

        JPanel lineBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        lineBtns.add(addLow); lineBtns.add(remove); lineBtns.add(Box.createHorizontalStrut(30)); lineBtns.add(total);

        JScrollPane sp = linesTable.inScroll();
        sp.setPreferredSize(new Dimension(640, 220));

        JPanel form = new FormBuilder()
                .add("Supplier *", supplier)
                .add("Expected date (yyyy-mm-dd)", expected)
                .addWide(lineEntry)
                .addWide(sp)
                .addWide(lineBtns)
                .build();

        while (Dialogs.form(parent, "New purchase order", form)) {
            if (supplier.getSelectedItem() == null) { Dialogs.error(parent, "Choose a supplier."); continue; }
            if (linesTable.model().getRowCount() == 0) { Dialogs.error(parent, "Add at least one medicine line."); continue; }
            LocalDate exp;
            try { exp = LocalDate.parse(expected.getText().trim()); }
            catch (DateTimeParseException ex) { Dialogs.error(parent, "Expected date must be yyyy-mm-dd."); continue; }
            if (exp.isBefore(LocalDate.now())) { Dialogs.error(parent, "Expected date cannot be in the past."); continue; }

            // SERVICE: purchaseOrderService.createOrder(supplier, session user, expectedDate, items)
            DemoData.PoRow po = new DemoData.PoRow();
            po.id = DemoData.nextId();
            po.supplierId = ((PurchaseOrderPanel.SupplierItem) supplier.getSelectedItem()).row.id;
            po.createdBy = session.getUserId();
            po.orderDate = LocalDate.now();
            po.expectedDate = exp;
            for (int r = 0; r < linesTable.model().getRowCount(); r++)
                po.items.add(new DemoData.PoItem((Integer) linesTable.model().getValueAt(r, 0),
                        (Integer) linesTable.model().getValueAt(r, 2),
                        Double.parseDouble(linesTable.model().getValueAt(r, 3).toString())));
            DemoData.POS.add(0, po);
            DemoData.log(session.getUserId(), "PO_CREATED", "PO #" + po.id + String.format(" total Rs. %.2f", po.total()));
            Dialogs.success(parent, "Purchase order #" + po.id + " created (PENDING).");
            return true;
        }
        return false;
    }

    private static boolean hasLine(StyledTable t, int medicineId) {
        for (int r = 0; r < t.model().getRowCount(); r++)
            if (((Integer) t.model().getValueAt(r, 0)) == medicineId) return true;
        return false;
    }

    static class MedItem {
        final DemoData.MedicineRow row;
        MedItem(DemoData.MedicineRow r) { row = r; }
        @Override public String toString() { return row.code + " - " + row.brand + " " + row.strength; }
    }
}
