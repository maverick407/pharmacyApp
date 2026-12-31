package ui.common;

import javax.swing.*;
import java.awt.*;

/**
 * Builds a simple two-column "label : field" form with GridBagLayout.
 * <pre>
 *   FormBuilder f = new FormBuilder();
 *   f.add("Full name *", nameField);
 *   f.add("Phone", phoneField);
 *   JPanel p = f.build();
 * </pre>
 * Owner: FE Dev 1.
 */
public class FormBuilder {

    private final JPanel panel = new JPanel(new GridBagLayout());
    private int row = 0;

    public FormBuilder() {
        panel.setOpaque(false);
    }

    public FormBuilder add(String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(5, 4, 5, 10);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        JLabel l = new JLabel(label);
        l.setFont(Theme.BODY_BOLD);
        l.setForeground(Theme.TEXT);
        panel.add(l, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        if (field instanceof JTextField) ((JTextField) field).setColumns(22);
        panel.add(field, c);
        row++;
        return this;
    }

    /** Adds a component spanning both columns (e.g. a note or a table). */
    public FormBuilder addWide(JComponent comp) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(8, 4, 4, 4);
        panel.add(comp, c);
        return this;
    }

    public JPanel build() {
        return panel;
    }

    /** Small grey hint text, e.g. "* required". */
    public static JLabel hint(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.SMALL);
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }
}
