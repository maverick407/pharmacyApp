
package com.pharmacy.model;

import java.time.LocalDate;

/** What the pharmacist types in for one delivered medicine. */
public record ReceivedBatch(int medicineId, String batchNumber, LocalDate expiryDate, int quantity) {
}