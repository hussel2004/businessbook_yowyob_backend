package com.businessbook.backend.infrastructure.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request DTO for initiating a CinetPay payment.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CinetPayPaymentRequest {
    private String transactionId;
    private BigDecimal amount;
    private String currency;
    private String description;
    private String customerName;
    private String customerSurname;
    private String customerEmail;
    private String customerPhone;
    private String customerCity;
}
