package com.pharmacy.model;

import com.pharmacy.exception.ExpiredMedicineException;
import com.pharmacy.exception.InsufficientStockException;
import com.pharmacy.exception.InvalidInputException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** One delivery of one medicine, with its own expiry date. */
public class StockBatch {
    public static final int EXPIRY_WARNING_DAYS = 60;

    private final int batchId;
    private final int medicineId;
    private final int supplierId;
    private final String batchNumber;
    private final LocalDate expiryDate;
    private final int quantityReceived;
    private final BigDecimal costPrice;
    private final LocalDate receivedDate;
    private int quantityRemaining;
    private BatchStatus status;

    /** batchId is 0 for a batch that is not yet saved. */
    public StockBatch(int batchId, int medicineId, int supplierId, String batchNumber,
            LocalDate expiryDate, int quantityReceived, int quantityRemaining,
            BigDecimal costPrice, LocalDate receivedDate, BatchStatus status) {
        if (batchNumber == null || batchNumber.isBlank()) {
            throw new InvalidInputException("Batch number is required.");
        }
        if (expiryDate == null || receivedDate == null || status == null) {
            throw new InvalidInputException("Expiry date, received date and status are required.");
        }
        if (quantityReceived <= 0 || quantityRemaining < 0 || quantityRemaining > quantityReceived) {
            throw new InvalidInputException("Invalid batch quantity.");
        }
        if (costPrice == null || costPrice.signum() < 0) {
            throw new InvalidInputException("Cost price cannot be negative.");
        }
        this.batchId = batchId;
        this.medicineId = medicineId;
        this.supplierId = supplierId;
        this.batchNumber = batchNumber.strip();
        this.expiryDate = expiryDate;
        this.quantityReceived = quantityReceived;
        this.quantityRemaining = quantityRemaining;
        this.costPrice = costPrice;
        this.receivedDate = receivedDate;
        this.status = status;
    }

    /** A batch can still be used on its expiry date, but not after it. */
    public boolean isExpired(LocalDate today) {
        return expiryDate.isBefore(today);
    }

    public boolean isExpiringSoon(LocalDate today) {
        return isExpiringSoon(today, EXPIRY_WARNING_DAYS);
    }

    // Method overloading: same name, custom number of days
    public boolean isExpiringSoon(LocalDate today, int days) {
        return !isExpired(today) && !expiryDate.isAfter(today.plusDays(days));
    }

    /** Takes stock out of this batch (used by FEFO). */
    public void deduct(int quantity, LocalDate today) {
        if (quantity <= 0) {
            throw new InvalidInputException("Quantity must be greater than zero.");
        }
        if (isExpired(today)) {
            throw new ExpiredMedicineException(batchNumber, expiryDate);
        }
        int available = status == BatchStatus.ACTIVE ? quantityRemaining : 0;
        if (quantity > available) {
            throw new InsufficientStockException(quantity, available);
        }
        quantityRemaining -= quantity;
        if (quantityRemaining == 0) {
            status = BatchStatus.DEPLETED;
        }
    }

    /** Puts returned stock back (used by returns). */
    public void restock(int quantity, LocalDate today) {
        if (isExpired(today)) {
            throw new ExpiredMedicineException(batchNumber, expiryDate);
        }
        if (status == BatchStatus.DAMAGED) {
            throw new InvalidInputException("This batch was written off as damaged.");
        }
        if (quantity <= 0 || quantity > quantityReceived - quantityRemaining) {
            throw new InvalidInputException("Invalid return quantity.");
        }
        quantityRemaining += quantity;
        status = BatchStatus.ACTIVE;
    }

    public void markExpired() {
        if (status == BatchStatus.ACTIVE) {
            status = BatchStatus.EXPIRED;
        }
    }

    /** Removes the remaining stock. An expired batch stays EXPIRED, otherwise it is DAMAGED. */
    public void writeOff(LocalDate today) {
        quantityRemaining = 0;
        status = isExpired(today) ? BatchStatus.EXPIRED : BatchStatus.DAMAGED;
    }

    public int getBatchId() { return batchId; }
    public int getMedicineId() { return medicineId; }
    public int getSupplierId() { return supplierId; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public int getQuantityReceived() { return quantityReceived; }
    public int getQuantityRemaining() { return quantityRemaining; }
    public BigDecimal getCostPrice() { return costPrice; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public BatchStatus getStatus() { return status; }

    @Override
    public String toString() {
        return batchNumber + " (expires " + expiryDate + ", qty " + quantityRemaining + ")";
    }
}