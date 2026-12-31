package com.pharmacy.exception;

/** Wraps SQLException so upper layers do not depend on JDBC. */
public class DataAccessException extends PharmacyException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
