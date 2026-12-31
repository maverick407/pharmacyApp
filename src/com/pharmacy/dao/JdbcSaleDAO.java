package com.pharmacy.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcSaleDAO implements SaleDAO {

    @Override
    public Product findProduct(Connection con, int medicineId) throws SQLException {
        String sql = "SELECT brand_name, unit_price, requires_prescription, is_active FROM medicine WHERE medicine_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, medicineId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? new Product(rs.getString(1), rs.getBigDecimal(2), rs.getBoolean(3), rs.getBoolean(4))
                        : null;
            }
        }
    }

    @Override
    public Rx lockPrescription(Connection con, int prescriptionId) throws SQLException {
        String sql = "SELECT customer_id, status FROM prescription WHERE prescription_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, prescriptionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Rx(rs.getInt(1), rs.getString(2)) : null;
            }
        }
    }

    @Override
    public int prescribedQuantity(Connection con, int prescriptionId, int medicineId) throws SQLException {
        String sql = "SELECT quantity FROM prescription_item WHERE prescription_id = ? AND medicine_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, prescriptionId);
            ps.setInt(2, medicineId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** FEFO: the batch that expires first comes first. FOR UPDATE stops two cashiers selling the same stock. */
    @Override
    public List<Batch> lockBatches(Connection con, int medicineId, LocalDate today) throws SQLException {
        String sql = "SELECT batch_id, quantity_remaining FROM stock_batch WHERE medicine_id = ? "
                + "AND status = 'ACTIVE' AND expiry_date > ? AND quantity_remaining > 0 "
                + "ORDER BY expiry_date, batch_id FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, medicineId);
            ps.setObject(2, today);
            try (ResultSet rs = ps.executeQuery()) {
                List<Batch> batches = new ArrayList<>();
                while (rs.next()) {
                    batches.add(new Batch(rs.getInt(1), rs.getInt(2)));
                }
                return batches;
            }
        }
    }

    @Override
    public void takeFromBatch(Connection con, Batch batch, int quantity) throws SQLException {
        String sql = "UPDATE stock_batch SET quantity_remaining = ?, status = ? WHERE batch_id = ?";
        int left = batch.quantity() - quantity;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, left);
            ps.setString(2, left == 0 ? "DEPLETED" : "ACTIVE");
            ps.setInt(3, batch.batchId());
            ps.executeUpdate();
        }
    }

    @Override
    public int insertSale(Connection con, int cashierId, Integer customerId, Integer prescriptionId,
            BigDecimal subtotal, BigDecimal discount, BigDecimal total, String paymentMethod) throws SQLException {
        String sql = "INSERT INTO sale (cashier_id, customer_id, prescription_id, subtotal, discount, total, "
                + "payment_method) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cashierId);
            ps.setObject(2, customerId);
            ps.setObject(3, prescriptionId);
            ps.setBigDecimal(4, subtotal);
            ps.setBigDecimal(5, discount);
            ps.setBigDecimal(6, total);
            ps.setString(7, paymentMethod);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    @Override
    public void insertItem(Connection con, int saleId, int medicineId, int batchId, int quantity,
            BigDecimal unitPrice) throws SQLException {
        String sql = "INSERT INTO sale_item (sale_id, medicine_id, batch_id, quantity, unit_price) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            ps.setInt(2, medicineId);
            ps.setInt(3, batchId);
            ps.setInt(4, quantity);
            ps.setBigDecimal(5, unitPrice);
            ps.executeUpdate();
        }
    }

    @Override
    public void markDispensed(Connection con, int prescriptionId) throws SQLException {
        String sql = "UPDATE prescription SET status = 'DISPENSED' WHERE prescription_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, prescriptionId);
            ps.executeUpdate();
        }
    }
}
