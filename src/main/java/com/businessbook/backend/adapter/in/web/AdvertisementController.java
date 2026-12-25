package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.support.WebLinks;
import com.businessbook.backend.adapter.out.persistence.advertisement.AdvertisementEntity;
import com.businessbook.backend.adapter.out.persistence.advertisement.AdvertisementR2dbcRepository;
import com.businessbook.backend.application.billing.AdCampaignService;
import com.businessbook.backend.domain.billing.BillingCatalog;
import com.businessbook.backend.infrastructure.kernel.KernelPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class AdvertisementController {

    private final AdvertisementR2dbcRepository advertisementRepository;
    private final AdCampaignService adCampaignService;

    /**
     * Get a random active advertisement for visitors (public endpoint)
     */
    @GetMapping("/public/ads/random")
    public Mono<ResponseEntity<AdResponse>> getRandomAd() {
        return advertisementRepository.findRandomActiveAd()
                .flatMap(ad -> advertisementRepository.incrementImpressions(ad.getId())
                        .thenReturn(ad))
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.noContent().build());
    }

    /**
     * Get active advertisements for a specific slot
     */
    @GetMapping("/ads/slot/{slot}")
    public Flux<AdResponse> getAdsBySlot(
            @PathVariable String slot,
            @RequestParam(defaultValue = "1") int limit) {
        return advertisementRepository.findActiveAdsBySlot(slot)
                .take(limit)
                .flatMap(ad -> advertisementRepository.incrementImpressions(ad.getId())
                        .thenReturn(ad))
                .map(this::toResponse);
    }

    /**
     * Track ad click
     */
    @PostMapping("/public/ads/{id}/click")
    public Mono<ResponseEntity<Void>> trackClick(@PathVariable UUID id) {
        return advertisementRepository.incrementClicks(id)
                .then(Mono.just(ResponseEntity.ok().<Void>build()));
    }

    /**
     * Get ads for an organization (owner only)
     */
    @GetMapping("/organizations/{orgId}/ads")
    public Flux<AdResponse> getOrganizationAds(@PathVariable UUID orgId) {
        return advertisementRepository.findByOrganizationId(orgId)
                .map(this::toResponse);
    }

    /**
     * Lance une campagne payante : calcule le montant côté serveur, initie l'encaissement et crée
     * la campagne en attente. Elle ne sera diffusée qu'une fois le paiement confirmé.
     * POST /api/organizations/{orgId}/ads/checkout
     */
    @PostMapping("/organizations/{orgId}/ads/checkout")
    @PreAuthorize("isAuthenticated()")
    public Mono<ResponseEntity<AdCheckoutResponse>> checkoutAd(
            @PathVariable UUID orgId,
            @RequestBody AdCheckoutRequest request) {

        BillingCatalog.AdPlacement placement = BillingCatalog.AdPlacement.from(request.placement())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Emplacement inconnu : " + request.placement()));

        KernelPaymentService.Method method;
        try {
            method = request.method() == null || request.method().isBlank()
                    ? KernelPaymentService.Method.MOBILE_MONEY
                    : KernelPaymentService.Method.valueOf(request.method().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Moyen de paiement inconnu : " + request.method());
        }

        var draft = new AdCampaignService.CampaignDraft(
                request.title(), request.description(), request.imageUrl(), WebLinks.site(request.targetUrl()));

        return adCampaignService
                .checkout(orgId, draft, placement, request.days(), method, request.payerReference())
                .map(result -> ResponseEntity.status(HttpStatus.CREATED).body(new AdCheckoutResponse(
                        result.advertisement().getId(),
                        result.advertisement().getPaymentOrderId(),
                        result.redirectUrl(),
                        result.paymentStatus().name(),
                        result.quote().totalPrice(),
                        BillingCatalog.CURRENCY)))
                // Durée hors catalogue : erreur du client, pas du serveur
                .onErrorMap(IllegalArgumentException.class,
                        e -> new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()));
    }

    /**
     * Confirme le paiement d'une campagne au retour du fournisseur et lance sa diffusion.
     * POST /api/organizations/{orgId}/ads/confirm/{paymentOrderId}
     */
    @PostMapping("/organizations/{orgId}/ads/confirm/{paymentOrderId}")
    @PreAuthorize("isAuthenticated()")
    public Mono<ResponseEntity<AdResponse>> confirmAd(
            @PathVariable UUID orgId,
            @PathVariable UUID paymentOrderId) {
        return adCampaignService.confirm(orgId, paymentOrderId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /**
     * Update an advertisement
     */
    @PutMapping("/organizations/{orgId}/ads/{adId}")
    public Mono<ResponseEntity<AdResponse>> updateAd(
            @PathVariable UUID orgId,
            @PathVariable UUID adId,
            @RequestBody UpdateAdRequest request) {
        return advertisementRepository.findById(adId)
                .filter(ad -> ad.getOrganizationId().equals(orgId))
                .map(ad -> {
                    if (request.title() != null)
                        ad.setTitle(request.title());
                    if (request.description() != null)
                        ad.setDescription(request.description());
                    if (request.imageUrl() != null)
                        ad.setImageUrl(request.imageUrl());
                    if (request.targetUrl() != null)
                        ad.setTargetUrl(WebLinks.site(request.targetUrl()));
                    if (request.isActive() != null) {
                        // Mettre en pause est libre ; relancer suppose une campagne payée
                        if (request.isActive() && !KernelPaymentService.Status.SUCCESS.name().equals(ad.getPaymentStatus())) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette campagne n'est pas payée");
                        }
                        ad.setIsActive(request.isActive());
                    }
                    ad.setUpdatedAt(Instant.now());
                    return ad;
                })
                .flatMap(advertisementRepository::save)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /**
     * Delete an advertisement
     */
    @DeleteMapping("/organizations/{orgId}/ads/{adId}")
    public Mono<ResponseEntity<Void>> deleteAd(@PathVariable UUID orgId, @PathVariable UUID adId) {
        return advertisementRepository.findById(adId)
                .filter(ad -> ad.getOrganizationId().equals(orgId))
                .flatMap(ad -> advertisementRepository.delete(ad).thenReturn(ResponseEntity.noContent().<Void>build()))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    private AdResponse toResponse(AdvertisementEntity entity) {
        return new AdResponse(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getImageUrl(),
                entity.getTargetUrl(),
                entity.getAdType(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getIsActive(),
                entity.getPaymentStatus(),
                entity.getImpressions(),
                entity.getClicks());
    }

    /** Achat d'une campagne : le client choisit un emplacement et une durée, jamais un prix. */
    public record AdCheckoutRequest(
            String title,
            String description,
            String imageUrl,
            String targetUrl,
            String placement,
            int days,
            String method,
            String payerReference) {
    }

    public record AdCheckoutResponse(
            UUID advertisementId,
            UUID paymentOrderId,
            String redirectUrl,
            String status,
            BigDecimal amount,
            String currency) {
    }

    public record UpdateAdRequest(
            String title,
            String description,
            String imageUrl,
            String targetUrl,
            Boolean isActive) {
    }

    public record AdResponse(
            UUID id,
            UUID organizationId,
            String title,
            String description,
            String imageUrl,
            String targetUrl,
            String adType,
            Instant startDate,
            Instant endDate,
            Boolean isActive,
            String paymentStatus,
            Long impressions,
            Long clicks) {
    }
}
