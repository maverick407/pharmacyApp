package com.pharmacy.exception;

/** The requested quantity is more than the usable stock. */
public class InsufficientStockException extends PharmacyException {
    public InsufficientStockException(String message) {
        super(message);
    }

    // Overloaded constructor: builds the message from the numbers
    public InsufficientStockException(int requested, int available) {
        super("Not enough stock. Requested: " + requested + ", available: " + available + ".");
    }
}
