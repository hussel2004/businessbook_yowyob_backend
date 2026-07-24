package com.businessbook.backend.infrastructure.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

/**
 * Exception thrown when validation fails.
 */
@Getter
public class ValidationException extends BusinessException {

    private final List<ApiError.FieldError> fieldErrors;
    private final Map<String, Object> details;

    public ValidationException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = null;
        this.details = null;
    }

    public ValidationException(String message, List<ApiError.FieldError> fieldErrors) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = fieldErrors;
        this.details = null;
    }

    public ValidationException(String message, Map<String, Object> details) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = null;
        this.details = details;
    }
}
