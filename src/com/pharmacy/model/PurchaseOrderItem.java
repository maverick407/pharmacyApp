package com.pharmacy.model;

import com.pharmacy.exception.InvalidInputException;
import java.math.BigDecimal;

/** One medicine line in a purchase order. */
public class PurchaseOrderItem {
    private final int poItemId;
    private final int medicineId;
    private final int quantityOrdered;
    private final BigDecimal unitCost;

    /** poItemId is 0 for an item that is not yet saved. */
    public PurchaseOrderItem(int poItemId, int medicineId, int quantityOrdered, BigDecimal unitCost) {
        if (quantityOrdered <= 0) {
            throw new InvalidInputException("Quantity must be greater than zero.");
        }
        if (unitCost == null || unitCost.signum() <= 0) {
            throw new InvalidInputException("Unit cost must be greater than zero.");
        }
        this.poItemId = poItemId;
        this.medicineId = medicineId;
        this.quantityOrdered = quantityOrdered;
        this.unitCost = unitCost;
    }

    public BigDecimal getLineTotal() {
        return unitCost.multiply(BigDecimal.valueOf(quantityOrdered));
    }

    public int getPoItemId() { return poItemId; }
    public int getMedicineId() { return medicineId; }
    public int getQuantityOrdered() { return quantityOrdered; }
    public BigDecimal getUnitCost() { return unitCost; }
}