package ui.auth;

import ui.MainFrame;
import ui.common.*;
import ui.demo.DemoData;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;

/**
 * Login screen (PDF section 5.1).
 * Owner: FE Dev 1.
 */
public class LoginFrame extends JFrame {

    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame() {
        super("Pharmacy Management System - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 620);
        setLocationRelativeTo(null);
        setResizable(false);

        // glass login card floating on the painted landscape
        JPanel root = new Glass.Backdrop(new GridBagLayout());
        JPanel card = new Glass.Panel(new GridLayout(1, 2), 185, 22);
        card.setPreferredSize(new Dimension(780, 420));
        card.add(brandPanel());
        card.add(formPanel());
        root.add(card);
        setContentPane(root);
        getRootPane().setDefaultButton(loginButton);
    }

    private RoundedButton loginButton;

    private JPanel brandPanel() {
        JPanel p = new Glass.Gradient(new GridBagLayout(), new Color(0x0EA5E9), new Color(0x22C55E));
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(Icons.get("cross", 64, Color.WHITE));
        JLabel name = new JLabel("City Pharmacy");
        name.setFont(new Font("SansSerif", Font.BOLD, 28));
        name.setForeground(Color.WHITE);
        JLabel tag = new JLabel("Pharmacy Management System");
        tag.setFont(Theme.BODY);
        tag.setForeground(new Color(240, 253, 250));
        for (JComponent c : new JComponent[]{icon, name, tag}) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
            inner.add(c);
            inner.add(Box.createVerticalStrut(8));
        }
        p.add(inner);
        return p;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Welcome back");
        title.setFont(Theme.TITLE);
        JLabel sub = new JLabel("Sign in with your staff account");
        sub.setFont(Theme.BODY);
        sub.setForeground(Theme.TEXT_MUTED);

        usernameField.setMaximumSize(new Dimension(300, 36));
        passwordField.setMaximumSize(new Dimension(300, 36));
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setFont(Theme.SMALL);

        loginButton = RoundedButton.primary("Login");
        loginButton.setMaximumSize(new Dimension(300, 40));
        loginButton.addActionListener(e -> doLogin());

        JLabel hint = FormBuilder.hint("<html>" + DemoData.LOGIN_HINT + "<br>"
                + "Enter = login  \u2022  Alt+U / Alt+P = jump to field</html>");

        JLabel userLbl = label("Username");
        userLbl.setLabelFor(usernameField);
        userLbl.setDisplayedMnemonic('U');
        JLabel passLbl = label("Password");
        passLbl.setLabelFor(passwordField);
        passLbl.setDisplayedMnemonic('P');
        usernameField.getAccessibleContext().setAccessibleName("Username");
        passwordField.getAccessibleContext().setAccessibleName("Password");
        Component[] items = {title, sub, Box.createVerticalStrut(22),
                userLbl, usernameField, Box.createVerticalStrut(12),
                passLbl, passwordField, Box.createVerticalStrut(6),
                errorLabel, Box.createVerticalStrut(10), loginButton,
                Box.createVerticalStrut(16), hint};
        for (Component c : items) {
            if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(c);
        }
        p.add(box);
        return p;
    }

    private JLabel label(String t) {
        JLabel l = new JLabel(t);
        l.setFont(Theme.BODY_BOLD);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        return l;
    }

    private void doLogin() {
        String u = usernameField.getText().trim();
        String p = new String(passwordField.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            errorLabel.setText("Please enter both username and password.");
            return;
        }
        // SERVICE: User user = authService.login(u, p);
        //          (AuthService hashes with SHA-256, checks is_active, writes LOGIN / LOGIN_FAILED audit log)
        //          catch (InvalidInputException | UnauthorizedAccessException ex) -> errorLabel.setText(ex.getMessage())
        //          Called through Async (SwingWorker) so the window stays responsive while the DB answers.
        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");
        Async.run(this, () -> {
            for (DemoData.UserRow r : DemoData.USERS)
                if (r.username.equals(u) && r.passwordHash.equals(DemoData.hash(p))) return r;
            return null;
        }, found -> finishLogin(u, found), () -> {
            // also runs when the back-end throws, so the button never stays on "Signing in..."
            loginButton.setEnabled(true);
            loginButton.setText("Login");
        });
    }

    private void finishLogin(String u, DemoData.UserRow found) {
        if (found == null) {
            DemoData.log(0, "LOGIN_FAILED", "Failed login for '" + u + "'");
            errorLabel.setText("Invalid username or password.");
            passwordField.setText("");
            return;
        }
        if (!found.active) {
            DemoData.log(found.id, "LOGIN_FAILED", "Login refused, account '" + u + "' is deactivated");
            errorLabel.setText("This account is deactivated. Contact the administrator.");
            return;
        }
        found.lastLogin = LocalDateTime.now();
        DemoData.log(found.id, "LOGIN", found.fullName + " logged in");

        UiSession session = new UiSession(found.id, found.fullName, found.username,
                UiSession.Role.valueOf(found.role));
        new MainFrame(session).setVisible(true);
        dispose();
    }
}
