package ui.pos;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * "Load prescription into cart" picker (PDF 5.3).
 * Lists only VERIFIED prescriptions; a DISPENSED one can never be loaded again.
 * Owner: FE Dev 1.
 */
public final class LoadPrescriptionDialog {

    private LoadPrescriptionDialog() { }

    /** @return the chosen verified prescription, or null */
    public static DemoData.RxRow choose(Component parent) {
        StyledTable rxTable = new StyledTable(new String[]{"Rx #", "Customer", "Phone", "Doctor", "Date", "Items", "Status"});
        StyledTable items = new StyledTable(new String[]{"Medicine", "Qty", "Dosage"});

        // SERVICE: prescriptionService.findByStatus(PrescriptionStatus.VERIFIED)
        for (DemoData.RxRow r : DemoData.PRESCRIPTIONS) {
            if (!"VERIFIED".equals(r.status)) continue;
            DemoData.CustomerRow c = DemoData.customer(r.customerId);
            rxTable.addRow(r.id, c.name, c.phone, r.doctor, r.date, r.items.size(), r.status);
        }
        rxTable.getSelectionModel().addListSelectionListener(e -> {
            items.clear();
            Object id = rxTable.selectedValue(0);
            if (id == null) return;
            for (DemoData.RxItem i : DemoData.prescription((Integer) id).items) {
                DemoData.MedicineRow m = DemoData.medicine(i.medicineId);
                items.addRow(m.brand + " " + m.strength, i.qty, i.dosage);
            }
        });

        JPanel p = new JPanel(new GridLayout(2, 1, 0, 8));
        p.add(rxTable.inScroll());
        p.add(items.inScroll());
        p.setPreferredSize(new Dimension(680, 380));
        if (rxTable.getRowCount() == 0) {
            Dialogs.info(parent, "There are no VERIFIED prescriptions waiting.");
            return null;
        }
        rxTable.setRowSelectionInterval(0, 0);
        if (!Dialogs.form(parent, "Load verified prescription", p)) return null;
        Object id = rxTable.selectedValue(0);
        return id == null ? null : DemoData.prescription((Integer) id);
    }
}
