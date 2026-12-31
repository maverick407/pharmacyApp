package com.pharmacy.exception;

/** Login or password verification failed. */
public class AuthenticationException extends PharmacyException {
    public AuthenticationException(String message) {
        super(message);
    }
}
