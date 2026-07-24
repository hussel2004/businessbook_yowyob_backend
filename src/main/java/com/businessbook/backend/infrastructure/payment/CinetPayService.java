package com.businessbook.backend.infrastructure.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service for CinetPay payment integration.
 * Supports Mobile Money (MTN, Orange) and card payments.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CinetPayService {

    private final CinetPayConfig config;
    private final WebClient.Builder webClientBuilder;

    /**
     * Initiate a payment with CinetPay.
     * Returns the payment URL where user should be redirected.
     */
    public Mono<CinetPayInitResponse> initiatePayment(CinetPayPaymentRequest request) {
        WebClient client = webClientBuilder.baseUrl(config.getBaseUrl()).build();

        Map<String, Object> body = new HashMap<>();
        body.put("apikey", config.getApiKey());
        body.put("site_id", config.getSiteId());
        body.put("transaction_id", request.getTransactionId());
        body.put("amount", request.getAmount().intValue());
        body.put("currency", request.getCurrency());
        body.put("description", request.getDescription());
        body.put("notify_url", config.getNotifyUrl());
        body.put("return_url", config.getReturnUrl());
        body.put("cancel_url", config.getCancelUrl());
        body.put("channels", "ALL"); // MOBILE_MONEY, CREDIT_CARD, or ALL

        // Customer info
        body.put("customer_name", request.getCustomerName());
        body.put("customer_surname", request.getCustomerSurname());
        body.put("customer_email", request.getCustomerEmail());
        body.put("customer_phone_number", request.getCustomerPhone());
        body.put("customer_address", "Cameroun");
        body.put("customer_city", request.getCustomerCity() != null ? request.getCustomerCity() : "Douala");
        body.put("customer_country", "CM");

        log.info("Initiating CinetPay payment: transactionId={}, amount={} {}",
                request.getTransactionId(), request.getAmount(), request.getCurrency());

        return client.post()
                .uri("/payment")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(CinetPayApiResponse.class)
                .map(response -> {
                    if ("00".equals(response.getCode())) {
                        log.info("CinetPay payment initiated successfully: {}", response.getData().getPaymentUrl());
                        return CinetPayInitResponse.builder()
                                .success(true)
                                .paymentUrl(response.getData().getPaymentUrl())
                                .paymentToken(response.getData().getPaymentToken())
                                .transactionId(request.getTransactionId())
                                .build();
                    } else {
                        log.error("CinetPay payment initiation failed: {} - {}", response.getCode(),
                                response.getMessage());
                        return CinetPayInitResponse.builder()
                                .success(false)
                                .errorMessage(response.getMessage())
                                .transactionId(request.getTransactionId())
                                .build();
                    }
                })
                .onErrorResume(e -> {
                    log.error("CinetPay API error: {}", e.getMessage());
                    return Mono.just(CinetPayInitResponse.builder()
                            .success(false)
                            .errorMessage("Erreur de connexion au service de paiement")
                            .transactionId(request.getTransactionId())
                            .build());
                });
    }

    /**
     * Verify a payment status with CinetPay.
     */
    public Mono<CinetPayVerifyResponse> verifyPayment(String transactionId) {
        WebClient client = webClientBuilder.baseUrl(config.getBaseUrl()).build();

        Map<String, Object> body = new HashMap<>();
        body.put("apikey", config.getApiKey());
        body.put("site_id", config.getSiteId());
        body.put("transaction_id", transactionId);

        log.info("Verifying CinetPay payment: transactionId={}", transactionId);

        return client.post()
                .uri("/payment/check")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(CinetPayCheckResponse.class)
                .map(response -> {
                    if ("00".equals(response.getCode())) {
                        var data = response.getData();
                        return CinetPayVerifyResponse.builder()
                                .success(true)
                                .transactionId(transactionId)
                                .status(data.getStatus())
                                .amount(new BigDecimal(data.getAmount()))
                                .currency(data.getCurrency())
                                .paymentMethod(data.getPaymentMethod())
                                .operatorId(data.getOperatorId())
                                .build();
                    } else {
                        return CinetPayVerifyResponse.builder()
                                .success(false)
                                .transactionId(transactionId)
                                .errorMessage(response.getMessage())
                                .build();
                    }
                })
                .onErrorResume(e -> {
                    log.error("CinetPay verify error: {}", e.getMessage());
                    return Mono.just(CinetPayVerifyResponse.builder()
                            .success(false)
                            .transactionId(transactionId)
                            .errorMessage("Erreur de vérification du paiement")
                            .build());
                });
    }

    /**
     * Validate webhook signature from CinetPay.
     */
    public boolean validateWebhookSignature(String transactionId, String amount, String signature) {
        // CinetPay webhook signature validation
        // signature = md5(transaction_id + amount + secret_key)
        String expectedSignature = md5(transactionId + amount + config.getSecretKey());
        return expectedSignature.equalsIgnoreCase(signature);
    }

    private String md5(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
