package com.businessbook.backend.infrastructure.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for CinetPay payment initiation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CinetPayInitResponse {
    private boolean success;
    private String paymentUrl;
    private String paymentToken;
    private String transactionId;
    private String errorMessage;
}
