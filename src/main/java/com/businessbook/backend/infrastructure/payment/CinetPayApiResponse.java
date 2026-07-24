package com.businessbook.backend.infrastructure.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * CinetPay API response wrapper.
 */
@Data
public class CinetPayApiResponse {
    private String code;
    private String message;
    private ApiData data;

    @Data
    public static class ApiData {
        @JsonProperty("payment_url")
        private String paymentUrl;

        @JsonProperty("payment_token")
        private String paymentToken;
    }
}
