package com.businessbook.backend.infrastructure.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when there's a conflict with existing data.
 */
public class ConflictException extends BusinessException {

    public ConflictException(String message) {
        super(message, HttpStatus.CONFLICT, "CONFLICT");
    }

    public static ConflictException emailExists(String email) {
        return new ConflictException(String.format("Email '%s' is already registered", email));
    }

    public static ConflictException resourceExists(String resourceName, Object identifier) {
        return new ConflictException(String.format("%s already exists with identifier: %s", resourceName, identifier));
    }
}
