package ui.prescription;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * Prescription Register / Verify / Reject (PDF 3.8, 5.3).
 * Cashier & Pharmacist register. Only Pharmacist verifies or rejects.
 * Owner: FE Dev 2.
 */
public class PrescriptionPanel extends BasePanel {

    private final StyledTable list = new StyledTable(new String[]{"Rx #", "Customer", "Phone", "Doctor", "Reg. no",
            "Date", "Registered by", "Verified by", "Status"});
    private final StyledTable items = new StyledTable(new String[]{"Medicine", "Qty", "Dosage instructions", "Rx only", "In stock"});
    private final JLabel reasonLabel = new JLabel(" ");
    private final JTextField search = searchField("Customer name or phone...");
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All statuses", "PENDING", "VERIFIED", "REJECTED", "DISPENSED"});
    private final DateFilter dates = new DateFilter(this::refresh);

    public PrescriptionPanel(UiSession s) {
        super(s, "Prescriptions", s.isPharmacist()
                ? "Register prescriptions and verify or reject pending ones"
                : "Register a customer's prescription - a pharmacist will verify it");

        RoundedButton find = RoundedButton.neutral("Search");
        RoundedButton register = RoundedButton.success("+ Register Prescription");
        toolbar().add(search);
        toolbar().add(statusFilter);
        toolbar().add(dates);
        toolbar().add(find);
        toolbar().add(Box.createHorizontalStrut(20));
        toolbar().add(register);
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        liveSearch(search, this::refresh);
        statusFilter.addActionListener(e -> refresh());
        register.addActionListener(e -> { if (RegisterPrescriptionDialog.show(this, session)) refresh(); });
        register.setToolTipText("Register prescription (Ctrl+N)");
        shortcut("ctrl N", register::doClick);

        if (s.isPharmacist()) {
            RoundedButton verify = RoundedButton.primary("\u2714 Verify");
            RoundedButton reject = RoundedButton.danger("\u2716 Reject");
            toolbar().add(verify);
            toolbar().add(reject);
            verify.addActionListener(e -> verify());
            reject.addActionListener(e -> reject());
            statusFilter.setSelectedItem("PENDING");
        }

        list.getSelectionModel().addListSelectionListener(e -> showItems());
        JPanel bottom = card(new BorderLayout(0, 6));
        JLabel t = new JLabel("Prescription items");
        t.setFont(Theme.SUBTITLE);
        reasonLabel.setForeground(Theme.DANGER);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(t, BorderLayout.WEST);
        head.add(reasonLabel, BorderLayout.EAST);
        bottom.add(head, BorderLayout.NORTH);
        bottom.add(items.inScroll(), BorderLayout.CENTER);

        setContentPlain(split(JSplitPane.VERTICAL_SPLIT, inCard(list.inScroll()), bottom, 0.55));
    }

    @Override
    public void refresh() {
        list.clear();
        items.clear();
        String q = search.getText().trim().toLowerCase();
        String st = (String) statusFilter.getSelectedItem();
        // SERVICE: prescriptionService.filter(status, customerQuery, date)
        for (DemoData.RxRow r : DemoData.PRESCRIPTIONS) {
            DemoData.CustomerRow c = DemoData.customer(r.customerId);
            if (!q.isEmpty() && !c.name.toLowerCase().contains(q) && !c.phone.contains(q)) continue;
            if (st != null && !st.startsWith("All") && !st.equals(r.status)) continue;
            if (!dates.matches(r.date)) continue;
            list.addRow(r.id, c.name, c.phone, r.doctor, r.doctorRegNo, r.date,
                    DemoData.userName(r.registeredBy), DemoData.userName(r.verifiedBy), r.status);
        }
    }

    private DemoData.RxRow selected(boolean warn) {
        Object id = list.selectedValue(0);
        if (id == null) { if (warn) Dialogs.warn(this, "Select a prescription first."); return null; }
        return DemoData.prescription((Integer) id);
    }

    private void showItems() {
        items.clear();
        reasonLabel.setText(" ");
        DemoData.RxRow r = selected(false);
        if (r == null) return;
        for (DemoData.RxItem i : r.items) {
            DemoData.MedicineRow m = DemoData.medicine(i.medicineId);
            items.addRow(m.brand + " " + m.strength, i.qty, i.dosage, m.rxOnly ? "YES" : "No", DemoData.availableStock(m.id));
        }
        if ("REJECTED".equals(r.status)) reasonLabel.setText("Rejected: " + r.rejectionReason);
    }

    private void verify() {
        DemoData.RxRow r = selected(true);
        if (r == null) return;
        if (!"PENDING".equals(r.status)) { Dialogs.warn(this, "Only PENDING prescriptions can be verified."); return; }
        if (!Dialogs.confirm(this, "Mark prescription #" + r.id + " as VERIFIED?")) return;
        // SERVICE: prescriptionService.verify(r.id, session user)   (throws UnauthorizedAccessException if not pharmacist)
        r.status = "VERIFIED";
        r.verifiedBy = session.getUserId();
        DemoData.log(session.getUserId(), "RX_VERIFIED", "Prescription #" + r.id);
        refresh();
    }

    private void reject() {
        DemoData.RxRow r = selected(true);
        if (r == null) return;
        if (!"PENDING".equals(r.status)) { Dialogs.warn(this, "Only PENDING prescriptions can be rejected."); return; }
        String reason = Dialogs.ask(this, "Reason for rejecting prescription #" + r.id + ":");
        if (reason == null) return;
        if (reason.trim().isEmpty()) { Dialogs.error(this, "A rejection reason is required."); return; }
        // SERVICE: prescriptionService.reject(r.id, reason, session user)
        r.status = "REJECTED";
        r.rejectionReason = reason.trim();
        r.verifiedBy = session.getUserId();
        DemoData.log(session.getUserId(), "RX_REJECTED", "Prescription #" + r.id + ": " + reason.trim());
        refresh();
    }
}
