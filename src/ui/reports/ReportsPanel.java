package ui.reports;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

/**
 * Reports Dashboard with CSV / TXT export (PDF 5.7).
 * Admin: all reports. Pharmacist: stock + prescription reports. Cashier: own daily sales only.
 * Owner: FE Dev 2.
 */
public class ReportsPanel extends BasePanel {

    private static final String DAILY = "Daily sales", MONTHLY = "Monthly sales", BY_CASHIER = "Sales by cashier",
            MY_DAILY = "My daily sales", LOW = "Low stock", EXPIRY = "Expiring / expired stock",
            TOP = "Top-selling medicines", PO_SUP = "Purchase orders by supplier", RX_STATUS = "Prescriptions by status";

    private final JList<String> reportList;
    private final JTextField from = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 9);
    private final JTextField to = new JTextField(LocalDate.now().toString(), 9);
    private final JLabel title = new JLabel("Choose a report");
    private final JLabel summary = new JLabel(" ");
    private StyledTable table = new StyledTable(new String[]{" "});
    private final JPanel tableHolder = new JPanel(new BorderLayout());

    public ReportsPanel(UiSession s) {
        super(s, "Reports", s.isCashier() ? "Your own daily sales" : "Generate reports and export them to CSV or TXT");

        List<String> allowed = new ArrayList<>();
        if (s.isAdmin()) allowed.addAll(Arrays.asList(DAILY, MONTHLY, BY_CASHIER, TOP, LOW, EXPIRY, PO_SUP, RX_STATUS));
        else if (s.isPharmacist()) allowed.addAll(Arrays.asList(LOW, EXPIRY, RX_STATUS));
        else allowed.add(MY_DAILY);
        reportList = new JList<>(allowed.toArray(new String[0]));
        reportList.setFont(Theme.BODY_BOLD);
        reportList.setFixedCellHeight(36);
        reportList.setSelectionBackground(Theme.PRIMARY);
        reportList.setBorder(Theme.padding(6));
        reportList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) generate(); });

        RoundedButton run = RoundedButton.primary("Generate");
        RoundedButton csv = RoundedButton.success("Export CSV");
        RoundedButton txt = RoundedButton.neutral("Export TXT");
        if (!s.isCashier()) {            // the cashier report is always today
            toolbar().add(label("From"));
            toolbar().add(from);
            toolbar().add(label("To"));
            toolbar().add(to);
        }
        toolbar().add(run);
        toolbar().add(Box.createHorizontalStrut(20));
        toolbar().add(csv);
        toolbar().add(txt);
        run.addActionListener(e -> generate());
        csv.addActionListener(e -> export(true));
        txt.addActionListener(e -> export(false));

        reportList.setOpaque(false);
        reportList.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, f);
                c.setIcon(Icons.get("chart", 16, sel ? Color.WHITE : Theme.ICON));
                c.setIconTextGap(10);
                c.setOpaque(sel);
                c.setForeground(sel ? Color.WHITE : Theme.TEXT);
                c.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 6));
                return c;
            }
        });
        JPanel listScroll = inCard(Glass.clear(new JScrollPane(reportList)));
        listScroll.setPreferredSize(new Dimension(250, 0));

        JPanel right = card(new BorderLayout(0, 8));
        title.setFont(Theme.SUBTITLE);
        summary.setForeground(Theme.TEXT_MUTED);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(title, BorderLayout.WEST);
        head.add(summary, BorderLayout.EAST);
        right.add(head, BorderLayout.NORTH);
        tableHolder.setOpaque(false);
        right.add(tableHolder, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(listScroll, BorderLayout.WEST);
        body.add(right, BorderLayout.CENTER);
        setContentPlain(body);
        reportList.setSelectedIndex(0);
    }

    private void setTable(String... cols) {
        table = new StyledTable(cols);
        tableHolder.removeAll();
        tableHolder.add(table.inScroll());
        tableHolder.revalidate();
        tableHolder.repaint();
    }

    @Override
    public void refresh() { generate(); }

    private void generate() {
        String r = reportList.getSelectedValue();
        if (r == null) return;
        LocalDate f, t;
        try { f = LocalDate.parse(from.getText().trim()); t = LocalDate.parse(to.getText().trim()); }
        catch (DateTimeParseException ex) { Dialogs.error(this, "Dates must be yyyy-mm-dd."); return; }
        if (f.isAfter(t)) { Dialogs.error(this, "'From' date must not be after 'To' date."); return; }
        if (MY_DAILY.equals(r)) { f = LocalDate.now(); t = LocalDate.now(); }
        title.setText(r);
        summary.setText(" ");

        // SERVICE: every branch below becomes  reportService.<reportName>(from, to)
        //          which returns rows from the Reportable implementation (BE Dev 5).
        switch (r) {
            case DAILY: case MY_DAILY: {
                setTable("Date", "Bills", "Total (Rs.)");
                TreeMap<LocalDate, double[]> m = new TreeMap<>();
                for (DemoData.SaleRow s : sales(f, t)) {
                    if (MY_DAILY.equals(r) && s.cashierId != session.getUserId()) continue;
                    double[] v = m.computeIfAbsent(s.time.toLocalDate(), k -> new double[2]);
                    v[0]++; v[1] += s.total;
                }
                double sum = 0; int bills = 0;
                for (Map.Entry<LocalDate, double[]> e : m.entrySet()) {
                    table.addRow(e.getKey(), (int) e.getValue()[0], String.format("%.2f", e.getValue()[1]));
                    bills += (int) e.getValue()[0]; sum += e.getValue()[1];
                }
                summary.setText(String.format("%d bills  \u2022  Rs. %.2f", bills, sum));
                break;
            }
            case MONTHLY: {
                setTable("Month", "Bills", "Total (Rs.)");
                TreeMap<YearMonth, double[]> m = new TreeMap<>();
                for (DemoData.SaleRow s : sales(f, t)) {
                    double[] v = m.computeIfAbsent(YearMonth.from(s.time), k -> new double[2]);
                    v[0]++; v[1] += s.total;
                }
                for (Map.Entry<YearMonth, double[]> e : m.entrySet())
                    table.addRow(e.getKey(), (int) e.getValue()[0], String.format("%.2f", e.getValue()[1]));
                break;
            }
            case BY_CASHIER: {
                setTable("Cashier", "Bills", "Total (Rs.)");
                Map<Integer, double[]> m = new LinkedHashMap<>();
                for (DemoData.SaleRow s : sales(f, t)) {
                    double[] v = m.computeIfAbsent(s.cashierId, k -> new double[2]);
                    v[0]++; v[1] += s.total;
                }
                for (Map.Entry<Integer, double[]> e : m.entrySet())
                    table.addRow(DemoData.userName(e.getKey()), (int) e.getValue()[0], String.format("%.2f", e.getValue()[1]));
                break;
            }
            case TOP: {
                setTable("Rank", "Medicine", "Units sold", "Revenue (Rs.)");
                Map<Integer, double[]> m = new HashMap<>();
                for (DemoData.SaleRow s : sales(f, t))
                    for (DemoData.SaleItem i : s.items) {
                        double[] v = m.computeIfAbsent(i.medicineId, k -> new double[2]);
                        v[0] += i.qty; v[1] += i.lineTotal();
                    }
                List<Map.Entry<Integer, double[]>> list = new ArrayList<>(m.entrySet());
                list.sort((a, b) -> Double.compare(b.getValue()[0], a.getValue()[0]));
                int rank = 1;
                for (Map.Entry<Integer, double[]> e : list) {
                    DemoData.MedicineRow med = DemoData.medicine(e.getKey());
                    table.addRow(rank++, med.brand + " " + med.strength, (int) e.getValue()[0], String.format("%.2f", e.getValue()[1]));
                }
                break;
            }
            case LOW: {
                setTable("Code", "Medicine", "Available", "Reorder level", "Status");
                for (DemoData.MedicineRow m : DemoData.MEDICINES) {
                    int q = DemoData.availableStock(m.id);
                    if (m.active && q <= m.reorderLevel) table.addRow(m.code, m.brand + " " + m.strength, q, m.reorderLevel, "LOW STOCK");
                }
                summary.setText(table.getRowCount() + " medicines");
                break;
            }
            case EXPIRY: {
                setTable("Batch #", "Medicine", "Expiry", "Days left", "Qty left", "Status");
                for (DemoData.BatchRow b : DemoData.BATCHES) {
                    long d = ChronoUnit.DAYS.between(LocalDate.now(), b.expiry);
                    if (d <= 60 && b.qtyRemaining > 0)
                        table.addRow(b.batchNo, DemoData.medicine(b.medicineId).brand, b.expiry, d, b.qtyRemaining,
                                d < 0 ? "EXPIRED" : "EXPIRING SOON");
                }
                break;
            }
            case PO_SUP: {
                setTable("Supplier", "Orders", "Pending", "Received", "Cancelled", "Total value (Rs.)");
                for (DemoData.SupplierRow sup : DemoData.SUPPLIERS) {
                    int n = 0, p = 0, rc = 0, c = 0; double v = 0;
                    for (DemoData.PoRow po : DemoData.POS) {
                        if (po.supplierId != sup.id || po.orderDate.isBefore(f) || po.orderDate.isAfter(t)) continue;
                        n++; v += po.total();
                        if ("PENDING".equals(po.status)) p++; else if ("RECEIVED".equals(po.status)) rc++; else c++;
                    }
                    table.addRow(sup.name, n, p, rc, c, String.format("%.2f", v));
                }
                break;
            }
            case RX_STATUS: {
                setTable("Status", "Count");
                Map<String, Integer> m = new LinkedHashMap<>();
                for (String st : new String[]{"PENDING", "VERIFIED", "REJECTED", "DISPENSED"}) m.put(st, 0);
                for (DemoData.RxRow rx : DemoData.PRESCRIPTIONS)
                    if (!rx.date.isBefore(f) && !rx.date.isAfter(t)) m.merge(rx.status, 1, Integer::sum);
                for (Map.Entry<String, Integer> e : m.entrySet()) table.addRow(e.getKey(), e.getValue());
                break;
            }
            default:
        }
    }

    private List<DemoData.SaleRow> sales(LocalDate f, LocalDate t) {
        List<DemoData.SaleRow> out = new ArrayList<>();
        for (DemoData.SaleRow s : DemoData.SALES) {
            LocalDate d = s.time.toLocalDate();
            if (!d.isBefore(f) && !d.isAfter(t)) out.add(s);
        }
        return out;
    }

    /** Export the visible report. BE Dev 5's ReportService can replace this with exportCsv/exportTxt. */
    private void export(boolean csv) {
        if (table.getRowCount() == 0) { Dialogs.warn(this, "Generate a report with some rows first."); return; }
        String name = title.getText().toLowerCase().replaceAll("[^a-z0-9]+", "_") + "_" + LocalDate.now();
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(name + (csv ? ".csv" : ".txt")));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        // SERVICE: reportService.exportCsv(rows, file) / exportTxt(rows, file)
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), "UTF-8")) {
            TableModel m = table.getModel();
            if (csv) {
                List<String> cells = new ArrayList<>();
                for (int c = 0; c < m.getColumnCount(); c++) cells.add(csvCell(m.getColumnName(c)));
                w.println(String.join(",", cells));
                for (int r = 0; r < m.getRowCount(); r++) {
                    cells.clear();
                    for (int c = 0; c < m.getColumnCount(); c++) cells.add(csvCell(String.valueOf(m.getValueAt(r, c))));
                    w.println(String.join(",", cells));
                }
            } else {
                w.println("CITY PHARMACY - " + title.getText().toUpperCase());
                w.println("Generated: " + LocalDate.now() + " by " + session.getFullName());
                w.println();
                StringBuilder head = new StringBuilder();
                for (int c = 0; c < m.getColumnCount(); c++) head.append(String.format("%-22s", m.getColumnName(c)));
                w.println(head);
                for (int r = 0; r < m.getRowCount(); r++) {
                    StringBuilder line = new StringBuilder();
                    for (int c = 0; c < m.getColumnCount(); c++) line.append(String.format("%-22s", m.getValueAt(r, c)));
                    w.println(line);
                }
                w.println();
                w.println(summary.getText());
            }
            DemoData.log(session.getUserId(), "REPORT_EXPORTED", title.getText() + " -> " + fc.getSelectedFile().getName());
            Dialogs.success(this, "Exported to " + fc.getSelectedFile().getName());
        } catch (IOException ex) {
            Dialogs.error(this, "Export failed: " + ex.getMessage());
        }
    }

    private static String csvCell(String v) {
        return v.contains(",") || v.contains("\"") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }
}
