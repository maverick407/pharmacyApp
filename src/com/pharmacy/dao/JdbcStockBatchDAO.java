package com.pharmacy.dao;

import com.pharmacy.exception.DataAccessException;
import com.pharmacy.model.BatchStatus;
import com.pharmacy.model.StockBatch;
import com.pharmacy.util.DBConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcStockBatchDAO implements StockBatchDAO {
    private static final String SELECT = "SELECT batch_id, medicine_id, supplier_id, batch_number, "
            + "expiry_date, quantity_received, quantity_remaining, cost_price, received_date, status "
            + "FROM stock_batch";

    @Override
    public void insert(Connection con, StockBatch batch) throws SQLException {
        // total_cost is calculated by the database, so it is not inserted
        String sql = "INSERT INTO stock_batch (medicine_id, supplier_id, batch_number, expiry_date, "
                + "quantity_received, quantity_remaining, cost_price, received_date, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, batch.getMedicineId());
            ps.setInt(2, batch.getSupplierId());
            ps.setString(3, batch.getBatchNumber());
            ps.setDate(4, Date.valueOf(batch.getExpiryDate()));
            ps.setInt(5, batch.getQuantityReceived());
            ps.setInt(6, batch.getQuantityRemaining());
            ps.setBigDecimal(7, batch.getCostPrice());
            ps.setDate(8, Date.valueOf(batch.getReceivedDate()));
            ps.setString(9, batch.getStatus().name());
            ps.executeUpdate();
        }
    }

    @Override
    public void update(Connection con, StockBatch batch) throws SQLException {
        String sql = "UPDATE stock_batch SET quantity_remaining = ?, status = ? WHERE batch_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, batch.getQuantityRemaining());
            ps.setString(2, batch.getStatus().name());
            ps.setInt(3, batch.getBatchId());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<StockBatch> findForUpdate(Connection con, int batchId) throws SQLException {
        return query(con, SELECT + " WHERE batch_id = ? FOR UPDATE", batchId).stream().findFirst();
    }

    @Override
    public List<StockBatch> findSellableForUpdate(Connection con, int medicineId, LocalDate today)
            throws SQLException {
        return query(con, SELECT + " WHERE medicine_id = ? AND status = 'ACTIVE' "
                + "AND quantity_remaining > 0 AND expiry_date >= ? "
                + "ORDER BY expiry_date, batch_id FOR UPDATE", medicineId, Date.valueOf(today));
    }

    @Override
    public int sellableQuantity(int medicineId, LocalDate today) {
        String sql = "SELECT COALESCE(SUM(quantity_remaining), 0) FROM stock_batch "
                + "WHERE medicine_id = ? AND status = 'ACTIVE' AND expiry_date >= ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, medicineId);
            ps.setDate(2, Date.valueOf(today));
            try (ResultSet row = ps.executeQuery()) {
                return row.next() ? row.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the stock quantity", e);
        }
    }

    @Override
    public List<StockBatch> findExpiringBetween(LocalDate from, LocalDate to) {
        return read(SELECT + " WHERE status = 'ACTIVE' AND quantity_remaining > 0 "
                + "AND expiry_date BETWEEN ? AND ? ORDER BY expiry_date",
                Date.valueOf(from), Date.valueOf(to));
    }

    @Override
    public List<StockBatch> findExpired(LocalDate today) {
        return read(SELECT + " WHERE quantity_remaining > 0 AND expiry_date < ? ORDER BY expiry_date",
                Date.valueOf(today));
    }

    @Override
    public int markExpired(LocalDate today) {
        String sql = "UPDATE stock_batch SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expiry_date < ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not flag expired batches", e);
        }
    }

    private List<StockBatch> read(String sql, Object... parameters) {
        try (Connection con = DBConnection.getConnection()) {
            return query(con, sql, parameters);
        } catch (SQLException e) {
            throw new DataAccessException("Could not read stock batches", e);
        }
    }

    private List<StockBatch> query(Connection con, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                ps.setObject(i + 1, parameters[i]);
            }
            try (ResultSet row = ps.executeQuery()) {
                List<StockBatch> batches = new ArrayList<>();
                while (row.next()) {
                    batches.add(new StockBatch(row.getInt("batch_id"), row.getInt("medicine_id"),
                            row.getInt("supplier_id"), row.getString("batch_number"),
                            row.getDate("expiry_date").toLocalDate(), row.getInt("quantity_received"),
                            row.getInt("quantity_remaining"), row.getBigDecimal("cost_price"),
                            row.getDate("received_date").toLocalDate(),
                            BatchStatus.valueOf(row.getString("status"))));
                }
                return batches;
            }
        }
    }
}