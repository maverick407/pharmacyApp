package com.pharmacy.exception;

import java.time.LocalDate;

/** Someone tried to receive or use an expired batch. */
public class ExpiredMedicineException extends PharmacyException {
    public ExpiredMedicineException(String message) {
        super(message);
    }

    public ExpiredMedicineException(String batchNumber, LocalDate expiryDate) {
        super("Batch " + batchNumber + " expired on " + expiryDate + ".");
    }
}