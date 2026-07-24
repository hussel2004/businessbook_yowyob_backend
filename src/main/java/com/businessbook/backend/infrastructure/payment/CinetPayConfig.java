package com.businessbook.backend.infrastructure.payment;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for CinetPay integration.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "cinetpay")
public class CinetPayConfig {
    private String apiKey;
    private String siteId;
    private String secretKey;
    private String notifyUrl;
    private String returnUrl;
    private String cancelUrl;
    private String mode; // SANDBOX or PRODUCTION

    public String getBaseUrl() {
        return "https://api-checkout.cinetpay.com/v2";
    }
}
