package ui.audit;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Admin Audit Log Viewer (read-only). Search by user or date (PDF 3.11).
 * Owner: FE Dev 2.
 */
public class AuditLogPanel extends BasePanel {

    private final StyledTable table = new StyledTable(new String[]{"Log #", "Date & time", "User", "Action", "Details"});
    private final JComboBox<String> userFilter = new JComboBox<>();
    private final JTextField date = new JTextField(9);
    private final JTextField action = searchField("Action (e.g. SALE)...");

    public AuditLogPanel(UiSession s) {
        super(s, "Audit Log", "Who did what and when - read only");
        RoundedButton find = RoundedButton.neutral("Search");
        RoundedButton clear = RoundedButton.warning("Clear filters");
        toolbar().add(label("User"));
        userFilter.setPreferredSize(new Dimension(140, 32));
        toolbar().add(userFilter);
        toolbar().add(label("Date (yyyy-mm-dd)"));
        toolbar().add(date);
        toolbar().add(action);
        toolbar().add(find);
        toolbar().add(clear);
        find.addActionListener(e -> load());
        action.addActionListener(e -> load());
        liveSearch(action, this::load);
        clear.addActionListener(e -> { userFilter.setSelectedIndex(0); date.setText(""); action.setText(""); load(); });
        table.getColumnModel().getColumn(4).setPreferredWidth(420);
        setContent(table.inScroll());
    }

    @Override
    public void refresh() {
        userFilter.removeAllItems();
        userFilter.addItem("All users");
        for (DemoData.UserRow u : DemoData.USERS) userFilter.addItem(u.username);
        load();
    }

    private void load() {
        table.clear();
        String user = (String) userFilter.getSelectedItem();
        LocalDate d = null;
        if (!date.getText().trim().isEmpty()) {
            try { d = LocalDate.parse(date.getText().trim()); }
            catch (DateTimeParseException ex) { Dialogs.error(this, "Date must be yyyy-mm-dd."); return; }
        }
        String act = action.getText().trim().toUpperCase();
        // SERVICE: auditLogService.search(userId, date)
        for (DemoData.AuditRow a : DemoData.AUDIT) {
            DemoData.UserRow u = DemoData.user(a.userId);
            String uname = u == null ? "(unknown)" : u.username;
            if (user != null && !user.startsWith("All") && !user.equals(uname)) continue;
            if (d != null && !a.time.toLocalDate().equals(d)) continue;
            if (!act.isEmpty() && !a.action.contains(act)) continue;
            table.addRow(a.id, a.time.withNano(0).toString().replace('T', ' '), uname, a.action, a.details);
        }
    }
}
