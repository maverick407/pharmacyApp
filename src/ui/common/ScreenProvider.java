package ui.common;

import java.awt.Component;

/**
 * The screens that FE Dev 2 supplies to the main window.
 * FE Dev 1 only knows this interface, so both branches compile on their own
 * and never edit the same file.
 * Owner: FE Dev 1 (implemented by FE Dev 2 in ui.inventory.InventoryScreens).
 */
public interface ScreenProvider {

    /** @return the screen for a sidebar name such as "Suppliers", or null if there is none */
    BasePanel create(String screenName, UiSession session);

    /** Opens the return request form for a sale. @return true if a return was saved */
    boolean requestReturn(Component parent, UiSession session, int saleId);

    /** Finds FE Dev 2's class; null while the feat/ui-inventory-po-reports branch is not merged. */
    static ScreenProvider find() {
        try {
            return (ScreenProvider) Class.forName("ui.inventory.InventoryScreens").getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }
}
