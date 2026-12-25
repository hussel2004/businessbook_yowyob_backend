package com.businessbook.backend.infrastructure.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusinessException(BusinessException ex, ServerWebExchange exchange) {
        log.warn("Business error: {} - {}", ex.getErrorCode(), ex.getMessage());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(ex.getStatus().value())
                .error(ex.getErrorCode())
                .message(ex.getMessage())
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, ex.getStatus());
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiError> handleValidationException(ValidationException ex, ServerWebExchange exchange) {
        log.warn("Validation error: {}", ex.getMessage());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(ex.getStatus().value())
                .error(ex.getErrorCode())
                .message(ex.getMessage())
                .path(exchange.getRequest().getPath().value())
                .fieldErrors(ex.getFieldErrors())
                .details(ex.getDetails())
                .build();
        return new ResponseEntity<>(apiError, ex.getStatus());
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ApiError> handleBindException(WebExchangeBindException ex, ServerWebExchange exchange) {
        List<ApiError.FieldError> fieldErrors = ex.getFieldErrors().stream()
                .map(fe -> ApiError.FieldError.builder()
                        .field(fe.getField())
                        .message(fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Invalid value")
                        .rejectedValue(fe.getField().toLowerCase().contains("password") ? null : fe.getRejectedValue())
                        .build())
                .collect(Collectors.toList());
        log.warn("Validation error on {}: {}", exchange.getRequest().getPath().value(), fieldErrors);
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("VALIDATION_ERROR")
                .message("Invalid request")
                .path(exchange.getRequest().getPath().value())
                .fieldErrors(fieldErrors)
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            ServerWebExchange exchange) {
        log.error("Malformed JSON request: ", ex);
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("BAD_REQUEST")
                .message("Malformed JSON request: " + ex.getMessage())
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(DataBufferLimitException.class)
    public ResponseEntity<ApiError> handleTooLarge(DataBufferLimitException ex, ServerWebExchange exchange) {
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.PAYLOAD_TOO_LARGE.value())
                .error("FILE_TOO_LARGE")
                .message("Fichier trop lourd : 10 Mo au maximum.")
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatusException(ResponseStatusException ex, ServerWebExchange exchange) {
        log.warn("Kernel/upstream error {}: {}", ex.getStatusCode(), ex.getReason());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(ex.getStatusCode().value())
                .error(ex.getStatusCode().toString())
                .message(ex.getReason() != null ? ex.getReason() : ex.getMessage())
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, ex.getStatusCode());
    }

    @ExceptionHandler(WebClientResponseException.class)
    public ResponseEntity<ApiError> handleWebClientResponseException(WebClientResponseException ex,
            ServerWebExchange exchange) {
        log.warn("Upstream (kernel) call failed {} on {}: {}", ex.getStatusCode(),
                exchange.getRequest().getPath().value(), ex.getResponseBodyAsString());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(ex.getStatusCode().value())
                .error("UPSTREAM_ERROR")
                .message(ex.getResponseBodyAsString() != null && !ex.getResponseBodyAsString().isBlank()
                        ? ex.getResponseBodyAsString()
                        : ex.getMessage())
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, ex.getStatusCode());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDeniedException(AccessDeniedException ex, ServerWebExchange exchange) {
        log.warn("Access denied on {}: {}", exchange.getRequest().getPath().value(), ex.getMessage());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.FORBIDDEN.value())
                .error("ACCESS_DENIED")
                .message("You do not have permission to perform this action")
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrityViolationException(DataIntegrityViolationException ex,
            ServerWebExchange exchange) {
        log.warn("Data integrity violation on {}: {}", exchange.getRequest().getPath().value(), ex.getMessage());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("DATA_INTEGRITY_VIOLATION")
                .message("Cette opération n'est pas possible avec ces informations.")
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgumentException(IllegalArgumentException ex,
            ServerWebExchange exchange) {
        log.warn("Invalid request on {}: {}", exchange.getRequest().getPath().value(), ex.getMessage());
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("BAD_REQUEST")
                .message(ex.getMessage())
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleException(Exception ex, ServerWebExchange exchange) {
        log.error("An unexpected error occurred: ", ex);
        ApiError apiError = ApiError.builder()
                .timestamp(Instant.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("INTERNAL_SERVER_ERROR")
                .message("An unexpected error occurred")
                .path(exchange.getRequest().getPath().value())
                .build();
        return new ResponseEntity<>(apiError, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
