package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.out.persistence.billing.BoostSubscriptionEntity;
import com.businessbook.backend.application.billing.BoostSubscriptionService;
import com.businessbook.backend.domain.billing.BillingCatalog;
import com.businessbook.backend.infrastructure.kernel.KernelPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Tarifs et abonnements Boost.
 *
 * <p>Le catalogue est exposé en lecture pour que le frontend affiche les prix, mais aucun montant
 * n'est accepté en entrée : le client choisit une formule, le serveur en déduit le montant.
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Billing", description = "Tarifs, abonnement Boost et paiement des publicités")
public class BillingController {

    private final BoostSubscriptionService boostService;

    /**
     * Catalogue tarifaire — public : les prix sont une information commerciale, affichée avant
     * toute authentification.
     */
    @GetMapping("/public/billing/catalog")
    @Operation(summary = "Catalogue tarifaire", description = "Formules Boost et tarifs publicitaires")
    public Mono<CatalogResponse> getCatalog() {
        List<BoostPlanResponse> plans = Arrays.stream(BillingCatalog.BoostPlan.values())
                .map(p -> new BoostPlanResponse(
                        p.name(),
                        p.months(),
                        p.totalPrice(),
                        p.discountPercent(),
                        p.totalPrice().divide(BigDecimal.valueOf(p.months()), 0, java.math.RoundingMode.HALF_UP)))
                .toList();

        List<AdPlacementResponse> placements = Arrays.stream(BillingCatalog.AdPlacement.values())
                .map(p -> new AdPlacementResponse(p.name(), p.dailyRate(), p.visibilityLevel()))
                .toList();

        List<AdDurationResponse> durations = BillingCatalog.AD_DURATIONS.stream()
                .map(d -> new AdDurationResponse(d.days(), d.discountPercent()))
                .toList();

        return Mono.just(new CatalogResponse(BillingCatalog.CURRENCY, plans, placements, durations));
    }

    /** Abonnement Boost courant d'une organisation. */
    @GetMapping("/organizations/{orgId}/boost")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Abonnement Boost", description = "Abonnement courant de l'organisation")
    public Mono<ResponseEntity<BoostSubscriptionResponse>> getBoost(@PathVariable UUID orgId) {
        return boostService.getLatestSubscription(orgId)
                .flatMap(this::presenter)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.noContent().build());
    }

    /**
     * Démarre un abonnement Boost. Renvoie l'URL de paiement du fournisseur vers laquelle
     * rediriger l'utilisateur ; l'abonnement reste en attente jusqu'à confirmation.
     */
    @PostMapping("/organizations/{orgId}/boost/checkout")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Souscrire au Boost", description = "Initie l'encaissement et renvoie l'URL de paiement")
    public Mono<ResponseEntity<CheckoutResponse>> checkoutBoost(
            @PathVariable UUID orgId,
            @RequestBody BoostCheckoutRequest request) {

        BillingCatalog.BoostPlan plan = BillingCatalog.BoostPlan.from(request.plan())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Formule inconnue : " + request.plan()));

        KernelPaymentService.Method method = parseMethod(request.method());

        return boostService.checkout(orgId, plan, method, request.payerReference())
                .map(result -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(new CheckoutResponse(
                                result.subscription().getPaymentOrderId(),
                                result.redirectUrl(),
                                result.paymentStatus().name(),
                                result.subscription().getAmountPaid(),
                                BillingCatalog.CURRENCY)));
    }

    /**
     * Confirme l'abonnement au retour du fournisseur. Le statut est relu auprès du fournisseur par
     * le kernel — la confirmation ne repose jamais sur ce que déclare le client.
     */
    @PostMapping("/organizations/{orgId}/boost/confirm/{paymentOrderId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Confirmer le paiement du Boost", description = "Relit le statut auprès du fournisseur et active l'abonnement")
    public Mono<ResponseEntity<BoostSubscriptionResponse>> confirmBoost(
            @PathVariable UUID orgId,
            @PathVariable UUID paymentOrderId) {
        return boostService.confirm(orgId, paymentOrderId)
                .flatMap(this::presenter)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /** Un renouvellement en attente de paiement n'efface pas la période déjà payée. */
    private Mono<BoostSubscriptionResponse> presenter(BoostSubscriptionEntity sub) {
        return boostService.getActiveSubscription(sub.getOrganizationId())
                .map(actif -> BoostSubscriptionResponse.from(sub, actif.getExpiresAt()))
                .defaultIfEmpty(BoostSubscriptionResponse.from(sub, null));
    }

    private KernelPaymentService.Method parseMethod(String value) {
        if (value == null || value.isBlank()) {
            return KernelPaymentService.Method.MOBILE_MONEY;
        }
        try {
            return KernelPaymentService.Method.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Moyen de paiement inconnu : " + value);
        }
    }

    // ============================
    // DTOs
    // ============================

    public record BoostCheckoutRequest(String plan, String method, String payerReference) {
    }

    public record CheckoutResponse(
            UUID paymentOrderId,
            String redirectUrl,
            String status,
            BigDecimal amount,
            String currency) {
    }

    public record BoostPlanResponse(
            String plan,
            int months,
            BigDecimal totalPrice,
            int discountPercent,
            BigDecimal monthlyEquivalent) {
    }

    public record AdPlacementResponse(String placement, BigDecimal dailyRate, int visibilityLevel) {
    }

    public record AdDurationResponse(int days, int discountPercent) {
    }

    public record CatalogResponse(
            String currency,
            List<BoostPlanResponse> boostPlans,
            List<AdPlacementResponse> adPlacements,
            List<AdDurationResponse> adDurations) {
    }

    public record BoostSubscriptionResponse(
            UUID id,
            UUID organizationId,
            String billingCycle,
            BigDecimal amountPaid,
            String currency,
            String status,
            boolean active,
            Instant startedAt,
            Instant expiresAt,
            /** À confirmer tant que le paiement est en attente */
            UUID paymentOrderId,
            /** Fin de la mise en avant déjà payée, null si aucune n'est en cours */
            Instant activeUntil) {

        static BoostSubscriptionResponse from(BoostSubscriptionEntity e, Instant activeUntil) {
            return new BoostSubscriptionResponse(
                    e.getId(),
                    e.getOrganizationId(),
                    e.getBillingCycle(),
                    e.getAmountPaid(),
                    e.getCurrency(),
                    e.getStatus(),
                    e.isCurrentlyActive(),
                    e.getStartedAt(),
                    e.getExpiresAt(),
                    e.getPaymentOrderId(),
                    activeUntil);
        }
    }
}
