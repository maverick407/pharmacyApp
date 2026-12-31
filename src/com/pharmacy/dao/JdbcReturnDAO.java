package com.pharmacy.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public class JdbcReturnDAO implements ReturnDAO {

    @Override
    public SoldItem lockSoldItem(Connection con, int saleItemId) throws SQLException {
        String sql = "SELECT i.sale_id, i.batch_id, i.quantity, i.unit_price, s.subtotal, s.total "
                + "FROM sale_item i JOIN sale s ON s.sale_id = i.sale_id WHERE i.sale_item_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleItemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new SoldItem(rs.getInt(1), rs.getInt(2), rs.getInt(3),
                        rs.getBigDecimal(4), rs.getBigDecimal(5), rs.getBigDecimal(6)) : null;
            }
        }
    }

    @Override
    public int quantityAlreadyReturned(Connection con, int saleItemId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM sales_return "
                + "WHERE sale_item_id = ? AND status <> 'REJECTED' FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleItemId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Override
    public int insert(Connection con, int saleId, int saleItemId, int quantity, String reason,
            int requestedBy, BigDecimal refund) throws SQLException {
        String sql = "INSERT INTO sales_return (sale_id, sale_item_id, quantity, reason, requested_by, "
                + "refund_amount) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, saleId);
            ps.setInt(2, saleItemId);
            ps.setInt(3, quantity);
            ps.setString(4, reason);
            ps.setInt(5, requestedBy);
            ps.setBigDecimal(6, refund);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    @Override
    public Pending lockReturn(Connection con, int returnId) throws SQLException {
        String sql = "SELECT r.sale_id, r.sale_item_id, r.quantity, i.batch_id, r.status FROM sales_return r "
                + "JOIN sale_item i ON i.sale_item_id = r.sale_item_id WHERE r.return_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Pending(rs.getInt(1), rs.getInt(2), rs.getInt(3),
                        rs.getInt(4), rs.getString(5)) : null;
            }
        }
    }

    @Override
    public void decide(Connection con, int returnId, String status, int userId, boolean restocked)
            throws SQLException {
        String sql = "UPDATE sales_return SET status = ?, approved_by = ?, restocked = ? WHERE return_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, userId);
            ps.setBoolean(3, restocked);
            ps.setInt(4, returnId);
            ps.executeUpdate();
        }
    }

    /** Only unexpired batches that are not damaged get the stock back. */
    @Override
    public boolean restock(Connection con, int batchId, int quantity) throws SQLException {
        String sql = "UPDATE stock_batch SET quantity_remaining = quantity_remaining + ?, status = 'ACTIVE' "
                + "WHERE batch_id = ? AND expiry_date > ? AND status IN ('ACTIVE', 'DEPLETED')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, batchId);
            ps.setObject(3, LocalDate.now());
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public void updateSaleStatus(Connection con, int saleId) throws SQLException {
        String sql = "UPDATE sale SET status = CASE WHEN "
                + "(SELECT COALESCE(SUM(quantity), 0) FROM sales_return WHERE sale_id = ? AND status = 'APPROVED') >= "
                + "(SELECT SUM(quantity) FROM sale_item WHERE sale_id = ?) "
                + "THEN 'RETURNED' ELSE 'PARTIALLY_RETURNED' END WHERE sale_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            ps.setInt(2, saleId);
            ps.setInt(3, saleId);
            ps.executeUpdate();
        }
    }
}
