package ui.common;

import javax.swing.*;

/**
 * Shown for a FE Dev 2 screen until that branch is merged.
 * Owner: FE Dev 1.
 */
public class PlaceholderPanel extends BasePanel {

    private static final long serialVersionUID = 1L;

    public PlaceholderPanel(UiSession session, String name) {
        super(session, name, "This screen is built by FE Dev 2");
        JLabel l = new JLabel("Merge the branch feat/ui-inventory-po-reports to see this screen.", SwingConstants.CENTER);
        l.setFont(Theme.SUBTITLE);
        l.setForeground(Theme.TEXT_MUTED);
        setContent(l);
    }
}
