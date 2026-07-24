package com.businessbook.backend.infrastructure.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * CinetPay payment check/verify API response.
 */
@Data
public class CinetPayCheckResponse {
    private String code;
    private String message;
    private CheckData data;

    @Data
    public static class CheckData {
        private String status;
        private String amount;
        private String currency;

        @JsonProperty("payment_method")
        private String paymentMethod;

        @JsonProperty("operator_id")
        private String operatorId;

        @JsonProperty("payment_date")
        private String paymentDate;
    }
}
