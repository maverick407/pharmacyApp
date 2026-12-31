package ui.pos;

import ui.common.*;
import ui.customers.CustomerPanel;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Point of Sale / Billing Cart screen (PDF 5.2 - the main process).
 *
 *  LEFT : search medicines, pick quantity, add to cart
 *  RIGHT: customer, loaded prescription, cart table, totals, payment, Complete Sale
 *
 * The cart is a Map of medicineId -> quantity (the back-end uses HashMap&lt;Medicine,Integer&gt;).
 * Owner: FE Dev 1.
 */
public class PosPanel extends BasePanel {

    // ---- left: search ----
    private final JTextField search = searchField("Search medicine...");
    private final StyledTable results = new StyledTable(
            new String[]{"ID", "Code", "Medicine", "Generic", "Form", "Price (Rs.)", "In stock", "Rx only"});
    private final JSpinner qty = new JSpinner(new SpinnerNumberModel(1, 1, 10000, 1));

    // ---- right: cart ----
    private final StyledTable cartTable = new StyledTable(
            new String[]{"ID", "Medicine", "Qty", "Unit (Rs.)", "Line total (Rs.)"});
    private final Map<Integer, Integer> cart = new LinkedHashMap<>();
    private final JLabel customerLabel = new JLabel("Walk-in customer");
    private final JLabel rxLabel = new JLabel("No prescription loaded");
    private final JLabel subtotalLabel = new JLabel("0.00");
    private final JTextField discountField = new JTextField("0.00", 8);
    private final JLabel totalLabel = new JLabel("0.00");
    private final JComboBox<String> payment = new JComboBox<>(new String[]{"CASH", "CARD"});

    private DemoData.CustomerRow customer;
    private DemoData.RxRow loadedRx;

    // ---- quick code / barcode entry + parked (held) bills ----
    private final JTextField scanField = searchField("Scan barcode + Enter");
    private final java.util.List<HeldBill> held = new java.util.ArrayList<>();
    private RoundedButton recallBtn;
    private boolean saving;                 // true while a sale is being saved, blocks a second F9

    /** A bill put on hold while the customer steps away from the counter. */
    private static class HeldBill {
        final Map<Integer, Integer> cart; final DemoData.CustomerRow customer; final DemoData.RxRow rx;
        final String discount; final java.time.LocalTime time = java.time.LocalTime.now().withNano(0);
        HeldBill(Map<Integer, Integer> c, DemoData.CustomerRow cu, DemoData.RxRow r, String d) {
            cart = new LinkedHashMap<>(c); customer = cu; rx = r; discount = d;
        }
        double total() { double t = 0; for (Map.Entry<Integer, Integer> e : cart.entrySet()) t += DemoData.medicine(e.getKey()).price * e.getValue(); return t; }
        @Override public String toString() {
            return String.format("%s  \u2022  %s  \u2022  %d item(s)  \u2022  Rs. %.2f", time,
                    customer == null ? "Walk-in" : customer.name, cart.size(), total());
        }
    }

    public PosPanel(UiSession s) {
        super(s, "Point of Sale", "F2 search  \u2022  F3 scan  \u2022  Enter adds  \u2022  Del removes  \u2022  F4 prescription  \u2022  F6 hold  \u2022  F7 recall  \u2022  F9 pay");

        RoundedButton find = RoundedButton.neutral("Search");
        RoundedButton newBill = RoundedButton.warning("New Bill");
        toolbar().add(search);
        toolbar().add(find);
        toolbar().add(Box.createHorizontalStrut(12));
        toolbar().add(scanField);
        toolbar().add(Box.createHorizontalStrut(12));
        RoundedButton hold = RoundedButton.neutral("Hold Bill");
        recallBtn = RoundedButton.primary("Recall (0)");
        hold.setToolTipText("Park this bill and serve the next customer (F6)");
        recallBtn.setToolTipText("Bring back a held bill (F7)");
        toolbar().add(hold);
        toolbar().add(recallBtn);
        toolbar().add(newBill);
        hold.addActionListener(e -> holdBill());
        recallBtn.addActionListener(e -> recallBill());
        scanField.addActionListener(e -> scan());
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        liveSearch(search, this::refresh);
        newBill.addActionListener(e -> { if (cart.isEmpty() || Dialogs.confirm(this, "Clear the current bill?")) clearBill(); });

        // Keyboard-first counter work: F2 search, Enter/double-click adds, Delete removes, F4 Rx, F9 pay
        results.onDoubleClick(this::addToCart);
        cartTable.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("DELETE"), "removeLine");
        cartTable.getActionMap().put("removeLine", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { removeLine(); }
        });
        shortcut("F2", () -> { search.requestFocusInWindow(); search.selectAll(); });
        shortcut("F4", this::loadPrescription);
        shortcut("F9", this::completeSale);
        shortcut("F3", () -> scanField.requestFocusInWindow());
        shortcut("F6", this::holdBill);
        shortcut("F7", this::recallBill);
        search.setToolTipText("F2 = search  \u2022  Enter/double-click = add  \u2022  Del = remove line  \u2022  F4 = load Rx  \u2022  F9 = pay");

        // the bill keeps a fixed width so TOTAL and its buttons are always visible
        JPanel bill = rightSide();
        bill.setPreferredSize(new Dimension(365, 0));
        JPanel both = new JPanel(new BorderLayout(14, 0));
        both.setOpaque(false);
        both.add(leftSide(), BorderLayout.CENTER);
        both.add(bill, BorderLayout.EAST);
        setContentPlain(both);
    }

    private JPanel leftSide() {
        JPanel p = card(new BorderLayout(0, 10));
        JLabel t = new JLabel("Medicines");
        t.setFont(Theme.SUBTITLE);
        p.add(t, BorderLayout.NORTH);
        hideIdColumn(results);
        int[] widths = {0, 78, 125, 50, 45, 78, 62, 50};      // price and stock must stay readable
        for (int i = 1; i < widths.length; i++) results.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        p.add(results.inScroll(), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.setOpaque(false);
        RoundedButton add = RoundedButton.success("Add to Cart  \u2192");
        bottom.add(label("Quantity"));
        qty.setPreferredSize(new Dimension(80, 32));
        bottom.add(qty);
        bottom.add(add);
        add.addActionListener(e -> addToCart());
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel rightSide() {
        JPanel p = card(new BorderLayout(0, 10));

        // header: customer + prescription
        JPanel head = new JPanel(new GridLayout(2, 1, 0, 6));
        head.setOpaque(false);
        JPanel custRow = new JPanel(new BorderLayout(8, 0));
        custRow.setOpaque(false);
        customerLabel.setFont(Theme.BODY_BOLD);
        JPanel custBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        custBtns.setOpaque(false);
        RoundedButton pick = RoundedButton.primary("Customer");
        RoundedButton newCust = RoundedButton.neutral("+ New");
        custBtns.add(pick); custBtns.add(newCust);
        custRow.add(customerLabel, BorderLayout.CENTER);
        custRow.add(custBtns, BorderLayout.EAST);

        JPanel rxRow = new JPanel(new BorderLayout(8, 0));
        rxRow.setOpaque(false);
        rxLabel.setForeground(Theme.TEXT_MUTED);
        RoundedButton loadRx = RoundedButton.primary("Load Prescription");
        rxRow.add(rxLabel, BorderLayout.CENTER);
        RoundedButton dropRx = RoundedButton.neutral("Clear");
        dropRx.setToolTipText("Take the prescription off this bill");
        dropRx.addActionListener(e -> removePrescription());
        JPanel rxBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        rxBtns.setOpaque(false);
        rxBtns.add(loadRx); rxBtns.add(dropRx);
        rxRow.add(rxBtns, BorderLayout.EAST);
        head.add(custRow);
        head.add(rxRow);
        p.add(head, BorderLayout.NORTH);

        pick.addActionListener(e -> pickCustomer());
        newCust.addActionListener(e -> {
            if (customerLocked()) return;
            DemoData.CustomerRow c = CustomerPanel.openForm(this, session, null);
            if (c != null) setCustomer(c);
        });
        loadRx.addActionListener(e -> loadPrescription());

        // cart table
        hideIdColumn(cartTable);
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(cartTable.inScroll(), BorderLayout.CENTER);
        JPanel cartBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        cartBtns.setOpaque(false);
        RoundedButton change = RoundedButton.neutral("Change Qty");
        RoundedButton remove = RoundedButton.danger("Remove");
        cartBtns.add(change); cartBtns.add(remove);
        center.add(cartBtns, BorderLayout.SOUTH);
        p.add(center, BorderLayout.CENTER);
        change.addActionListener(e -> changeQty());
        remove.addActionListener(e -> removeLine());

        // totals
        JPanel totals = new JPanel(new GridBagLayout());
        totals.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        addTotalRow(totals, c, 0, "Subtotal (Rs.)", subtotalLabel);
        addTotalRow(totals, c, 1, "Discount (Rs.)", discountField);
        totalLabel.setFont(Theme.BIG_NUM);
        totalLabel.setForeground(Theme.PRIMARY);
        addTotalRow(totals, c, 2, "TOTAL (Rs.)", totalLabel);
        payment.setPreferredSize(new Dimension(110, 30));
        addTotalRow(totals, c, 3, "Payment", payment);
        discountField.addActionListener(e -> updateTotals());
        liveSearch(discountField, this::updateTotals);
        discountField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusLost(java.awt.event.FocusEvent e) { updateTotals(); }
        });

        RoundedButton complete = RoundedButton.success("Complete Sale & Print Receipt");
        complete.setToolTipText("F9");
        complete.setFont(Theme.SUBTITLE);
        complete.addActionListener(e -> completeSale());
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        c.insets = new Insets(10, 4, 0, 4);
        totals.add(complete, c);
        p.add(totals, BorderLayout.SOUTH);
        return p;
    }

    private void addTotalRow(JPanel p, GridBagConstraints c, int row, String text, JComponent value) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; c.gridwidth = 1; c.fill = GridBagConstraints.NONE;
        p.add(label(text), c);
        c.gridx = 1; c.weightx = 1; c.anchor = GridBagConstraints.EAST;
        p.add(value, c);
        c.anchor = GridBagConstraints.WEST;
    }

    private static void hideIdColumn(JTable t) {
        t.getColumnModel().getColumn(0).setMinWidth(0);
        t.getColumnModel().getColumn(0).setMaxWidth(0);
    }

    // ------------------------------------------------------------- behaviour
    @Override
    public void refresh() {
        results.clear();
        String q = search.getText().trim().toLowerCase();
        // SERVICE: medicineService.searchMedicine(q)   (overloaded search in BE Dev 2's service)
        for (DemoData.MedicineRow m : DemoData.MEDICINES) {
            if (!m.active) continue;
            if (!q.isEmpty() && !m.brand.toLowerCase().contains(q) && !m.generic.toLowerCase().contains(q)
                    && !m.code.toLowerCase().contains(q)) continue;
            results.addRow(m.id, m.code, m.brand + " " + m.strength, m.generic, m.form,
                    String.format("%.2f", m.price), DemoData.availableStock(m.id), m.rxOnly ? "YES" : "No");
        }
    }

    private void addToCart() {
        Object id = results.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a medicine from the list."); return; }
        if (addLine((Integer) id, (Integer) qty.getValue())) qty.setValue(1);
    }

    /** Adds a line after the same checks the back-end will do (stock + prescription). */
    private boolean addLine(int medicineId, int quantity) {
        DemoData.MedicineRow m = DemoData.medicine(medicineId);
        int already = cart.getOrDefault(medicineId, 0);
        // SERVICE: cartService.addItem(medicine, quantity, loadedPrescription)
        //   catch InsufficientStockException / ExpiredMedicineException / UnauthorizedAccessException -> Dialogs.error(this, ex)
        if (!stockCovers(m, already + quantity) || !rxAllows(m, already + quantity)) return false;
        cart.put(medicineId, already + quantity);
        reloadCart();
        return true;
    }

    private boolean stockCovers(DemoData.MedicineRow m, int quantity) {
        if (DemoData.onlyExpiredLeft(m.id)) {
            Dialogs.error(this, "ExpiredMedicineException:\nAll remaining stock of " + m.brand + " is expired and cannot be sold.");
            return false;
        }
        int stock = DemoData.availableStock(m.id);
        if (quantity > stock) {
            Dialogs.error(this, "InsufficientStockException:\nOnly " + stock + " of " + m.brand + " available.");
            return false;
        }
        return true;
    }

    /** Prescription-only medicines: the bill may not hold more than the prescription says. */
    private boolean rxAllows(DemoData.MedicineRow m, int quantity) {
        if (!m.rxOnly) return true;
        int prescribed = rxNeeds(loadedRx).getOrDefault(m.id, 0);
        if (quantity <= prescribed) return true;
        String why = prescribed == 0
                ? m.brand + " is prescription-only and is not on a loaded VERIFIED prescription."
                : "The prescription allows only " + prescribed + " of " + m.brand + ".";
        if (session.isCashier()) {
            Dialogs.error(this, "UnauthorizedAccessException:\n" + why);
            return false;
        }
        // TEAM DECISION: the PDF table lets a pharmacist sell Rx items, the UML activity diagram does not.
        return Dialogs.confirm(this, why + "\nContinue as pharmacist?");
    }

    /** medicineId -> total quantity on the prescription (the same medicine can be on two lines). */
    private static Map<Integer, Integer> rxNeeds(DemoData.RxRow rx) {
        Map<Integer, Integer> need = new LinkedHashMap<>();
        if (rx != null) for (DemoData.RxItem i : rx.items) need.merge(i.medicineId, i.qty, Integer::sum);
        return need;
    }

    private void changeQty() {
        Object id = cartTable.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a cart line."); return; }
        DemoData.MedicineRow m = DemoData.medicine((Integer) id);
        String v = Dialogs.ask(this, "New quantity for " + m.brand + " (now " + cart.get(m.id) + "):");
        if (v == null) return;
        int n;
        try { n = Integer.parseInt(v.trim()); }
        catch (NumberFormatException ex) { Dialogs.error(this, "Quantity must be a whole number."); return; }
        if (n <= 0) { Dialogs.error(this, "Quantity must be greater than 0."); return; }
        if (!stockCovers(m, n) || (n > cart.get(m.id) && !rxAllows(m, n))) return;
        cart.put(m.id, n);
        reloadCart();
    }

    private void removeLine() {
        Object id = cartTable.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a cart line."); return; }
        cart.remove(id);
        reloadCart();
    }

    private void reloadCart() {
        cartTable.clear();
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            DemoData.MedicineRow m = DemoData.medicine(e.getKey());
            cartTable.addRow(m.id, m.brand + " " + m.strength, e.getValue(),
                    String.format("%.2f", m.price), String.format("%.2f", m.price * e.getValue()));
        }
        updateTotals();
    }

    private double subtotal() {
        double s = 0;
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) s += DemoData.medicine(e.getKey()).price * e.getValue();
        return s;
    }

    private double discount() {
        try { return Money.parse(discountField.getText()); }
        catch (NumberFormatException ex) { return 0; }
    }

    private void updateTotals() {
        double sub = subtotal();
        double d = Math.min(discount(), sub);
        subtotalLabel.setText(String.format("%.2f", sub));
        totalLabel.setText(String.format("%.2f", sub - d));
    }

    /** A bill with a prescription belongs to the patient on it. */
    private boolean customerLocked() {
        if (loadedRx == null) return false;
        Dialogs.warn(this, "This bill is for prescription #" + loadedRx.id + " of "
                + DemoData.customer(loadedRx.customerId).name + ".\nClear the prescription first to change the customer.");
        return true;
    }

    private void pickCustomer() {
        if (customerLocked()) return;
        String q = Dialogs.ask(this, "Customer phone number or name:");
        if (q == null || q.trim().isEmpty()) return;
        String key = q.trim().toLowerCase();
        // SERVICE: customerService.search(q)
        java.util.List<DemoData.CustomerRow> found = new java.util.ArrayList<>();
        for (DemoData.CustomerRow c : DemoData.CUSTOMERS)
            if (c.active && (c.phone.contains(key) || c.name.toLowerCase().contains(key))) found.add(c);
        if (found.size() == 1) { setCustomer(found.get(0)); return; }
        if (found.size() > 1) {
            DefaultListModel<String> names = new DefaultListModel<>();
            for (DemoData.CustomerRow c : found) names.addElement(c.name + "  (" + c.phone + ")");
            JList<String> list = new JList<>(names);
            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            list.setSelectedIndex(0);
            list.setFixedCellHeight(28);
            JScrollPane sp = new JScrollPane(list);
            sp.setPreferredSize(new Dimension(360, 180));
            if (Dialogs.form(this, "Choose customer", sp) && list.getSelectedIndex() >= 0)
                setCustomer(found.get(list.getSelectedIndex()));
            return;
        }
        if (Dialogs.confirm(this, "No customer found. Register a new customer?")) {
            DemoData.CustomerRow c = CustomerPanel.openForm(this, session, null);
            if (c != null) setCustomer(c);
        }
    }

    private void setCustomer(DemoData.CustomerRow c) {
        customer = c;
        customerLabel.setText(c == null ? "Walk-in customer" : c.name);
        customerLabel.setToolTipText(c == null ? null : c.name + "  (" + c.phone + ")");
    }

    private void setPrescription(DemoData.RxRow rx) {
        loadedRx = rx;
        rxLabel.setText(rx == null ? "No prescription loaded" : "Rx #" + rx.id + " (VERIFIED)");
        rxLabel.setToolTipText(rx == null ? null : rx.doctor);
        rxLabel.setForeground(rx == null ? Theme.TEXT_MUTED : Theme.ACCENT);
    }

    /** Takes the prescription off the bill, together with the medicines that need it. */
    private void removePrescription() {
        if (loadedRx == null) { Dialogs.info(this, "No prescription is loaded."); return; }
        if (!Dialogs.confirm(this, "Remove prescription #" + loadedRx.id + " and its prescription-only items from this bill?")) return;
        cart.keySet().removeIf(id -> DemoData.medicine(id).rxOnly);
        setPrescription(null);
        setCustomer(null);
        reloadCart();
    }

    private void loadPrescription() {
        DemoData.RxRow rx = LoadPrescriptionDialog.choose(this);
        if (rx == null) return;
        for (HeldBill h : held)
            if (h.rx == rx) {
                Dialogs.error(this, "Prescription #" + rx.id + " is already on a held bill. Use Recall (F7).");
                return;
            }
        if (!cart.isEmpty() && !Dialogs.confirm(this, "Replace the current cart with this prescription?")) return;
        cart.clear();
        setPrescription(rx);
        setCustomer(DemoData.customer(rx.customerId));
        StringBuilder skipped = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : rxNeeds(rx).entrySet()) {
            if (DemoData.availableStock(e.getKey()) < e.getValue()) skipped.append("\n - ").append(DemoData.medicine(e.getKey()).brand);
            else cart.put(e.getKey(), e.getValue());
        }
        reloadCart();
        if (skipped.length() > 0) Dialogs.warn(this, "Not enough stock for:" + skipped);
    }

    private void completeSale() {
        if (saving) return;
        if (cart.isEmpty()) { Dialogs.warn(this, "The cart is empty."); return; }
        double d;
        try { d = Money.parse(discountField.getText()); }
        catch (NumberFormatException ex) { Dialogs.error(this, "Discount must be an amount like 50 or 50.00."); return; }
        if (d > subtotal()) { Dialogs.error(this, "Discount must be between 0 and the subtotal."); return; }
        // stock can change while a bill is open or held
        for (Map.Entry<Integer, Integer> e : cart.entrySet())
            if (!stockCovers(DemoData.medicine(e.getKey()), e.getValue())) return;

        // The prescription is used only if something on it is really being sold
        boolean usesRx = false;
        StringBuilder missing = new StringBuilder();
        for (Map.Entry<Integer, Integer> e : rxNeeds(loadedRx).entrySet()) {
            int inCart = cart.getOrDefault(e.getKey(), 0);
            if (inCart > 0) usesRx = true;
            if (inCart < e.getValue()) missing.append(String.format("%n - %s: %d of %d",
                    DemoData.medicine(e.getKey()).brand, inCart, e.getValue()));
        }
        if (usesRx && missing.length() > 0 && !Dialogs.confirm(this, "Not everything on prescription #" + loadedRx.id
                + " is on this bill:" + missing + "\n\nIt will become DISPENSED and cannot be used again. Continue?")) return;
        if (!Dialogs.confirm(this, String.format("Complete sale of Rs. %.2f by %s?", subtotal() - d, payment.getSelectedItem())))
            return;

        // SERVICE: Sale sale = saleService.completeSale(session user, customer, prescription, cart, discount, payment);
        //   -> one JDBC transaction, FEFO batch deduction, prescription DISPENSED, receipt .txt, audit log
        //   Runs on a SwingWorker (Async) so the till never freezes while the database works.
        //   The service must repeat every check above; the UI checks are only for fast feedback.
        final Integer custId = customer == null ? null : customer.id;
        final Integer rxId = usesRx ? (Integer) loadedRx.id : null;
        final Map<Integer, Integer> lines = new LinkedHashMap<>(cart);
        final String pay = (String) payment.getSelectedItem();
        saving = true;
        Async.run(this,
                () -> DemoData.completeSale(session.getUserId(), custId, rxId, lines, d, pay),
                sale -> { clearBill(); ReceiptDialog.show(this, sale); },
                () -> saving = false);
    }

    /** Barcode scanners type the code and press Enter, so this works with a USB scanner too. */
    private void scan() {
        String code = scanField.getText().trim();
        if (code.isEmpty()) return;
        // SERVICE: medicineService.findByCode(code)   (barcode = medicine_code)
        DemoData.MedicineRow found = null;
        for (DemoData.MedicineRow m : DemoData.MEDICINES)
            if (m.active && m.code.equalsIgnoreCase(code)) found = m;
        if (found == null) {
            Dialogs.error(this, "No active medicine with code '" + code + "'.");
        } else {
            if (addLine(found.id, (Integer) qty.getValue())) qty.setValue(1);
        }
        scanField.setText("");
        scanField.requestFocusInWindow();
    }

    private void holdBill() {
        if (cart.isEmpty()) { Dialogs.warn(this, "The cart is empty - nothing to hold."); return; }
        held.add(new HeldBill(cart, customer, loadedRx, discountField.getText()));
        clearBill();
        updateRecall();
    }

    private void recallBill() {
        if (held.isEmpty()) { Dialogs.info(this, "There are no held bills."); return; }
        JList<HeldBill> list = new JList<>(held.toArray(new HeldBill[0]));
        list.setSelectedIndex(0);
        list.setFont(Theme.BODY);
        list.setFixedCellHeight(30);
        JScrollPane sp = new JScrollPane(list);
        sp.setPreferredSize(new Dimension(460, 160));
        if (!Dialogs.form(this, "Recall held bill", sp) || list.getSelectedValue() == null) return;
        if (!cart.isEmpty() && !Dialogs.confirm(this, "The current cart will be held so you can recall the other bill. Continue?")) return;
        HeldBill pick = list.getSelectedValue();
        if (!cart.isEmpty()) held.add(new HeldBill(cart, customer, loadedRx, discountField.getText()));
        held.remove(pick);
        cart.clear();
        cart.putAll(pick.cart);
        setCustomer(pick.customer);
        setPrescription(pick.rx);
        discountField.setText(pick.discount);
        recheckRecalledBill();
        reloadCart();
        updateRecall();
    }

    /** Stock may have been sold, or the prescription used, while the bill was on hold. */
    private void recheckRecalledBill() {
        StringBuilder changed = new StringBuilder();
        if (loadedRx != null && !"VERIFIED".equals(loadedRx.status)) {
            changed.append("\n - prescription #").append(loadedRx.id).append(" is now ").append(loadedRx.status);
            cart.keySet().removeIf(id -> DemoData.medicine(id).rxOnly);
            setPrescription(null);
        }
        for (Integer id : new java.util.ArrayList<>(cart.keySet())) {
            int stock = DemoData.availableStock(id), want = cart.get(id);
            if (stock >= want) continue;
            changed.append("\n - ").append(DemoData.medicine(id).brand).append(": ").append(want).append(" -> ").append(stock);
            if (stock == 0) cart.remove(id); else cart.put(id, stock);
        }
        if (changed.length() > 0) Dialogs.warn(this, "This bill was changed because:" + changed);
    }

    private void updateRecall() {
        recallBtn.setText("Recall (" + held.size() + ")");
    }

    private void clearBill() {
        cart.clear();
        setPrescription(null);
        setCustomer(null);
        discountField.setText("0.00");
        payment.setSelectedIndex(0);
        reloadCart();
        refresh();
    }
}
