package ui.inventory;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * Write off an expired or damaged stock batch (Pharmacist only).
 * Owner: FE Dev 2.
 */
public final class WriteOffDialog {

    private WriteOffDialog() { }

    public static boolean show(Component parent, UiSession session, DemoData.BatchRow b) {
        if ("WRITTEN_OFF".equals(b.status) || b.qtyRemaining == 0) {
            Dialogs.warn(parent, "This batch has nothing left to write off.");
            return false;
        }
        DemoData.MedicineRow m = DemoData.medicine(b.medicineId);
        JComboBox<String> reason = new JComboBox<>(new String[]{"EXPIRED", "DAMAGED"});
        if ("EXPIRED".equals(b.status)) reason.setSelectedItem("EXPIRED");
        JTextArea note = new JTextArea(3, 22);
        note.setLineWrap(true);

        JPanel f = new FormBuilder()
                .add("Medicine", new JLabel(m.brand + " " + m.strength))
                .add("Batch #", new JLabel(b.batchNo))
                .add("Expiry", new JLabel(b.expiry.toString()))
                .add("Quantity", new JLabel(String.valueOf(b.qtyRemaining)))
                .add("Reason *", reason)
                .add("Notes", new JScrollPane(note))
                .addWide(FormBuilder.hint("The whole remaining quantity will be removed from sellable stock."))
                .build();
        if (!Dialogs.form(parent, "Write off stock batch", f)) return false;
        if (!Dialogs.confirm(parent, "Write off " + b.qtyRemaining + " units of " + m.brand + "? This cannot be undone.")) return false;

        // SERVICE: inventoryService.writeOff(b.id, reason, note, session user)  (requires PHARMACIST)
        int qty = b.qtyRemaining;
        b.qtyRemaining = 0;
        b.status = "WRITTEN_OFF";
        DemoData.log(session.getUserId(), "STOCK_WRITTEN_OFF",
                b.batchNo + " (" + m.brand + ") qty " + qty + " - " + reason.getSelectedItem() + " " + note.getText().trim());
        Dialogs.success(parent, "Batch written off.");
        return true;
    }
}
