package com.businessbook.backend.infrastructure.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when access to a resource is forbidden.
 */
public class ForbiddenException extends BusinessException {

    public ForbiddenException(String message) {
        super(message, HttpStatus.FORBIDDEN, "FORBIDDEN");
    }

    public static ForbiddenException insufficientPermissions() {
        return new ForbiddenException("Insufficient permissions to access this resource");
    }

    public static ForbiddenException notOwner() {
        return new ForbiddenException("You do not own this resource");
    }
}
