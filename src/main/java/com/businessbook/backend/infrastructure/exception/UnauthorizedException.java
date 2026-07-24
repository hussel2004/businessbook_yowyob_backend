package com.businessbook.backend.infrastructure.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when authentication or authorization fails.
 */
public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super(message, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED");
    }

    public static UnauthorizedException invalidCredentials() {
        return new UnauthorizedException("Invalid email or password");
    }

    public static UnauthorizedException tokenExpired() {
        return new UnauthorizedException("Token has expired");
    }

    public static UnauthorizedException invalidToken() {
        return new UnauthorizedException("Invalid or malformed token");
    }

    public static UnauthorizedException accountLocked() {
        return new UnauthorizedException("Account is locked due to too many failed login attempts");
    }

    public static UnauthorizedException accountSuspended() {
        return new UnauthorizedException("Account has been suspended");
    }

    public static UnauthorizedException accountBanned() {
        return new UnauthorizedException("Account has been banned");
    }
}
