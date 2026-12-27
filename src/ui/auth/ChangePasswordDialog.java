package ui.auth;

import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;

/**
 * "Change own password" (PDF 3.1, every role).
 * Owner: FE Dev 1.
 */
public final class ChangePasswordDialog {

    private ChangePasswordDialog() { }

    public static void show(Component parent, UiSession session) {
        JPasswordField current = new JPasswordField(18);
        JPasswordField fresh = new JPasswordField(18);
        JPasswordField again = new JPasswordField(18);
        JPanel form = new FormBuilder()
                .add("Current password *", current)
                .add("New password *", fresh)
                .add("Confirm new password *", again)
                .addWide(FormBuilder.hint("At least 6 characters."))
                .build();
        while (Dialogs.form(parent, "Change password", form)) {
        String cur = new String(current.getPassword());
        String n1 = new String(fresh.getPassword());
        String n2 = new String(again.getPassword());
        if (n1.length() < 6) { Dialogs.error(parent, "New password must be at least 6 characters."); continue; }
        if (!n1.equals(n2)) { Dialogs.error(parent, "New passwords do not match."); continue; }

        // SERVICE: authService.changePassword(session.getUserId(), cur, n1);
        DemoData.UserRow u = DemoData.user(session.getUserId());
        if (u == null || !u.passwordHash.equals(DemoData.hash(cur))) { Dialogs.error(parent, "Current password is wrong."); continue; }
        u.passwordHash = DemoData.hash(n1);
        DemoData.log(u.id, "PASSWORD_CHANGED", u.username + " changed own password");
        Dialogs.success(parent, "Password changed.");
        return;
        }
    }
}
