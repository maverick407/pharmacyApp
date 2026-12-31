package ui.inventory;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * Supplier Management (PDF 3.4). Admin manages; Pharmacist views.
 * Owner: FE Dev 2.
 */
public class SupplierPanel extends BasePanel {

    private final StyledTable table = new StyledTable(
            new String[]{"ID", "Supplier", "Contact person", "Phone", "Email", "Address", "Status"});
    private final JTextField search = searchField("Search supplier name...");

    public SupplierPanel(UiSession s) {
        super(s, "Suppliers", s.isAdmin() ? "Add, update, deactivate and search suppliers" : "View only");

        RoundedButton find = RoundedButton.neutral("Search");
        RoundedButton orders = RoundedButton.primary("View Purchase Orders");
        toolbar().add(search);
        toolbar().add(find);
        toolbar().add(Box.createHorizontalStrut(20));
        if (s.isAdmin()) {
            RoundedButton add = RoundedButton.success("+ Add Supplier");
            RoundedButton edit = RoundedButton.primary("Edit");
            RoundedButton toggle = RoundedButton.danger("Activate / Deactivate");
            toolbar().add(add); toolbar().add(edit); toolbar().add(toggle);
            add.addActionListener(e -> form(null));
            table.onDoubleClick(() -> { DemoData.SupplierRow r = selected(); if (r != null) form(r); });
            shortcut("ctrl N", () -> form(null));
            edit.addActionListener(e -> { DemoData.SupplierRow r = selected(); if (r != null) form(r); });
            toggle.addActionListener(e -> {
                DemoData.SupplierRow r = selected();
                if (r == null || !Dialogs.confirm(this, (r.active ? "Deactivate " : "Activate ") + r.name + "?")) return;
                // SERVICE: supplierService.setActive(r.id, !r.active)
                r.active = !r.active;
                refresh();
            });
        }
        toolbar().add(orders);
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        liveSearch(search, this::refresh);
        orders.addActionListener(e -> showOrders());
        setContent(table.inScroll());
    }

    @Override
    public void refresh() {
        table.clear();
        String q = search.getText().trim().toLowerCase();
        // SERVICE: supplierService.searchByName(q)
        for (DemoData.SupplierRow r : DemoData.SUPPLIERS) {
            if (!q.isEmpty() && !r.name.toLowerCase().contains(q)) continue;
            table.addRow(r.id, r.name, r.contact, r.phone, r.email, r.address, r.active ? "ACTIVE" : "INACTIVE");
        }
    }

    private DemoData.SupplierRow selected() {
        Object id = table.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a supplier first."); return null; }
        return DemoData.supplier((Integer) id);
    }

    private void form(DemoData.SupplierRow r) {
        JTextField name = new JTextField(r == null ? "" : r.name);
        JTextField contact = new JTextField(r == null ? "" : r.contact);
        JTextField phone = new JTextField(r == null ? "" : r.phone);
        JTextField email = new JTextField(r == null ? "" : r.email);
        JTextField address = new JTextField(r == null ? "" : r.address);
        JPanel f = new FormBuilder().add("Supplier name *", name).add("Contact person", contact)
                .add("Phone *", phone).add("Email", email).add("Address", address)
                .addWide(FormBuilder.hint("Supplier name must be unique.")).build();
        while (Dialogs.form(this, r == null ? "Add supplier" : "Edit supplier", f)) {

        String n = name.getText().trim(), p = phone.getText().trim(), em = email.getText().trim();
        if (n.isEmpty() || p.isEmpty()) { Dialogs.error(this, "Name and phone are required."); continue; }
        if (!p.matches("0\\d{9}")) { Dialogs.error(this, "Phone must be 10 digits starting with 0."); continue; }
        if (!em.isEmpty() && !em.matches("[\\w.+-]+@[\\w-]+\\.[\\w.]+")) { Dialogs.error(this, "Email format is invalid."); continue; }
        boolean duplicate = false;
        for (DemoData.SupplierRow o : DemoData.SUPPLIERS) if (o != r && o.name.equalsIgnoreCase(n)) duplicate = true;
        if (duplicate) { Dialogs.error(this, "DuplicateRecordException: supplier already exists."); continue; }

        // SERVICE: supplierService.add(...) / update(...)
        if (r == null) DemoData.SUPPLIERS.add(new DemoData.SupplierRow(DemoData.nextId(), n,
                contact.getText().trim(), p, em, address.getText().trim()));
        else { r.name = n; r.contact = contact.getText().trim(); r.phone = p; r.email = em; r.address = address.getText().trim(); }
        refresh();
        Dialogs.success(this, "Supplier saved.");
        return;
        }
    }

    private void showOrders() {
        DemoData.SupplierRow r = selected();
        if (r == null) return;
        // SERVICE: purchaseOrderService.findBySupplier(r.id)
        StyledTable t = new StyledTable(new String[]{"PO #", "Order date", "Expected", "Lines", "Total (Rs.)", "Status"});
        for (DemoData.PoRow po : DemoData.POS)
            if (po.supplierId == r.id)
                t.addRow(po.id, po.orderDate, po.expectedDate, po.items.size(), String.format("%.2f", po.total()), po.status);
        JScrollPane sp = t.inScroll();
        sp.setPreferredSize(new Dimension(600, 260));
        JOptionPane.showMessageDialog(this, sp, "Purchase orders - " + r.name, JOptionPane.PLAIN_MESSAGE);
    }
}
