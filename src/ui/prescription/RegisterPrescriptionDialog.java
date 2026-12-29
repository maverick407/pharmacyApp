package ui.prescription;

import ui.common.*;
import ui.customers.CustomerPanel;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Register a prescription with its medicine lines. Status starts as PENDING.
 * Owner: FE Dev 2.
 */
public final class RegisterPrescriptionDialog {

    private RegisterPrescriptionDialog() { }

    public static boolean show(Component parent, UiSession session) {
        JComboBox<CustItem> customer = new JComboBox<>();
        for (DemoData.CustomerRow c : DemoData.CUSTOMERS) if (c.active) customer.addItem(new CustItem(c));
        RoundedButton newCust = RoundedButton.neutral("+ New customer");
        newCust.addActionListener(e -> {
            DemoData.CustomerRow c = CustomerPanel.openForm(parent, session, null);
            if (c != null) { CustItem it = new CustItem(c); customer.addItem(it); customer.setSelectedItem(it); }
        });
        JPanel custRow = new JPanel(new BorderLayout(6, 0));
        custRow.add(customer, BorderLayout.CENTER);
        custRow.add(newCust, BorderLayout.EAST);

        JTextField doctor = new JTextField();
        JTextField regNo = new JTextField();
        JTextField date = new JTextField(LocalDate.now().toString());

        JComboBox<MedItem> med = new JComboBox<>();
        for (DemoData.MedicineRow m : DemoData.MEDICINES) if (m.active) med.addItem(new MedItem(m));
        JTextField qty = new JTextField("10", 5);
        JTextField dosage = new JTextField("1 tablet twice a day", 14);
        RoundedButton addLine = RoundedButton.success("Add");
        RoundedButton remove = RoundedButton.danger("Remove line");

        StyledTable lines = new StyledTable(new String[]{"ID", "Medicine", "Qty", "Dosage instructions"});
        addLine.addActionListener(e -> {
            try {
                int q = Integer.parseInt(qty.getText().trim());
                if (q <= 0) throw new NumberFormatException();
                if (dosage.getText().trim().isEmpty()) { Dialogs.error(parent, "Enter dosage instructions."); return; }
                MedItem mi = (MedItem) med.getSelectedItem();
                lines.addRow(mi.row.id, mi.toString(), q, dosage.getText().trim());
            } catch (NumberFormatException ex) {
                Dialogs.error(parent, "Quantity must be a whole number greater than 0.");
            }
        });
        remove.addActionListener(e -> { int r = lines.selectedModelRow(); if (r >= 0) lines.model().removeRow(r); });

        JPanel entry = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        entry.add(med); entry.add(new JLabel("Qty")); entry.add(qty);
        entry.add(new JLabel("Dosage")); entry.add(dosage); entry.add(addLine); entry.add(remove);
        JScrollPane sp = lines.inScroll();
        sp.setPreferredSize(new Dimension(640, 180));

        JPanel form = new FormBuilder()
                .add("Customer *", custRow)
                .add("Doctor name *", doctor)
                .add("Doctor reg. no", regNo)
                .add("Prescription date *", date)
                .addWide(entry)
                .addWide(sp)
                .addWide(FormBuilder.hint("Prescription date cannot be in the future. Status will be PENDING until a pharmacist verifies it."))
                .build();

        while (Dialogs.form(parent, "Register prescription", form)) {
            if (customer.getSelectedItem() == null) { Dialogs.error(parent, "Select or register a customer."); continue; }
            if (doctor.getText().trim().isEmpty()) { Dialogs.error(parent, "Doctor name is required."); continue; }
            if (lines.model().getRowCount() == 0) { Dialogs.error(parent, "Add at least one medicine."); continue; }
            LocalDate d;
            try { d = LocalDate.parse(date.getText().trim()); }
            catch (DateTimeParseException ex) { Dialogs.error(parent, "Date must be yyyy-mm-dd."); continue; }
            if (d.isAfter(LocalDate.now())) { Dialogs.error(parent, "Prescription date cannot be in the future."); continue; }

            // SERVICE: prescriptionService.register(customer, doctor, regNo, date, items, session user)
            DemoData.RxRow r = new DemoData.RxRow();
            r.id = DemoData.nextId();
            r.customerId = ((CustItem) customer.getSelectedItem()).row.id;
            r.doctor = doctor.getText().trim();
            r.doctorRegNo = regNo.getText().trim();
            r.date = d;
            r.registeredBy = session.getUserId();
            for (int i = 0; i < lines.model().getRowCount(); i++)
                r.items.add(new DemoData.RxItem((Integer) lines.model().getValueAt(i, 0),
                        (Integer) lines.model().getValueAt(i, 2), lines.model().getValueAt(i, 3).toString()));
            DemoData.PRESCRIPTIONS.add(0, r);
            DemoData.log(session.getUserId(), "RX_REGISTERED", "Prescription #" + r.id);
            Dialogs.success(parent, "Prescription #" + r.id + " registered (PENDING).");
            return true;
        }
        return false;
    }

    static class CustItem {
        final DemoData.CustomerRow row;
        CustItem(DemoData.CustomerRow r) { row = r; }
        @Override public String toString() { return row.name + " (" + row.phone + ")"; }
    }

    static class MedItem {
        final DemoData.MedicineRow row;
        MedItem(DemoData.MedicineRow r) { row = r; }
        @Override public String toString() { return row.brand + " " + row.strength; }
    }
}
