package com.pharmacy.model;

import com.pharmacy.exception.InvalidInputException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An order sent to a supplier. */
public class PurchaseOrder {
    private final int poId;
    private final int supplierId;
    private final int createdBy;
    private final LocalDate orderDate;
    private final LocalDate expectedDate;
    private final List<PurchaseOrderItem> items;
    private PurchaseOrderStatus status;

    /** poId is 0 for an order that is not yet saved. */
    public PurchaseOrder(int poId, int supplierId, int createdBy, LocalDate orderDate,
            LocalDate expectedDate, PurchaseOrderStatus status, List<PurchaseOrderItem> items) {
        if (orderDate == null || (expectedDate != null && expectedDate.isBefore(orderDate))) {
            throw new InvalidInputException("Expected date cannot be before the order date.");
        }
        if (status == null || items == null || items.isEmpty()) {
            throw new InvalidInputException("A purchase order needs at least one item.");
        }
        this.poId = poId;
        this.supplierId = supplierId;
        this.createdBy = createdBy;
        this.orderDate = orderDate;
        this.expectedDate = expectedDate;
        this.status = status;
        this.items = new ArrayList<>(items);
    }

    // Read-only view, so other classes cannot change the list
    public List<PurchaseOrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public BigDecimal getTotalCost() {
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseOrderItem item : items) {
            total = total.add(item.getLineTotal());
        }
        return total;
    }

    public void markReceived() {
        requirePending();
        status = PurchaseOrderStatus.RECEIVED;
    }

    public void cancel() {
        requirePending();
        status = PurchaseOrderStatus.CANCELLED;
    }

    private void requirePending() {
        if (status != PurchaseOrderStatus.PENDING) {
            throw new InvalidInputException("Only PENDING orders can be changed.");
        }
    }

    public int getPoId() { return poId; }
    public int getSupplierId() { return supplierId; }
    public int getCreatedBy() { return createdBy; }
    public LocalDate getOrderDate() { return orderDate; }
    public LocalDate getExpectedDate() { return expectedDate; }
    public PurchaseOrderStatus getStatus() { return status; }
}