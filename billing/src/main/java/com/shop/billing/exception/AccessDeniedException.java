package com.shop.billing.exception;

/**
 * Thrown when a STAFF user attempts an ADMIN-only action.
 * Maps to HTTP 403 Forbidden in GlobalExceptionHandler.
 */
public class AccessDeniedException extends RuntimeException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
