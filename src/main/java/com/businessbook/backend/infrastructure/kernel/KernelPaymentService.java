package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Encaissements via l'API de paiement du kernel ({@code RT-comops-payment-core}).
 *
 * <p>L'API est strictement service-à-service : l'identité vient de X-Client-Id/X-Api-Key (déjà
 * portés par {@code kernelClient}) et le tenant de X-Tenant-Id, qu'on lit sur le JWT de
 * l'utilisateur courant. Le frontend n'appelle donc jamais le kernel directement.
 *
 * <p>Le paiement est asynchrone : l'initiation renvoie un ordre {@code PENDING} accompagné d'une
 * {@code redirectUrl} vers le fournisseur (MyCoolPay). Le statut définitif s'obtient ensuite par
 * {@link #refreshOrder(UUID)} — le kernel relit alors l'état auprès du fournisseur — ou via le
 * webhook qu'il expose.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KernelPaymentService {

    @Qualifier("kernelClient")
    private final WebClient kernelClient;

    /** Fournisseurs supportés par le kernel. */
    public enum Provider {
        MYCOOLPAY,
        STRIPE
    }

    /** Moyens de paiement supportés par le kernel. */
    public enum Method {
        MOBILE_MONEY,
        CARD
    }

    /** Cycle de vie d'un encaissement côté kernel. */
    public enum Status {
        PENDING,
        SUCCESS,
        FAILED,
        CANCELLED;

        public static Status from(String value) {
            if (value == null) {
                return PENDING;
            }
            try {
                return valueOf(value.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("Statut de paiement inconnu renvoyé par le kernel : {}", value);
                return PENDING;
            }
        }
    }

    /**
     * Demande d'encaissement.
     *
     * @param serviceCode    usage métier libre (BOOST, ADVERTISEMENT...)
     * @param idempotencyKey clé métier unique ; un rejeu identique retourne le même ordre, une
     *                       réutilisation avec d'autres paramètres est rejetée par le kernel
     * @param payerReference numéro Mobile Money ou référence payeur selon le fournisseur
     * @param callbackUrl    webhook public ; les adresses privées sont rejetées (anti-SSRF)
     */
    public record PaymentRequest(
            String serviceCode,
            String idempotencyKey,
            BigDecimal amount,
            String currency,
            Provider provider,
            Method method,
            String payerReference,
            String description,
            String callbackUrl) {
    }

    /** Ordre d'encaissement tel que renvoyé par le kernel. */
    public record PaymentOrder(
            UUID id,
            BigDecimal amount,
            String currency,
            String provider,
            String method,
            Status status,
            String providerReference,
            String redirectUrl) {
    }

    /**
     * Initie un encaissement. Le montant doit avoir été calculé par le serveur — ne jamais
     * relayer une valeur venue du client.
     */
    public Mono<PaymentOrder> initiate(PaymentRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("serviceCode", request.serviceCode());
        body.put("idempotencyKey", request.idempotencyKey());
        body.put("amount", request.amount());
        body.put("currency", request.currency());
        body.put("provider", request.provider().name());
        body.put("method", request.method().name());
        if (request.payerReference() != null) {
            body.put("payerReference", request.payerReference());
        }
        if (request.description() != null) {
            body.put("description", request.description());
        }
        // Le kernel rejette les URL privées : on n'envoie le callback que s'il est exploitable.
        if (isPubliclyReachable(request.callbackUrl())) {
            body.put("callbackUrl", request.callbackUrl());
        }

        return tenantId().flatMap(tenant -> kernelClient.post()
                .uri("/api/payments/orders")
                .header("X-Tenant-Id", tenant.toString())
                .bodyValue(body)
                .retrieve()
                .bodyToMono(PaymentOrderWrapper.class)
                .map(w -> toOrder(w.data()))
                .doOnSuccess(o -> log.info("Encaissement initié {} — {} {} — statut {}",
                        o.id(), o.amount(), o.currency(), o.status()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError));
    }

    /** Relit un encaissement sans interroger le fournisseur. */
    public Mono<PaymentOrder> getOrder(UUID orderId) {
        return tenantId().flatMap(tenant -> kernelClient.get()
                .uri("/api/payments/orders/{id}", orderId)
                .header("X-Tenant-Id", tenant.toString())
                .retrieve()
                .bodyToMono(PaymentOrderWrapper.class)
                .map(w -> toOrder(w.data()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError));
    }

    /**
     * Force le kernel à relire le statut auprès du fournisseur. C'est l'appel à utiliser au retour
     * de l'utilisateur depuis la page de paiement : le statut annoncé par le fournisseur n'est
     * jamais considéré comme une preuve par le kernel.
     */
    public Mono<PaymentOrder> refreshOrder(UUID orderId) {
        return tenantId().flatMap(tenant -> kernelClient.post()
                .uri("/api/payments/orders/{id}/refresh", orderId)
                .header("X-Tenant-Id", tenant.toString())
                .retrieve()
                .bodyToMono(PaymentOrderWrapper.class)
                .map(w -> toOrder(w.data()))
                .doOnSuccess(o -> log.info("Encaissement {} rafraîchi — statut {}", o.id(), o.status()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError));
    }

    /**
     * Tenant de l'utilisateur courant, lu sur le claim {@code tid} du JWT kernel. Le paiement est
     * toujours déclenché par une action utilisateur authentifiée.
     */
    private Mono<UUID> tenantId() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getPrincipal())
                .cast(AuthenticatedUser.class)
                .mapNotNull(AuthenticatedUser::getTenantId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Session requise pour initier un paiement")));
    }

    private boolean isPubliclyReachable(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        String lower = url.toLowerCase();
        return lower.startsWith("https://")
                && !lower.contains("localhost")
                && !lower.contains("127.0.0.1")
                && !lower.contains("://192.168.")
                && !lower.contains("://10.")
                && !lower.contains(".local");
    }

    private PaymentOrder toOrder(PaymentOrderData data) {
        if (data == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Réponse de paiement vide renvoyée par le kernel");
        }
        return new PaymentOrder(
                UUID.fromString(data.id()),
                data.amount(),
                data.currency(),
                data.provider(),
                data.method(),
                Status.from(data.status()),
                data.providerReference(),
                data.redirectUrl());
    }

    private Throwable mapKernelError(WebClientResponseException ex) {
        log.error("Erreur paiement kernel {} : {}", ex.getStatusCode(), ex.getResponseBodyAsString());
        return new ResponseStatusException(
                HttpStatus.valueOf(ex.getStatusCode().value()),
                ex.getResponseBodyAsString());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaymentOrderWrapper(boolean success, PaymentOrderData data, String message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaymentOrderData(
            String id,
            BigDecimal amount,
            String currency,
            String provider,
            String method,
            String status,
            String providerReference,
            String redirectUrl) {
    }
}
