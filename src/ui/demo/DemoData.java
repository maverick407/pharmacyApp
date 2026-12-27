package ui.demo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * ================================ DEMO ONLY ================================
 * In-memory sample data so the Swing UI can be run and shown BEFORE the
 * back-end (model / dao / service) branches are merged.
 *
 * Every screen marks the exact place where a DemoData call must be swapped for
 * the real service call with a comment that starts with "// SERVICE:".
 * When the back-end is ready, delete this package.
 * ===========================================================================
 */
public final class DemoData {

    private DemoData() { }

    // ------------------------------------------------------------------ rows
    // Same names as the back-end exceptions (BE Dev 1, 3). Delete with this package.
    public static class InsufficientStockException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public InsufficientStockException(String m) { super(m); }
    }
    public static class UnauthorizedAccessException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public UnauthorizedAccessException(String m) { super(m); }
    }

    /** Shown on the login screen in demo mode only; disappears with this package. */
    public static final String LOGIN_HINT = "Demo: admin/admin123, pharma/pharma123, cashier/cashier123";

    /** Demo stand-in for BE Dev 1's SHA-256 utility. */
    public static String hash(String text) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x));
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static class UserRow {
        public int id; public String fullName, username, passwordHash, role, email, phone;
        public boolean active = true; public LocalDateTime lastLogin;
        public UserRow(int id, String n, String u, String p, String r, String e, String ph) {
            this.id = id; fullName = n; username = u; passwordHash = hash(p); role = r; email = e; phone = ph;
        }
    }
    public static class CategoryRow {
        public int id; public String name, description; public boolean active = true;
        public CategoryRow(int id, String n, String d) { this.id = id; name = n; description = d; }
    }
    public static class MedicineRow {
        public int id, categoryId, reorderLevel; public String code, brand, generic, form, strength, manufacturer;
        public double price; public boolean rxOnly, active = true;
        /** Fields of the Tablet / Syrup / Injection subclass, e.g. coatingType. */
        public final Map<String, String> typeDetails = new LinkedHashMap<>();
    }
    public static class SupplierRow {
        public int id; public String name, contact, phone, email, address; public boolean active = true;
        public SupplierRow(int id, String n, String c, String p, String e, String a) {
            this.id = id; name = n; contact = c; phone = p; email = e; address = a;
        }
    }
    public static class PoItem { public int medicineId, qty; public double unitCost;
        public PoItem(int m, int q, double c) { medicineId = m; qty = q; unitCost = c; } }
    public static class PoRow {
        public int id, supplierId, createdBy; public LocalDate orderDate, expectedDate;
        public String status = "PENDING"; public List<PoItem> items = new ArrayList<>();
        public double total() { double t = 0; for (PoItem i : items) t += i.qty * i.unitCost; return t; }
    }
    public static class BatchRow {
        public int id, medicineId, supplierId, qtyReceived, qtyRemaining; public String batchNo, status = "ACTIVE";
        public LocalDate expiry, received; public double cost;
    }
    public static class CustomerRow {
        public int id; public String name, phone, address; public LocalDate dob, registered; public boolean active = true;
    }
    public static class RxItem { public int medicineId, qty; public String dosage;
        public RxItem(int m, int q, String d) { medicineId = m; qty = q; dosage = d; } }
    public static class RxRow {
        public int id, customerId, registeredBy; public Integer verifiedBy; public String doctor, doctorRegNo,
                status = "PENDING", rejectionReason; public LocalDate date; public List<RxItem> items = new ArrayList<>();
    }
    public static class SaleItem { public int id, medicineId, batchId, qty; public double price;
        public double lineTotal() { return qty * price; } }
    public static class SaleRow {
        public int id, cashierId; public Integer customerId, rxId; public LocalDateTime time;
        public double subtotal, discount, total; public String payment, status = "COMPLETED";
        public List<SaleItem> items = new ArrayList<>();
    }
    public static class ReturnRow {
        public int id, saleId, saleItemId, qty, requestedBy; public Integer approvedBy; public String reason,
                status = "PENDING"; public LocalDate date; public double refund; public boolean restocked;
    }
    public static class AuditRow {
        public int id, userId; public String action, details; public LocalDateTime time;
    }

    // ---------------------------------------------------------------- tables
    public static final List<UserRow> USERS = new ArrayList<>();
    public static final List<CategoryRow> CATEGORIES = new ArrayList<>();
    public static final List<MedicineRow> MEDICINES = new ArrayList<>();
    public static final List<SupplierRow> SUPPLIERS = new ArrayList<>();
    public static final List<PoRow> POS = new ArrayList<>();
    public static final List<BatchRow> BATCHES = new ArrayList<>();
    public static final List<CustomerRow> CUSTOMERS = new ArrayList<>();
    public static final List<RxRow> PRESCRIPTIONS = new ArrayList<>();
    public static final List<SaleRow> SALES = new ArrayList<>();
    public static final List<ReturnRow> RETURNS = new ArrayList<>();
    public static final List<AuditRow> AUDIT = new ArrayList<>();

    private static int seq = 1000;
    public static int nextId() { return ++seq; }

    static {
        USERS.add(new UserRow(1, "Ruvindu Hapuarachchi", "admin", "admin123", "ADMIN", "ruvindu@pharmacy.lk", "0771234567"));
        USERS.add(new UserRow(2, "Aaysha Nawas", "pharma", "pharma123", "PHARMACIST", "aaysha@pharmacy.lk", "0712345678"));
        USERS.add(new UserRow(3, "Sandila Kulathunga", "cashier", "cashier123", "CASHIER", "sandila@pharmacy.lk", "0759876543"));

        CATEGORIES.add(new CategoryRow(1, "Antibiotics", "Bacterial infection treatment"));
        CATEGORIES.add(new CategoryRow(2, "Painkillers", "Pain and fever relief"));
        CATEGORIES.add(new CategoryRow(3, "Vitamins", "Supplements"));
        CATEGORIES.add(new CategoryRow(4, "Syrups", "Liquid oral medicines"));

        med(1, "MED-001", "Panadol", "Paracetamol", 2, "Tablet", "500mg", "GSK", 5.00, 100, false);
        med(2, "MED-002", "Amoxil", "Amoxicillin", 1, "Capsule", "250mg", "GSK", 18.50, 50, true);
        med(3, "MED-003", "Brufen", "Ibuprofen", 2, "Tablet", "400mg", "Abbott", 9.00, 60, false);
        med(4, "MED-004", "Vitamin C", "Ascorbic Acid", 3, "Tablet", "1000mg", "Bayer", 12.00, 40, false);
        med(5, "MED-005", "Piriton", "Chlorphenamine", 4, "Syrup", "2mg/5ml", "GSK", 320.00, 10, false);
        med(6, "MED-006", "Augmentin", "Co-amoxiclav", 1, "Tablet", "625mg", "GSK", 95.00, 30, true);

        SUPPLIERS.add(new SupplierRow(1, "Hemas Pharmaceuticals", "Ruwan", "0112345678", "orders@hemas.lk", "Colombo 02"));
        SUPPLIERS.add(new SupplierRow(2, "State Pharmaceuticals Corp", "Dilani", "0113456789", "spc@spc.lk", "Colombo 10"));

        LocalDate t = LocalDate.now();
        batch(1, 1, "PN-2401", t.plusMonths(14), 500, 420, 3.10);
        batch(1, 2, "PN-2399", t.plusDays(25), 200, 35, 3.00);
        batch(2, 1, "AM-1180", t.plusMonths(8), 300, 40, 12.00);
        batch(3, 2, "BR-5521", t.plusMonths(10), 300, 210, 6.00);
        batch(4, 1, "VC-0907", t.plusDays(45), 200, 120, 7.50);
        batch(5, 2, "PI-3310", t.minusDays(5), 50, 8, 240.00);
        batch(6, 1, "AU-7712", t.plusMonths(5), 100, 22, 70.00);

        PoRow po = new PoRow(); po.id = 501; po.supplierId = 1; po.createdBy = 2;
        po.orderDate = t.minusDays(3); po.expectedDate = t.plusDays(2);
        po.items.add(new PoItem(2, 200, 12.0)); po.items.add(new PoItem(6, 100, 70.0));
        POS.add(po);
        PoRow po2 = new PoRow(); po2.id = 500; po2.supplierId = 2; po2.createdBy = 2; po2.status = "RECEIVED";
        po2.orderDate = t.minusDays(20); po2.expectedDate = t.minusDays(15);
        po2.items.add(new PoItem(3, 300, 6.0));
        POS.add(po2);

        CustomerRow c1 = new CustomerRow(); c1.id = 1; c1.name = "Supesa Hewawasam"; c1.phone = "0771112233";
        c1.address = "Kandy"; c1.dob = LocalDate.of(1985, 4, 12); c1.registered = t.minusMonths(6);
        CustomerRow c2 = new CustomerRow(); c2.id = 2; c2.name = "Princy K Perera"; c2.phone = "0714445566";
        c2.address = "Gampaha"; c2.dob = LocalDate.of(1992, 9, 3); c2.registered = t.minusMonths(2);
        CustomerRow c3 = new CustomerRow(); c3.id = 3; c3.name = "Sadew Anjalo"; c3.phone = "0758889900";
        c3.address = "Negombo"; c3.dob = LocalDate.of(2001, 7, 21); c3.registered = t.minusWeeks(3);
        CUSTOMERS.add(c1); CUSTOMERS.add(c2); CUSTOMERS.add(c3);

        RxRow r1 = new RxRow(); r1.id = 301; r1.customerId = 1; r1.doctor = "Dr. P. Wijesinghe"; r1.doctorRegNo = "SLMC-12345";
        r1.date = t.minusDays(1); r1.registeredBy = 3; r1.status = "VERIFIED"; r1.verifiedBy = 2;
        r1.items.add(new RxItem(2, 21, "1 capsule 3 times a day")); r1.items.add(new RxItem(1, 10, "When needed"));
        RxRow r2 = new RxRow(); r2.id = 302; r2.customerId = 2; r2.doctor = "Dr. S. Gunawardena"; r2.doctorRegNo = "SLMC-67890";
        r2.date = t; r2.registeredBy = 3;
        r2.items.add(new RxItem(6, 14, "1 tablet twice a day"));
        PRESCRIPTIONS.add(r1); PRESCRIPTIONS.add(r2);

        SaleRow s = new SaleRow(); s.id = 9001; s.cashierId = 3; s.time = LocalDateTime.now().minusHours(2);
        s.payment = "CASH";
        SaleItem si = new SaleItem(); si.id = 1; si.medicineId = 1; si.batchId = BATCHES.get(1).id; si.qty = 20; si.price = 5.0;
        SaleItem si2 = new SaleItem(); si2.id = 2; si2.medicineId = 3; si2.batchId = BATCHES.get(3).id; si2.qty = 10; si2.price = 9.0;
        s.items.add(si); s.items.add(si2); s.subtotal = 190; s.total = 190;
        SALES.add(s);

        log(1, "LOGIN", "Administrator logged in");
        log(2, "PO_RECEIVED", "PO #500 received from State Pharmaceuticals Corp");
        log(3, "SALE_COMPLETED", "Sale #9001 total Rs. 190.00");
        log(0, "LOGIN_FAILED", "Wrong password for username 'cashier'");
    }

    private static void med(int id, String code, String brand, String gen, int cat, String form, String str,
                            String mfr, double price, int reorder, boolean rx) {
        MedicineRow m = new MedicineRow();
        m.id = id; m.code = code; m.brand = brand; m.generic = gen; m.categoryId = cat; m.form = form;
        m.strength = str; m.manufacturer = mfr; m.price = price; m.reorderLevel = reorder; m.rxOnly = rx;
        MEDICINES.add(m);
    }

    private static void batch(int med, int sup, String no, LocalDate exp, int rec, int rem, double cost) {
        BatchRow b = new BatchRow();
        b.id = nextId(); b.medicineId = med; b.supplierId = sup; b.batchNo = no; b.expiry = exp;
        b.qtyReceived = rec; b.qtyRemaining = rem; b.cost = cost; b.received = LocalDate.now().minusMonths(1);
        if (exp.isBefore(LocalDate.now())) b.status = "EXPIRED";
        BATCHES.add(b);
    }

    // --------------------------------------------------------------- lookups
    public static MedicineRow medicine(int id) {
        for (MedicineRow m : MEDICINES) if (m.id == id) return m;
        return null;
    }
    public static SupplierRow supplier(int id) {
        for (SupplierRow s : SUPPLIERS) if (s.id == id) return s;
        return null;
    }
    public static CustomerRow customer(Integer id) {
        if (id == null) return null;
        for (CustomerRow c : CUSTOMERS) if (c.id == id) return c;
        return null;
    }
    public static CategoryRow category(int id) {
        for (CategoryRow c : CATEGORIES) if (c.id == id) return c;
        return null;
    }
    public static UserRow user(Integer id) {
        if (id == null) return null;
        for (UserRow u : USERS) if (u.id == id) return u;
        return null;
    }
    public static RxRow prescription(int id) {
        for (RxRow r : PRESCRIPTIONS) if (r.id == id) return r;
        return null;
    }
    public static SaleRow sale(int id) {
        for (SaleRow s : SALES) if (s.id == id) return s;
        return null;
    }
    public static BatchRow batch(int id) {
        for (BatchRow b : BATCHES) if (b.id == id) return b;
        return null;
    }

    public static String userName(Integer id) {
        UserRow u = user(id);
        return u == null ? "-" : u.fullName;
    }

    /** Sum of remaining quantity in ACTIVE, non-expired batches. */
    public static int availableStock(int medicineId) {
        int sum = 0;
        for (BatchRow b : BATCHES)
            if (b.medicineId == medicineId && "ACTIVE".equals(b.status) && !b.expiry.isBefore(LocalDate.now()))
                sum += b.qtyRemaining;
        return sum;
    }

    /** True if stock is left only in expired batches. */
    public static boolean onlyExpiredLeft(int medicineId) {
        if (availableStock(medicineId) > 0) return false;
        for (BatchRow b : BATCHES)
            if (b.medicineId == medicineId && b.qtyRemaining > 0 && !"WRITTEN_OFF".equals(b.status)
                    && b.expiry.isBefore(LocalDate.now())) return true;
        return false;
    }

    public static void log(int userId, String action, String details) {
        AuditRow a = new AuditRow();
        a.id = AUDIT.size() + 1; a.userId = userId; a.action = action; a.details = details; a.time = LocalDateTime.now();
        AUDIT.add(0, a);
    }

    /** Demo version of SaleService.completeSale: FEFO batch deduction. */
    public static SaleRow completeSale(int cashierId, Integer customerId, Integer rxId,
                                       Map<Integer, Integer> cart, double discount, String payment) {
        // check everything first, so a refused sale changes nothing (like a rolled-back transaction)
        if (rxId != null && !"VERIFIED".equals(prescription(rxId).status))
            throw new UnauthorizedAccessException("Prescription #" + rxId + " is not VERIFIED (it may already be dispensed).");
        for (Map.Entry<Integer, Integer> e : cart.entrySet())
            if (e.getValue() > availableStock(e.getKey()))
                throw new InsufficientStockException("Only " + availableStock(e.getKey()) + " of "
                        + medicine(e.getKey()).brand + " available.");
        SaleRow s = new SaleRow();
        s.id = nextId(); s.cashierId = cashierId; s.customerId = customerId; s.rxId = rxId;
        s.time = LocalDateTime.now(); s.payment = payment;
        int itemId = 1;
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            MedicineRow m = medicine(e.getKey());
            int need = e.getValue();
            List<BatchRow> sorted = new ArrayList<>(BATCHES);
            sorted.sort(Comparator.comparing(b -> b.expiry));
            for (BatchRow b : sorted) {
                if (need == 0) break;
                if (b.medicineId != m.id || !"ACTIVE".equals(b.status) || b.expiry.isBefore(LocalDate.now())) continue;
                int take = Math.min(need, b.qtyRemaining);
                if (take == 0) continue;
                b.qtyRemaining -= take;
                if (b.qtyRemaining == 0) b.status = "DEPLETED";
                SaleItem si = new SaleItem();
                si.id = itemId++; si.medicineId = m.id; si.batchId = b.id; si.qty = take; si.price = m.price;
                s.items.add(si);
                s.subtotal += si.lineTotal();
                need -= take;
            }
        }
        s.discount = discount;
        s.total = s.subtotal - discount;
        SALES.add(0, s);
        if (rxId != null) prescription(rxId).status = "DISPENSED";
        log(cashierId, "SALE_COMPLETED", "Sale #" + s.id + " total Rs. " + String.format("%.2f", s.total));
        return s;
    }
}
