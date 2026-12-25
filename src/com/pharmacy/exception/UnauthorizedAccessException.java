package com.pharmacy.exception;

/** The user is not allowed to perform the action. */
public class UnauthorizedAccessException extends PharmacyException {
    public UnauthorizedAccessException(String message) {
        super(message);
    }
}
