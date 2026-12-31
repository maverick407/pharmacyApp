package ui.pos;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

/**
 * Receipt preview with "Save .txt" and "Print" buttons.
 * Owner: FE Dev 1.
 *
 * INTEGRATION NOTE: the receipt file itself is written by BE Dev 5
 * (ReceiptService / SaleService). This dialog only previews the text and
 * triggers the save; replace {@link #buildText} with receiptService.buildReceipt(sale).
 */
public final class ReceiptDialog {

    private ReceiptDialog() { }

    public static void show(Component parent, DemoData.SaleRow sale) {
        String text = buildText(sale);
        JTextArea area = new JTextArea(text);
        area.setFont(Theme.MONO);
        area.setEditable(false);
        area.setBorder(Theme.padding(12));
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(440, 460));

        JDialog d = new JDialog(Dialogs.windowOf(parent), "Receipt #" + sale.id, Dialog.ModalityType.APPLICATION_MODAL);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        RoundedButton save = RoundedButton.primary("Save .txt");
        RoundedButton print = RoundedButton.neutral("Print");
        RoundedButton close = RoundedButton.success("Done");
        buttons.add(save); buttons.add(print); buttons.add(close);

        save.addActionListener(e -> saveTxt(d, sale, text));
        print.addActionListener(e -> {
            try { area.print(); } catch (Exception ex) { Dialogs.error(d, "Printing failed: " + ex.getMessage()); }
        });
        close.addActionListener(e -> d.dispose());

        d.getRootPane().setDefaultButton(close);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        save.setMnemonic('S');
        print.setMnemonic('P');
        d.setLayout(new BorderLayout());
        d.add(sp, BorderLayout.CENTER);
        d.add(buttons, BorderLayout.SOUTH);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    static String buildText(DemoData.SaleRow s) {
        StringBuilder b = new StringBuilder();
        String line = "----------------------------------------\n";
        b.append("            CITY PHARMACY\n");
        b.append("     No. 12, Main Street, Colombo\n");
        b.append("          Tel: 011 234 5678\n");
        b.append(line);
        b.append(String.format("Receipt #: %d%n", s.id));
        b.append(String.format("Date     : %s%n", s.time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))));
        b.append(String.format("Cashier  : %s%n", DemoData.userName(s.cashierId)));
        DemoData.CustomerRow c = DemoData.customer(s.customerId);
        b.append(String.format("Customer : %s%n", c == null ? "Walk-in" : c.name));
        if (s.rxId != null) b.append(String.format("Rx #     : %d%n", s.rxId));
        b.append(line);
        b.append(String.format("%-20s %4s %6s %8s%n", "Item", "Qty", "Price", "Total"));
        for (DemoData.SaleItem i : s.items) {
            DemoData.MedicineRow m = DemoData.medicine(i.medicineId);
            String name = m.brand + " " + m.strength;
            if (name.length() > 20) name = name.substring(0, 20);
            b.append(String.format("%-20s %4d %6.2f %8.2f%n", name, i.qty, i.price, i.lineTotal()));
        }
        b.append(line);
        b.append(String.format("%-31s %8.2f%n", "Subtotal", s.subtotal));
        b.append(String.format("%-31s %8.2f%n", "Discount", s.discount));
        b.append(String.format("%-31s %8.2f%n", "TOTAL (Rs.)", s.total));
        b.append(String.format("%-31s %8s%n", "Paid by", s.payment));
        b.append(line);
        b.append("     Thank you! Get well soon.\n");
        return b.toString();
    }

    private static void saveTxt(Component parent, DemoData.SaleRow sale, String text) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("receipt_" + sale.id + ".txt"));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        // SERVICE: receiptService.writeReceipt(sale, fc.getSelectedFile())
        try (FileWriter w = new FileWriter(fc.getSelectedFile())) {
            w.write(text);
            Dialogs.success(parent, "Receipt saved to " + fc.getSelectedFile().getName());
        } catch (IOException ex) {
            Dialogs.error(parent, "Could not save receipt: " + ex.getMessage());
        }
    }
}
