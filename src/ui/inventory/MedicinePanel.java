package ui.inventory;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * Category & Medicine Catalogue with Search & Filter bar (PDF 3.2, 3.3).
 * Admin: add / edit / deactivate.   Pharmacist & Cashier: view only.
 * Owner: FE Dev 2.
 */
public class MedicinePanel extends BasePanel {

    private final StyledTable medTable = new StyledTable(new String[]{"ID", "Code", "Brand name", "Generic name",
            "Category", "Form", "Strength", "Price (Rs.)", "Stock", "Reorder", "Rx only", "Status"});
    private final StyledTable catTable = new StyledTable(new String[]{"ID", "Category", "Description", "Medicines", "Status"});

    private final JTextField search = searchField("Name, generic name or code...");
    private final JComboBox<Object> categoryFilter = new JComboBox<>();
    private final JCheckBox rxOnly = new JCheckBox("Prescription-only");

    public MedicinePanel(UiSession s) {
        super(s, "Medicine Catalogue", s.isAdmin()
                ? "Manage medicines and categories" : "View only - search medicines and check stock");

        RoundedButton find = RoundedButton.neutral("Search");
        rxOnly.setOpaque(false);
        categoryFilter.setPreferredSize(new Dimension(170, 32));
        toolbar().add(search);
        toolbar().add(categoryFilter);
        toolbar().add(rxOnly);
        toolbar().add(find);
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> loadMedicines());
        liveSearch(search, this::loadMedicines);
        categoryFilter.addActionListener(e -> loadMedicines());
        rxOnly.addActionListener(e -> loadMedicines());

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BODY_BOLD);
        tabs.addTab("Medicines", medicineTab());
        tabs.addTab("Categories", categoryTab());
        setContent(tabs);
    }

    private JPanel medicineTab() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(Theme.padding(8));
        p.add(medTable.inScroll(), BorderLayout.CENTER);
        if (session.isAdmin()) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            RoundedButton add = RoundedButton.success("+ Add Medicine");
            RoundedButton edit = RoundedButton.primary("Edit");
            RoundedButton toggle = RoundedButton.danger("Activate / Deactivate");
            btns.add(add); btns.add(edit); btns.add(toggle);
            add.addActionListener(e -> medicineForm(null));
            medTable.onDoubleClick(() -> { DemoData.MedicineRow m = selectedMedicine(); if (m != null) medicineForm(m); });
            shortcut("ctrl N", () -> medicineForm(null));
            edit.addActionListener(e -> { DemoData.MedicineRow m = selectedMedicine(); if (m != null) medicineForm(m); });
            toggle.addActionListener(e -> {
                DemoData.MedicineRow m = selectedMedicine();
                if (m == null || !Dialogs.confirm(this, (m.active ? "Deactivate " : "Activate ") + m.brand + "?")) return;
                // SERVICE: medicineService.setActive(m.id, !m.active)
                m.active = !m.active;
                loadMedicines();
            });
            p.add(btns, BorderLayout.SOUTH);
        }
        return p;
    }

    private JPanel categoryTab() {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(Theme.padding(8));
        p.add(catTable.inScroll(), BorderLayout.CENTER);
        if (session.isAdmin()) {
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            btns.setOpaque(false);
            RoundedButton add = RoundedButton.success("+ Add Category");
            RoundedButton edit = RoundedButton.primary("Edit");
            RoundedButton toggle = RoundedButton.danger("Activate / Deactivate");
            btns.add(add); btns.add(edit); btns.add(toggle);
            add.addActionListener(e -> categoryForm(null));
            edit.addActionListener(e -> { DemoData.CategoryRow c = selectedCategory(); if (c != null) categoryForm(c); });
            toggle.addActionListener(e -> {
                DemoData.CategoryRow c = selectedCategory();
                if (c == null || !Dialogs.confirm(this, (c.active ? "Deactivate " : "Activate ") + c.name + "?")) return;
                // SERVICE: categoryService.setActive(c.id, !c.active)
                c.active = !c.active;
                refresh();
            });
            p.add(btns, BorderLayout.SOUTH);
        }
        return p;
    }

    @Override
    public void refresh() {
        Object sel = categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All categories");
        // SERVICE: categoryService.findActive()
        for (DemoData.CategoryRow c : DemoData.CATEGORIES) if (c.active) categoryFilter.addItem(new CategoryItem(c));
        if (sel != null) categoryFilter.setSelectedItem(sel);
        loadMedicines();
        loadCategories();
    }

    private void loadMedicines() {
        medTable.clear();
        String q = search.getText().trim().toLowerCase();
        Object cat = categoryFilter.getSelectedItem();
        // SERVICE: medicineService.searchMedicine(q, categoryId, rxOnly)   (overloaded searchMedicine)
        for (DemoData.MedicineRow m : DemoData.MEDICINES) {
            if (!q.isEmpty() && !m.brand.toLowerCase().contains(q) && !m.generic.toLowerCase().contains(q)
                    && !m.code.toLowerCase().contains(q)) continue;
            if (cat instanceof CategoryItem && ((CategoryItem) cat).row.id != m.categoryId) continue;
            if (rxOnly.isSelected() && !m.rxOnly) continue;
            if (!session.isAdmin() && !m.active) continue;
            int stock = DemoData.availableStock(m.id);
            DemoData.CategoryRow c = DemoData.category(m.categoryId);
            String status = !m.active ? "INACTIVE" : stock <= m.reorderLevel ? "LOW STOCK" : "ACTIVE";
            medTable.addRow(m.id, m.code, m.brand, m.generic, c == null ? "-" : c.name, m.form, m.strength,
                    String.format("%.2f", m.price), stock, m.reorderLevel, m.rxOnly ? "YES" : "No", status);
        }
    }

    private void loadCategories() {
        catTable.clear();
        for (DemoData.CategoryRow c : DemoData.CATEGORIES) {
            int n = 0;
            for (DemoData.MedicineRow m : DemoData.MEDICINES) if (m.categoryId == c.id) n++;
            catTable.addRow(c.id, c.name, c.description, n, c.active ? "ACTIVE" : "INACTIVE");
        }
    }

    private DemoData.MedicineRow selectedMedicine() {
        Object id = medTable.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a medicine first."); return null; }
        return DemoData.medicine((Integer) id);
    }

    private DemoData.CategoryRow selectedCategory() {
        Object id = catTable.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a category first."); return null; }
        return DemoData.category((Integer) id);
    }

    private void medicineForm(DemoData.MedicineRow m) {
        JTextField code = new JTextField(m == null ? "" : m.code);
        JTextField brand = new JTextField(m == null ? "" : m.brand);
        JTextField generic = new JTextField(m == null ? "" : m.generic);
        JComboBox<CategoryItem> cat = new JComboBox<>();
        for (DemoData.CategoryRow c : DemoData.CATEGORIES)
            // keep the medicine's own category in the list even if it was deactivated
            if (c.active || (m != null && c.id == m.categoryId)) {
            CategoryItem it = new CategoryItem(c);
            cat.addItem(it);
            if (m != null && c.id == m.categoryId) cat.setSelectedItem(it);
        }
        JComboBox<String> form = new JComboBox<>(new String[]{"Tablet", "Capsule", "Syrup", "Injection", "Cream", "Drops", "Inhaler"});
        form.setEditable(true);
        if (m != null) form.setSelectedItem(m.form);
        JTextField strength = new JTextField(m == null ? "" : m.strength);
        JTextField mfr = new JTextField(m == null ? "" : m.manufacturer);
        JTextField price = new JTextField(m == null ? "" : String.valueOf(m.price));
        JTextField reorder = new JTextField(m == null ? "" : String.valueOf(m.reorderLevel));
        JCheckBox rx = new JCheckBox("Requires prescription", m != null && m.rxOnly);
        rx.setOpaque(false);

        TypeDetails details = new TypeDetails(m);
        details.showFor(String.valueOf(form.getSelectedItem()));
        form.addActionListener(e -> details.showFor(String.valueOf(form.getSelectedItem())));

        JPanel f = new FormBuilder()
                .add("Medicine code *", code).add("Brand name *", brand).add("Generic name", generic)
                .add("Category *", cat).add("Form *", form).add("Strength", strength)
                .add("Manufacturer", mfr).add("Unit price (Rs.) *", price).add("Reorder level *", reorder)
                .add("", rx)
                .addWide(details)
                .addWide(FormBuilder.hint("Code must be unique. Price > 0. Reorder level is a whole number."))
                .build();
        while (Dialogs.form(this, m == null ? "Add medicine" : "Edit medicine", f)) {

        try {
            if (code.getText().trim().isEmpty() || brand.getText().trim().isEmpty() || cat.getSelectedItem() == null)
                throw new IllegalArgumentException("Code, brand name and category are required.");
            double p = Money.parse(price.getText());
            int r = Integer.parseInt(reorder.getText().trim());
            if (p <= 0) throw new IllegalArgumentException("Unit price must be greater than 0.");
            if (r < 0) throw new IllegalArgumentException("Reorder level cannot be negative.");
            details.check();
            for (DemoData.MedicineRow o : DemoData.MEDICINES)
                if (o != m && o.code.equalsIgnoreCase(code.getText().trim()))
                    throw new IllegalArgumentException("DuplicateRecordException: medicine code already exists.");

            // SERVICE: medicineService.addMedicine(...) / updateMedicine(...)
            DemoData.MedicineRow row = m;
            if (row == null) { row = new DemoData.MedicineRow(); row.id = DemoData.nextId(); DemoData.MEDICINES.add(row); }
            row.code = code.getText().trim(); row.brand = brand.getText().trim(); row.generic = generic.getText().trim();
            row.categoryId = ((CategoryItem) cat.getSelectedItem()).row.id; row.form = String.valueOf(form.getSelectedItem());
            row.strength = strength.getText().trim(); row.manufacturer = mfr.getText().trim();
            row.price = p; row.reorderLevel = r; row.rxOnly = rx.isSelected();
            details.saveTo(row);
            DemoData.log(session.getUserId(), m == null ? "MEDICINE_ADDED" : "MEDICINE_UPDATED", row.code + " " + row.brand);
            refresh();
            Dialogs.success(this, "Medicine saved.");
            return;
        } catch (NumberFormatException ex) {
            Dialogs.error(this, "InvalidInputException: price must be an amount like 18.50 and reorder level a whole number.");
        } catch (IllegalArgumentException ex) {
            Dialogs.error(this, ex.getMessage());
        }
        }
    }

    private void categoryForm(DemoData.CategoryRow c) {
        JTextField name = new JTextField(c == null ? "" : c.name);
        JTextField desc = new JTextField(c == null ? "" : c.description);
        JPanel f = new FormBuilder().add("Category name *", name).add("Description", desc).build();
        while (Dialogs.form(this, c == null ? "Add category" : "Edit category", f)) {
        String n = name.getText().trim();
        if (n.isEmpty()) { Dialogs.error(this, "Category name is required."); continue; }
        boolean duplicate = false;
        for (DemoData.CategoryRow o : DemoData.CATEGORIES) if (o != c && o.name.equalsIgnoreCase(n)) duplicate = true;
        if (duplicate) { Dialogs.error(this, "Category already exists."); continue; }
        // SERVICE: categoryService.add(...) / update(...)
        if (c == null) DemoData.CATEGORIES.add(new DemoData.CategoryRow(DemoData.nextId(), n, desc.getText().trim()));
        else { c.name = n; c.description = desc.getText().trim(); }
        refresh();
        Dialogs.success(this, "Category saved.");
        return;
        }
    }

    /** Extra fields of the Tablet / Syrup / Injection subclasses in the class diagram. */
    static class TypeDetails extends JPanel {
        private static final long serialVersionUID = 1L;
        private final java.util.Map<String, JTextField> tablet = new java.util.LinkedHashMap<>();
        private final java.util.Map<String, JTextField> syrup = new java.util.LinkedHashMap<>();
        private final java.util.Map<String, JTextField> injection = new java.util.LinkedHashMap<>();
        private final CardLayout cards = new CardLayout();
        private String current = "Other";

        TypeDetails(DemoData.MedicineRow m) {
            setLayout(cards);
            setOpaque(false);
            add(page(m, tablet, "mgPerTablet", "Mg per tablet", "coatingType", "Coating type"), "Tablet");
            add(page(m, syrup, "volumeMl", "Volume (ml)", "concentration", "Concentration"), "Syrup");
            add(page(m, injection, "dosageMl", "Dosage (ml)", "route", "Route (IV / IM / SC)"), "Injection");
            add(FormBuilder.hint("No extra details for this form."), "Other");
        }

        private static JPanel page(DemoData.MedicineRow m, java.util.Map<String, JTextField> map,
                                   String k1, String label1, String k2, String label2) {
            for (String k : new String[]{k1, k2})
                map.put(k, new JTextField(m == null ? "" : m.typeDetails.getOrDefault(k, "")));
            return new FormBuilder().add(label1, map.get(k1)).add(label2, map.get(k2)).build();
        }

        private java.util.Map<String, JTextField> fields() {
            switch (current) {
                case "Tablet": return tablet;
                case "Syrup": return syrup;
                case "Injection": return injection;
                default: return java.util.Collections.emptyMap();
            }
        }

        void showFor(String form) {
            current = java.util.Arrays.asList("Tablet", "Syrup", "Injection").contains(form) ? form : "Other";
            cards.show(this, current);
        }

        /** mgPerTablet and volumeMl are int, dosageMl is double in the class diagram. */
        void check() {
            for (java.util.Map.Entry<String, JTextField> e : fields().entrySet()) {
                String v = e.getValue().getText().trim(), k = e.getKey();
                if (v.isEmpty()) continue;
                if ((k.equals("mgPerTablet") || k.equals("volumeMl")) && !v.matches("[1-9]\\d{0,5}"))
                    throw new IllegalArgumentException("InvalidInputException: " + k + " must be a whole number greater than 0.");
                if (k.equals("dosageMl") && !v.matches("\\d{1,5}(\\.\\d{1,2})?"))
                    throw new IllegalArgumentException("InvalidInputException: dosageMl must be a number.");
            }
        }

        void saveTo(DemoData.MedicineRow row) {
            row.typeDetails.clear();
            for (java.util.Map.Entry<String, JTextField> e : fields().entrySet())
                if (!e.getValue().getText().trim().isEmpty()) row.typeDetails.put(e.getKey(), e.getValue().getText().trim());
        }
    }

    /** Wrapper so a JComboBox shows the category name. */
    static class CategoryItem {
        final DemoData.CategoryRow row;
        CategoryItem(DemoData.CategoryRow r) { row = r; }
        @Override public String toString() { return row.active ? row.name : row.name + " (inactive)"; }
        @Override public boolean equals(Object o) { return o instanceof CategoryItem && ((CategoryItem) o).row.id == row.id; }
        @Override public int hashCode() { return row.id; }
    }
}
