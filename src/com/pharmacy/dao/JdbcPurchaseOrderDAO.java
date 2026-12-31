package com.pharmacy.dao;

import com.pharmacy.exception.DataAccessException;
import com.pharmacy.model.PurchaseOrder;
import com.pharmacy.model.PurchaseOrderItem;
import com.pharmacy.model.PurchaseOrderStatus;
import com.pharmacy.util.DBConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcPurchaseOrderDAO implements PurchaseOrderDAO {
    private static final String SELECT = "SELECT po_id, supplier_id, created_by, order_date, "
            + "expected_date, status FROM purchase_order";

    @Override
    public int insert(Connection con, PurchaseOrder order) throws SQLException {
        String sql = "INSERT INTO purchase_order (supplier_id, created_by, order_date, "
                + "expected_date, total_cost, status) VALUES (?, ?, ?, ?, ?, ?)";
        int poId;
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, order.getSupplierId());
            ps.setInt(2, order.getCreatedBy());
            ps.setDate(3, Date.valueOf(order.getOrderDate()));
            LocalDate expected = order.getExpectedDate();
            ps.setDate(4, expected == null ? null : Date.valueOf(expected));
            ps.setBigDecimal(5, order.getTotalCost());
            ps.setString(6, order.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No id generated");
                }
                poId = keys.getInt(1);
            }
        }
        String itemSql = "INSERT INTO purchase_order_item (po_id, medicine_id, quantity_ordered, "
                + "unit_cost) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(itemSql)) {
            for (PurchaseOrderItem item : order.getItems()) {
                ps.setInt(1, poId);
                ps.setInt(2, item.getMedicineId());
                ps.setInt(3, item.getQuantityOrdered());
                ps.setBigDecimal(4, item.getUnitCost());
                ps.executeUpdate();
            }
        }
        return poId;
    }

    @Override
    public Optional<PurchaseOrder> findForUpdate(Connection con, int poId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE po_id = ? FOR UPDATE")) {
            ps.setInt(1, poId);
            try (ResultSet row = ps.executeQuery()) {
                return row.next() ? Optional.of(map(con, row)) : Optional.empty();
            }
        }
    }

    @Override
    public void updateStatus(Connection con, int poId, PurchaseOrderStatus status) throws SQLException {
        String sql = "UPDATE purchase_order SET status = ? WHERE po_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, poId);
            ps.executeUpdate();
        }
    }

    @Override
    public List<PurchaseOrder> findAll() {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY order_date DESC, po_id DESC");
             ResultSet rows = ps.executeQuery()) {
            List<PurchaseOrder> orders = new ArrayList<>();
            while (rows.next()) {
                orders.add(map(con, rows));
            }
            return orders;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read purchase orders", e);
        }
    }

    private PurchaseOrder map(Connection con, ResultSet row) throws SQLException {
        int poId = row.getInt("po_id");
        Date expected = row.getDate("expected_date");
        return new PurchaseOrder(poId, row.getInt("supplier_id"), row.getInt("created_by"),
                row.getDate("order_date").toLocalDate(),
                expected == null ? null : expected.toLocalDate(),
                PurchaseOrderStatus.valueOf(row.getString("status")), findItems(con, poId));
    }

    private List<PurchaseOrderItem> findItems(Connection con, int poId) throws SQLException {
        String sql = "SELECT po_item_id, medicine_id, quantity_ordered, unit_cost "
                + "FROM purchase_order_item WHERE po_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, poId);
            try (ResultSet rows = ps.executeQuery()) {
                List<PurchaseOrderItem> items = new ArrayList<>();
                while (rows.next()) {
                    items.add(new PurchaseOrderItem(rows.getInt("po_item_id"), rows.getInt("medicine_id"),
                            rows.getInt("quantity_ordered"), rows.getBigDecimal("unit_cost")));
                }
                return items;
            }
        }
    }
}