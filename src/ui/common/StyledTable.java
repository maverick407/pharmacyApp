package ui.common;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.Comparator;

/**
 * Read-only JTable with striped rows, a teal header and coloured status "badges".
 * Any column whose header is "Status" is painted as a badge automatically.
 * Owner: FE Dev 1.
 */
public class StyledTable extends JTable {

    /** Columns that hold long text and get more room. */
    private static final java.util.List<String> WIDE = java.util.Arrays.asList("Medicine", "Brand name", "Generic name",
            "Customer", "Supplier", "Full name", "Email", "Date & time", "Doctor", "Action", "Dosage instructions", "Reason");

    /** Numbers (also "18.50" text) sort by value and come before other text; "-" does not break it. */
    static final Comparator<Object> NATURAL = (a, b) -> {
        String x = String.valueOf(a), y = String.valueOf(b);
        boolean nx = x.matches("-?\\d+(\\.\\d+)?"), ny = y.matches("-?\\d+(\\.\\d+)?");
        if (nx && ny) return Double.compare(Double.parseDouble(x), Double.parseDouble(y));
        if (nx != ny) return nx ? -1 : 1;
        return x.compareToIgnoreCase(y);
    };

    private final DefaultTableModel model;

    public StyledTable(String[] columns) {
        model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        setModel(model);
        setRowHeight(30);
        setFont(Theme.BODY);
        setShowVerticalLines(false);
        setGridColor(new Color(0, 0, 0, 30));
        setOpaque(false);
        setIntercellSpacing(new Dimension(0, 1));
        setSelectionBackground(Theme.TABLE_SELECT);
        setSelectionForeground(Theme.TEXT);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setFillsViewportHeight(true);
        setAutoCreateRowSorter(true);
        TableRowSorter<?> sorter = (TableRowSorter<?>) getRowSorter();
        for (int i = 0; i < columns.length; i++) {
            String c = columns[i];
            sorter.setComparator(i, NATURAL);
            if ("Status".equalsIgnoreCase(c)) getColumnModel().getColumn(i).setPreferredWidth(140);
            else if ("ID".equals(c) || c.endsWith("#")) getColumnModel().getColumn(i).setPreferredWidth(55);
            else if (WIDE.contains(c)) getColumnModel().getColumn(i).setPreferredWidth(130);
        }

        JTableHeader h = getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 34));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                l.setOpaque(true);
                l.setBackground(Color.WHITE);
                l.setForeground(Theme.TEXT);
                l.setFont(Theme.BODY_BOLD);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xE2E8F0)),
                        BorderFactory.createEmptyBorder(0, 8, 0, 8)));
                return l;
            }
        });

        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, f, r, c);
                l.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                l.setFont(Theme.BODY);
                l.setOpaque(sel);                 // unselected rows stay see-through (glass)
                l.setForeground(new Color(0x334155));
                String header = t.getColumnName(c);
                if ("Status".equalsIgnoreCase(header) && v != null) {
                    l.setFont(Theme.BODY_BOLD);
                    l.setForeground(statusColor(v.toString()));
                    l.setText(statusSymbol(v.toString()) + " " + v);   // colour + symbol, never colour alone
                }
                return l;
            }
        });
    }

    /** Colour used for a status value such as PENDING, VERIFIED, EXPIRED. */
    public static Color statusColor(String status) {
        switch (status.toUpperCase()) {
            case "ACTIVE": case "VERIFIED": case "RECEIVED": case "COMPLETED":
            case "APPROVED": case "DISPENSED": case "OK":
                return Theme.ACCENT;
            case "PENDING": case "EXPIRING SOON": case "LOW STOCK": case "PARTIALLY_RETURNED":
                return Theme.WARNING;
            case "REJECTED": case "EXPIRED": case "CANCELLED": case "INACTIVE":
            case "WRITTEN_OFF": case "RETURNED": case "DEPLETED":
                return Theme.DANGER;
            default:
                return Theme.TEXT;
        }
    }

    /** Shape that goes with each colour, so colour-blind users still see the meaning. */
    public static String statusSymbol(String status) {
        Color c = statusColor(status);
        if (c.equals(Theme.DANGER)) return "\u2716";      // heavy X
        if (c.equals(Theme.WARNING)) return "\u25B2";     // triangle
        if (c.equals(Theme.ACCENT)) return "\u25CF";      // dot
        return "\u2022";
    }

    /** Runs an action when a row is double-clicked (MouseListener), e.g. open the edit form. */
    public void onDoubleClick(Runnable action) {
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && rowAtPoint(e.getPoint()) >= 0) action.run();
            }
        });
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "rowAction");
        getActionMap().put("rowAction", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { if (getSelectedRow() >= 0) action.run(); }
        });
    }

    /** Shows the full cell text when the column is too narrow for it. */
    @Override
    public String getToolTipText(java.awt.event.MouseEvent e) {
        int r = rowAtPoint(e.getPoint()), c = columnAtPoint(e.getPoint());
        Object v = r < 0 || c < 0 ? null : getValueAt(r, c);
        return v == null || v.toString().trim().isEmpty() ? null : v.toString();
    }

    public DefaultTableModel model() { return model; }

    public void clear() { model.setRowCount(0); }

    public void addRow(Object... row) { model.addRow(row); }

    /** Value of the given column in the currently selected row, or null. */
    public Object selectedValue(int column) {
        int view = getSelectedRow();
        if (view < 0) return null;
        return model.getValueAt(convertRowIndexToModel(view), column);
    }

    public int selectedModelRow() {
        int view = getSelectedRow();
        return view < 0 ? -1 : convertRowIndexToModel(view);
    }

    /** Wraps the table in a scroll pane with a clean border. */
    public JScrollPane inScroll() {
        JScrollPane sp = new JScrollPane(this);
        Glass.clear(sp);
        return sp;
    }
}
