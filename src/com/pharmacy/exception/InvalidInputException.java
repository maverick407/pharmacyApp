package com.pharmacy.exception;

/** Input violates a validation rule. */
public class InvalidInputException extends PharmacyException {
    public InvalidInputException(String message) {
        super(message);
    }
}
