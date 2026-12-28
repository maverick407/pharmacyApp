package com.pharmacy.service;

import com.pharmacy.dao.JdbcAuditLogDAO;
import com.pharmacy.dao.PurchaseOrderDAO;
import com.pharmacy.dao.StockBatchDAO;
import com.pharmacy.exception.DataAccessException;
import com.pharmacy.exception.ExpiredMedicineException;
import com.pharmacy.exception.InsufficientStockException;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.model.BatchAllocation;
import com.pharmacy.model.BatchStatus;
import com.pharmacy.model.Permission;
import com.pharmacy.model.PurchaseOrder;
import com.pharmacy.model.PurchaseOrderItem;
import com.pharmacy.model.PurchaseOrderStatus;
import com.pharmacy.model.ReceivedBatch;
import com.pharmacy.model.StockBatch;
import com.pharmacy.model.User;
import com.pharmacy.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Business rules for purchase orders, stock batches, FEFO and expiry. */
public class InventoryService {
    private final PurchaseOrderDAO orders;
    private final StockBatchDAO batches;
    private final JdbcAuditLogDAO auditLog;
    private final AuthService auth;

    public InventoryService(PurchaseOrderDAO orders, StockBatchDAO batches,
            JdbcAuditLogDAO auditLog, AuthService auth) {
        this.orders = orders;
        this.batches = batches;
        this.auditLog = auditLog;
        this.auth = auth;
    }

    public int createOrder(int supplierId, LocalDate expectedDate, List<PurchaseOrderItem> items) {
        User user = auth.require(Permission.MANAGE_PURCHASE_ORDERS);
        PurchaseOrder order = new PurchaseOrder(0, supplierId, user.getUserId(), LocalDate.now(),
                expectedDate, PurchaseOrderStatus.PENDING, items);
        Set<Integer> medicines = new HashSet<>();
        for (PurchaseOrderItem item : items) {
            if (!medicines.add(item.getMedicineId())) {
                throw new InvalidInputException("The same medicine is in the order twice.");
            }
        }
        return inTransaction("Could not create the purchase order", con -> {
            int poId = orders.insert(con, order);
            auditLog.insert(con, user.getUserId(), "PO_CREATED", "PO ID: " + poId);
            return poId;
        });
    }

    public void cancelOrder(int poId) {
        User user = auth.require(Permission.MANAGE_PURCHASE_ORDERS);
        inTransaction("Could not cancel the purchase order", con -> {
            PurchaseOrder order = lockOrder(con, poId);
            order.cancel();
            orders.updateStatus(con, poId, order.getStatus());
            auditLog.insert(con, user.getUserId(), "PO_CANCELLED", "PO ID: " + poId);
            return null;
        });
    }

    /** Creates one batch per order item and marks the order RECEIVED, all in one transaction. */
    public void receiveOrder(int poId, List<ReceivedBatch> delivery) {
        User user = auth.require(Permission.RECEIVE_STOCK);
        LocalDate today = LocalDate.now();
        Map<Integer, ReceivedBatch> byMedicine = new HashMap<>();
        for (ReceivedBatch received : delivery) {
            if (received.expiryDate() == null || !received.expiryDate().isAfter(today)) {
                throw new ExpiredMedicineException("Expiry date must be in the future.");
            }
            if (byMedicine.put(received.medicineId(), received) != null) {
                throw new InvalidInputException("Enter each medicine only once.");
            }
        }
        inTransaction("Could not receive the purchase order", con -> {
            PurchaseOrder order = lockOrder(con, poId);
            order.markReceived();
            if (byMedicine.size() != order.getItems().size()) {
                throw new InvalidInputException("Enter batch details for every item in the order.");
            }
            for (PurchaseOrderItem item : order.getItems()) {
                ReceivedBatch received = byMedicine.get(item.getMedicineId());
                if (received == null) {
                    throw new InvalidInputException("Missing medicine ID " + item.getMedicineId() + ".");
                }
                batches.insert(con, new StockBatch(0, item.getMedicineId(), order.getSupplierId(),
                        received.batchNumber(), received.expiryDate(), received.quantity(),
                        received.quantity(), item.getUnitCost(), today, BatchStatus.ACTIVE));
            }
            orders.updateStatus(con, poId, order.getStatus());
            auditLog.insert(con, user.getUserId(), "PO_RECEIVED", "PO ID: " + poId);
            return null;
        });
    }

    /**
     * FEFO: takes stock from the batch that expires first. Used by the sale transaction,
     * so the caller passes its connection and does the commit or rollback.
     */
    public List<BatchAllocation> deductStock(Connection con, int medicineId, int quantity)
            throws SQLException {
        if (quantity <= 0) {
            throw new InvalidInputException("Quantity must be greater than zero.");
        }
        if (con.getAutoCommit()) {
            throw new IllegalStateException("deductStock must run inside a transaction");
        }
        LocalDate today = LocalDate.now();
        List<StockBatch> usable = batches.findSellableForUpdate(con, medicineId, today);
        int available = 0;
        for (StockBatch batch : usable) {
            available += batch.getQuantityRemaining();
        }
        if (quantity > available) {
            throw new InsufficientStockException(quantity, available);
        }
        List<BatchAllocation> allocations = new ArrayList<>();
        int remaining = quantity;
        for (StockBatch batch : usable) {
            if (remaining == 0) {
                break;
            }
            int take = Math.min(batch.getQuantityRemaining(), remaining);
            batch.deduct(take, today);
            batches.update(con, batch);
            allocations.add(new BatchAllocation(batch.getBatchId(), take));
            remaining -= take;
        }
        return allocations;
    }

    public List<PurchaseOrder> listOrders() {
        auth.require(Permission.MANAGE_PURCHASE_ORDERS);
        return orders.findAll();
    }

    public int getAvailableStock(int medicineId) {
        auth.requireLogin();
        return batches.sellableQuantity(medicineId, LocalDate.now());
    }

    public List<StockBatch> getExpiringSoon() {
        auth.require(Permission.VIEW_STOCK_ALERTS);
        LocalDate today = LocalDate.now();
        return batches.findExpiringBetween(today, today.plusDays(StockBatch.EXPIRY_WARNING_DAYS));
    }

    /** Flags expired batches first, then returns those that still have stock. */
    public List<StockBatch> getExpired() {
        auth.require(Permission.VIEW_STOCK_ALERTS);
        LocalDate today = LocalDate.now();
        batches.markExpired(today);
        return batches.findExpired(today);
    }

    public void writeOff(int batchId) {
        User user = auth.require(Permission.WRITE_OFF_STOCK);
        inTransaction("Could not write off the batch", con -> {
            StockBatch batch = batches.findForUpdate(con, batchId)
                    .orElseThrow(() -> new InvalidInputException("No batch with ID " + batchId + "."));
            int lost = batch.getQuantityRemaining();
            if (lost == 0) {
                throw new InvalidInputException("This batch has no stock to write off.");
            }
            batch.writeOff(LocalDate.now());
            batches.update(con, batch);
            auditLog.insert(con, user.getUserId(), "STOCK_WRITE_OFF",
                    "Batch ID: " + batchId + ", quantity: " + lost);
            return null;
        });
    }

    private PurchaseOrder lockOrder(Connection con, int poId) throws SQLException {
        return orders.findForUpdate(con, poId)
                .orElseThrow(() -> new InvalidInputException("No purchase order with ID " + poId + "."));
    }

    /** A piece of database work that runs inside one transaction. */
    private interface Work<T> {
        T run(Connection con) throws SQLException;
    }

    private <T> T inTransaction(String errorMessage, Work<T> work) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                T result = work.run(con);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new InvalidInputException(
                    "Check the supplier, medicine and batch number (a value is missing or already used).");
        } catch (SQLException e) {
            throw new DataAccessException(errorMessage, e);
        }
    }
}