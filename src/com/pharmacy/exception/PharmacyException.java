package com.pharmacy.exception;

/** Base type for application errors, so the UI can handle them in one place. */
public class PharmacyException extends RuntimeException {
    public PharmacyException(String message) {
        super(message);
    }

    public PharmacyException(String message, Throwable cause) {
        super(message, cause);
    }
}
