package ui.users;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * User Management (Administrator only): add, update, deactivate, reset password.
 * Owner: FE Dev 1.
 */
public class UserManagementPanel extends BasePanel {

    private final StyledTable table = new StyledTable(
            new String[]{"ID", "Full name", "Username", "Role", "Email", "Phone", "Last login", "Status"});
    private final JTextField search = searchField("Search name or username...");
    private final JComboBox<String> roleFilter = new JComboBox<>(new String[]{"All roles", "ADMIN", "PHARMACIST", "CASHIER"});

    public UserManagementPanel(UiSession s) {
        super(s, "User Management", "Create staff accounts, update details, deactivate and reset passwords");

        RoundedButton add = RoundedButton.success("+ Add User");
        RoundedButton edit = RoundedButton.primary("Edit");
        RoundedButton reset = RoundedButton.warning("Reset Password");
        RoundedButton toggle = RoundedButton.danger("Activate / Deactivate");
        RoundedButton find = RoundedButton.neutral("Search");

        toolbar().add(search);
        toolbar().add(roleFilter);
        toolbar().add(find);
        toolbar().add(Box.createHorizontalStrut(20));
        toolbar().add(add);
        toolbar().add(edit);
        toolbar().add(reset);
        toolbar().add(toggle);

        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        liveSearch(search, this::refresh);
        roleFilter.addActionListener(e -> refresh());
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> {
            DemoData.UserRow u = selected();
            if (u != null) openForm(u);
        });
        reset.addActionListener(e -> resetPassword());
        toggle.addActionListener(e -> toggleActive());

        table.onDoubleClick(() -> { DemoData.UserRow u = selected(); if (u != null) openForm(u); });
        shortcut("ctrl N", () -> openForm(null));
        add.setToolTipText("Add user (Ctrl+N)");
        edit.setToolTipText("Edit selected user (double-click or Enter on a row)");
        setContent(table.inScroll());
    }

    @Override
    public void refresh() {
        table.clear();
        String q = search.getText().trim().toLowerCase();
        String role = (String) roleFilter.getSelectedItem();
        // SERVICE: userService.findAll() / userService.search(q, role)
        for (DemoData.UserRow u : DemoData.USERS) {
            if (!q.isEmpty() && !u.fullName.toLowerCase().contains(q) && !u.username.toLowerCase().contains(q)) continue;
            if (!"All roles".equals(role) && !u.role.equals(role)) continue;
            table.addRow(u.id, u.fullName, u.username, u.role, u.email, u.phone,
                    u.lastLogin == null ? "-" : u.lastLogin.withNano(0).toString().replace('T', ' '),
                    u.active ? "ACTIVE" : "INACTIVE");
        }
    }

    private DemoData.UserRow selected() {
        Object id = table.selectedValue(0);
        if (id == null) { Dialogs.warn(this, "Select a user first."); return null; }
        return DemoData.user((Integer) id);
    }

    private void openForm(DemoData.UserRow existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.fullName);
        JTextField username = new JTextField(existing == null ? "" : existing.username);
        JPasswordField pwd = new JPasswordField();
        JComboBox<String> role = new JComboBox<>(new String[]{"ADMIN", "PHARMACIST", "CASHIER"});
        JTextField email = new JTextField(existing == null ? "" : existing.email);
        JTextField phone = new JTextField(existing == null ? "" : existing.phone);
        if (existing != null) { role.setSelectedItem(existing.role); username.setEditable(false); }
        if (existing != null && existing.id == session.getUserId()) {
            role.setEnabled(false);          // an admin must not lock himself out
            role.setToolTipText("You cannot change your own role.");
        }

        FormBuilder f = new FormBuilder()
                .add("Full name *", name)
                .add("Username *", username);
        if (existing == null) f.add("Password *", pwd);
        f.add("Role *", role).add("Email", email).add("Phone", phone)
         .addWide(FormBuilder.hint("Phone: 10 digits starting with 0.  Password is stored as a SHA-256 hash."));

        JPanel form = f.build();
        while (Dialogs.form(this, existing == null ? "Add user" : "Edit user", form)) {

        // Quick UI checks only — the real validation (regex, unique username) is in the service layer.
        if (name.getText().trim().isEmpty() || username.getText().trim().isEmpty()) {
            Dialogs.error(this, "Full name and username are required."); continue;
        }
        if (!phone.getText().trim().isEmpty() && !phone.getText().trim().matches("0\\d{9}")) {
            Dialogs.error(this, "Phone number format is invalid."); continue;
        }
        if (!email.getText().trim().isEmpty() && !email.getText().trim().matches("[\\w.+-]+@[\\w-]+\\.[\\w.]+")) {
            Dialogs.error(this, "Email format is invalid."); continue;
        }
        try {
            if (existing == null) {
                // SERVICE: userService.createUser(name, username, password, role, email, phone)
                //          throws DuplicateRecordException, InvalidInputException
                for (DemoData.UserRow u : DemoData.USERS)
                    if (u.username.equalsIgnoreCase(username.getText().trim()))
                        throw new IllegalArgumentException("Username already exists.");
                if (pwd.getPassword().length < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
                DemoData.UserRow u = new DemoData.UserRow(DemoData.nextId(), name.getText().trim(),
                        username.getText().trim(), new String(pwd.getPassword()), (String) role.getSelectedItem(),
                        email.getText().trim(), phone.getText().trim());
                DemoData.USERS.add(u);
                DemoData.log(session.getUserId(), "USER_CREATED", "Created user " + u.username);
            } else {
                // SERVICE: userService.updateUser(...)
                existing.fullName = name.getText().trim();
                existing.role = (String) role.getSelectedItem();
                existing.email = email.getText().trim();
                existing.phone = phone.getText().trim();
                DemoData.log(session.getUserId(), "USER_UPDATED", "Updated user " + existing.username);
            }
            Dialogs.success(this, "User saved.");
            refresh();
            return;
        } catch (IllegalArgumentException ex) {
            Dialogs.error(this, ex.getMessage());
        }
        }
    }

    private void resetPassword() {
        DemoData.UserRow u = selected();
        if (u == null) return;
        JPasswordField fresh = new JPasswordField(18), again = new JPasswordField(18);
        JPanel form = new FormBuilder().add("New password *", fresh).add("Confirm password *", again)
                .addWide(FormBuilder.hint("At least 6 characters.")).build();
        String p;
        while (true) {
            if (!Dialogs.form(this, "Reset password - " + u.username, form)) return;
            p = new String(fresh.getPassword());
            if (p.length() < 6) Dialogs.error(this, "Password must be at least 6 characters.");
            else if (!p.equals(new String(again.getPassword()))) Dialogs.error(this, "Passwords do not match.");
            else break;
        }
        // SERVICE: userService.resetPassword(u.id, p)
        u.passwordHash = DemoData.hash(p);
        DemoData.log(session.getUserId(), "PASSWORD_RESET", "Reset password of " + u.username);
        Dialogs.success(this, "Password reset.");
    }

    private void toggleActive() {
        DemoData.UserRow u = selected();
        if (u == null) return;
        if (u.id == session.getUserId()) { Dialogs.warn(this, "You cannot deactivate your own account."); return; }
        if (!Dialogs.confirm(this, (u.active ? "Deactivate " : "Activate ") + u.fullName + "?")) return;
        // SERVICE: userService.setActive(u.id, !u.active)   (never delete, PDF section 6)
        u.active = !u.active;
        DemoData.log(session.getUserId(), u.active ? "USER_ACTIVATED" : "USER_DEACTIVATED", u.username);
        refresh();
    }
}
