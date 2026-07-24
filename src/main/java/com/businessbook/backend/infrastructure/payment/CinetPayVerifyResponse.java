package com.businessbook.backend.infrastructure.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response DTO for CinetPay payment verification.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CinetPayVerifyResponse {
    private boolean success;
    private String transactionId;
    private String status; // ACCEPTED, REFUSED, CANCELLED
    private BigDecimal amount;
    private String currency;
    private String paymentMethod;
    private String operatorId;
    private String errorMessage;

    public boolean isPaymentSuccessful() {
        return success && "ACCEPTED".equalsIgnoreCase(status);
    }
}
