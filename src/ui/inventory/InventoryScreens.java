package ui.inventory;

import ui.audit.AuditLogPanel;
import ui.common.BasePanel;
import ui.common.ScreenProvider;
import ui.common.UiSession;
import ui.demo.DemoData;
import ui.prescription.PrescriptionPanel;
import ui.purchase.PurchaseOrderPanel;
import ui.reports.ReportsPanel;
import ui.returns.RequestReturnDialog;
import ui.returns.ReturnsPanel;

import java.awt.Component;

/**
 * Gives FE Dev 2's screens to the main window (MainFrame, FE Dev 1).
 * Owner: FE Dev 2.
 */
public class InventoryScreens implements ScreenProvider {

    @Override
    public BasePanel create(String screenName, UiSession session) {
        switch (screenName) {
            case "Medicines":       return new MedicinePanel(session);
            case "Suppliers":       return new SupplierPanel(session);
            case "Purchase Orders": return new PurchaseOrderPanel(session);
            case "Stock & Alerts":  return new StockAlertsPanel(session);
            case "Prescriptions":   return new PrescriptionPanel(session);
            case "Returns":         return new ReturnsPanel(session);
            case "Reports":         return new ReportsPanel(session);
            case "Audit Log":       return new AuditLogPanel(session);
            default:                return null;
        }
    }

    @Override
    public boolean requestReturn(Component parent, UiSession session, int saleId) {
        DemoData.SaleRow sale = DemoData.sale(saleId);
        return sale != null && RequestReturnDialog.show(parent, session, sale);
    }
}
