package com.pharmacy.dao;

/** The SQL for each report. */
public final class ReportQueries {
    private ReportQueries() {
    }

    public static final String SALES = "SELECT s.sale_id, s.sale_datetime, u.full_name AS cashier, s.total, "
            + "(SELECT COALESCE(SUM(r.refund_amount), 0) FROM sales_return r WHERE r.sale_id = s.sale_id "
            + "AND r.status = 'APPROVED') AS refunded, s.payment_method, s.status "
            + "FROM sale s JOIN users u ON u.user_id = s.cashier_id "
            + "WHERE s.sale_datetime >= ? AND s.sale_datetime < ?";

    public static final String TOP_SELLING = "SELECT m.medicine_code, m.brand_name, SUM(i.quantity) AS units_sold "
            + "FROM sale_item i JOIN medicine m ON m.medicine_id = i.medicine_id "
            + "GROUP BY m.medicine_id, m.medicine_code, m.brand_name ORDER BY units_sold DESC LIMIT 10";

    public static final String LOW_STOCK = "SELECT m.medicine_code, m.brand_name, m.reorder_level, "
            + "COALESCE(SUM(b.quantity_remaining), 0) AS in_stock FROM medicine m "
            + "LEFT JOIN stock_batch b ON b.medicine_id = m.medicine_id AND b.status = 'ACTIVE' AND b.expiry_date > ? "
            + "WHERE m.is_active = TRUE GROUP BY m.medicine_id, m.medicine_code, m.brand_name, m.reorder_level "
            + "HAVING COALESCE(SUM(b.quantity_remaining), 0) <= m.reorder_level";

    public static final String EXPIRING = "SELECT m.brand_name, b.batch_number, b.expiry_date, b.quantity_remaining "
            + "FROM stock_batch b JOIN medicine m ON m.medicine_id = b.medicine_id "
            + "WHERE b.quantity_remaining > 0 AND b.expiry_date <= ? ORDER BY b.expiry_date";

    public static final String PURCHASE_ORDERS = "SELECT p.po_id, s.supplier_name, p.order_date, p.total_cost, p.status "
            + "FROM purchase_order p JOIN supplier s ON s.supplier_id = p.supplier_id ORDER BY p.order_date DESC";

    public static final String PRESCRIPTIONS = "SELECT p.prescription_id, c.full_name AS customer, p.doctor_name, "
            + "p.prescription_date, p.status FROM prescription p "
            + "JOIN customer c ON c.customer_id = p.customer_id ORDER BY p.prescription_date DESC";
}
