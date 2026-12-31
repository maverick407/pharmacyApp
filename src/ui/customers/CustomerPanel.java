package ui.customers;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Customer Registration & Search (all roles can register, PDF 3.7).
 * Also shows a customer's purchase and prescription history.
 * Owner: FE Dev 1.
 */
public class CustomerPanel extends BasePanel {

    private final StyledTable table = new StyledTable(
            new String[]{"ID", "Full name", "Phone", "Address", "Date of birth", "Registered", "Status"});
    private final JTextField search = searchField("Search by name or phone...");

    public CustomerPanel(UiSession s) {
        super(s, "Customers", "Register customers and search by name or phone number");

        RoundedButton find = RoundedButton.neutral("Search");
        RoundedButton add = RoundedButton.success("+ Register Customer");
        RoundedButton edit = RoundedButton.primary("Edit");
        RoundedButton history = RoundedButton.primary("View History");
        RoundedButton toggle = RoundedButton.danger("Activate / Deactivate");

        toolbar().add(search);
        toolbar().add(find);
        toolbar().add(Box.createHorizontalStrut(20));
        toolbar().add(add);
        toolbar().add(edit);
        toolbar().add(history);
        if (!s.isCashier()) toolbar().add(toggle);

        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        liveSearch(search, this::refresh);
        add.addActionListener(e -> {
            DemoData.CustomerRow c = openForm(this, session, null);
            if (c != null) refresh();
        });
        edit.addActionListener(e -> {
            DemoData.CustomerRow c = selected();
            if (c != null && openForm(this, session, c) != null) refresh();
        });
        history.addActionListener(e -> showHistory());
        toggle.addActionListener(e -> {
            DemoData.CustomerRow c = selected();
            if (c == null || !Dialogs.confirm(this, (c.active ? "Deactivate " : "Activate ") + c.name + "?")) return;
            // SERVICE: customerService.setActive(c.id, !c.active)
            c.active = !c.active;
            refresh();
        });

        table.onDoubleClick(() -> { DemoData.CustomerRow c = selected(); if (c != null && openForm(this, session, c) != null) refresh(); });
        shortcut("ctrl N", () -> { if (openForm(this, session, null) != null) refresh(); });
        add.setToolTipText("Register customer (Ctrl+N)");
        setContent(table.inScroll());
    }

    @Override
    public void refresh() {
        table.clear();
        String q = search.getText().trim().toLowerCase();
        // SERVICE: customerService.search(q)   (by name or phone)
        for (DemoData.CustomerRow c : DemoData.CUSTOMERS) {
            if (!q.isEmpty() && !c.name.toLowerCase().contains(q) && !c.phone.contains(q)) continue;
            table.addRow(c.id, c.name, c.phone, c.address, c.dob, c.registered, c.active ? "ACTIVE" : "INACTIVE");
        }
    }

    private DemoData.CustomerRow selected() {
        Object id = table.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a customer first."); return null; }
        return DemoData.customer((Integer) id);
    }

    /**
     * Register / edit form. Public + static so the POS and Prescription screens
     * can open it too ("register customer if new", PDF 5.3).
     * @return the saved customer, or null if cancelled
     */
    public static DemoData.CustomerRow openForm(Component parent, UiSession session, DemoData.CustomerRow existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.name);
        JTextField phone = new JTextField(existing == null ? "" : existing.phone);
        JTextField address = new JTextField(existing == null ? "" : existing.address);
        JTextField dob = new JTextField(existing == null || existing.dob == null ? "" : existing.dob.toString());
        JPanel form = new FormBuilder()
                .add("Full name *", name)
                .add("Phone *", phone)
                .add("Address", address)
                .add("Date of birth (yyyy-mm-dd)", dob)
                .addWide(FormBuilder.hint("Phone must be unique (10 digits). Birth date cannot be in the future."))
                .build();
        while (Dialogs.form(parent, existing == null ? "Register customer" : "Edit customer", form)) {

        String n = name.getText().trim(), p = phone.getText().trim();
        if (n.isEmpty() || p.isEmpty()) { Dialogs.error(parent, "Name and phone are required."); continue; }
        if (!p.matches("0\\d{9}")) { Dialogs.error(parent, "Phone must be 10 digits starting with 0."); continue; }
        LocalDate d = null;
        if (!dob.getText().trim().isEmpty()) {
            try { d = LocalDate.parse(dob.getText().trim()); }
            catch (DateTimeParseException ex) { Dialogs.error(parent, "Date of birth must be yyyy-mm-dd."); continue; }
            if (d.isAfter(LocalDate.now())) { Dialogs.error(parent, "Date of birth cannot be in the future."); continue; }
        }
        // SERVICE: customerService.register(...) / update(...)  throws DuplicateRecordException
        boolean duplicate = false;
        for (DemoData.CustomerRow o : DemoData.CUSTOMERS) if (o.phone.equals(p) && o != existing) duplicate = true;
        if (duplicate) { Dialogs.error(parent, "A customer with this phone already exists."); continue; }

        DemoData.CustomerRow c = existing;
        if (c == null) {
            c = new DemoData.CustomerRow();
            c.id = DemoData.nextId();
            c.registered = LocalDate.now();
            DemoData.CUSTOMERS.add(c);
        }
        c.name = n; c.phone = p; c.address = address.getText().trim(); c.dob = d;
        DemoData.log(session.getUserId(), existing == null ? "CUSTOMER_REGISTERED" : "CUSTOMER_UPDATED", n);
        Dialogs.success(parent, "Customer saved.");
        return c;
        }
        return null;
    }

    private void showHistory() {
        DemoData.CustomerRow c = selected();
        if (c == null) return;
        // SERVICE: saleService.findByCustomer(c.id), prescriptionService.findByCustomer(c.id)
        StyledTable sales = new StyledTable(new String[]{"Sale #", "Date", "Items", "Total (Rs.)", "Status"});
        for (DemoData.SaleRow s : DemoData.SALES)
            if (s.customerId != null && s.customerId == c.id)
                sales.addRow(s.id, s.time.toLocalDate(), s.items.size(), String.format("%.2f", s.total), s.status);
        StyledTable rx = new StyledTable(new String[]{"Rx #", "Date", "Doctor", "Status"});
        for (DemoData.RxRow r : DemoData.PRESCRIPTIONS)
            if (r.customerId == c.id) rx.addRow(r.id, r.date, r.doctor, r.status);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Purchases", sales.inScroll());
        tabs.addTab("Prescriptions", rx.inScroll());
        tabs.setPreferredSize(new Dimension(620, 300));
        JOptionPane.showMessageDialog(this, tabs, "History - " + c.name, JOptionPane.PLAIN_MESSAGE);
    }
}
