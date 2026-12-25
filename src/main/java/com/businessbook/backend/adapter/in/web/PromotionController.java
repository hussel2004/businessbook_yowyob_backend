package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CreatePromotionRequest;
import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.dto.PromotionResponse;
import com.businessbook.backend.adapter.in.web.dto.UpdatePromotionRequest;
import com.businessbook.backend.adapter.in.web.support.PromotionPresenter;
import com.businessbook.backend.domain.promotion.model.Promotion;
import com.businessbook.backend.domain.promotion.port.in.PromotionUseCase;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for Promotion operations.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Promotions", description = "Promotion management operations")
public class PromotionController {

        private final PromotionUseCase promotionUseCase;
        private final PromotionPresenter presenter;
        private final OrganizationAccess organizationAccess;

        @PostMapping("/organizations/{organizationId}/promotions")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Create a new promotion")
        public Mono<PromotionResponse> createPromotion(
                        @PathVariable UUID organizationId,
                        @Valid @RequestBody CreatePromotionRequest request) {
                Promotion promotion = Promotion.builder()
                                .organizationId(organizationId)
                                .agencyId(request.getAgencyId())
                                .title(request.getTitle())
                                .description(request.getDescription())
                                .promoType(request.getPromoType())
                                .discountType(request.getDiscountType())
                                .discountValue(request.getDiscountValue())
                                .promoCode(request.getPromoCode())
                                .imageUrl(request.getImageUrl())
                                .termsConditions(request.getTermsConditions())
                                .startDate(request.getStartDate())
                                .endDate(request.getEndDate())
                                .maxUses(request.getMaxUses())
                                .build();
                return promotionUseCase.createPromotion(promotion)
                                .flatMap(presenter::present);
        }

        @GetMapping("/organizations/{organizationId}/promotions")
        @Operation(summary = "List promotions by organization")
        public Mono<PageResponse<PromotionResponse>> getPromotionsByOrganization(
                        @PathVariable UUID organizationId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                // Brouillons, promotions en pause et expirées ne regardent que l'entreprise.
                return organizationAccess.peutGerer(organizationId).flatMap(gere -> page(
                                promotionUseCase.getPromotionsByOrganization(organizationId, !gere, page, size),
                                promotionUseCase.countPromotionsByOrganization(organizationId, !gere), page, size));
        }

        private Mono<PageResponse<PromotionResponse>> page(Flux<Promotion> promotions, Mono<Long> total, int page,
                        int size) {
                return Mono.zip(presenter.present(promotions).collectList(), total)
                                .map(r -> new PageResponse<>(r.getT1(), page, size, r.getT2(),
                                                (int) Math.ceil((double) r.getT2() / Math.max(size, 1))));
        }

        @GetMapping("/promotions")
        @Operation(summary = "List all active promotions")
        public Flux<PromotionResponse> getActivePromotions(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                return presenter.present(promotionUseCase.getActivePromotions(page, size));
        }

        @GetMapping("/promotions/featured")
        @Operation(summary = "List featured promotions")
        public Flux<PromotionResponse> getFeaturedPromotions(
                        @RequestParam(defaultValue = "5") int limit) {
                return presenter.present(promotionUseCase.getFeaturedPromotions(limit));
        }

        @GetMapping("/public/promotions")
        @Operation(summary = "List all active promotions (public, no auth required)")
        public Mono<PageResponse<PromotionResponse>> getPublicActivePromotions(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        @RequestParam(required = false) String category) {
                return page(promotionUseCase.getPublicPromotions(category, page, size),
                                promotionUseCase.countPublicPromotions(category), page, size);
        }

        @GetMapping("/promotions/{id}")
        @Operation(summary = "Get a promotion by ID")
        public Mono<PromotionResponse> getPromotionById(@PathVariable UUID id) {
                // Un brouillon ou une promotion en pause n'existe que pour l'entreprise.
                return promotionUseCase.getPromotionById(id)
                                .filterWhen(promo -> promo.isActive() ? Mono.just(true)
                                                : organizationAccess.peutGerer(promo.getOrganizationId()))
                                .switchIfEmpty(Mono.error(() -> new NotFoundException("Promotion introuvable")))
                                .flatMap(presenter::present);
        }

        @PutMapping("/promotions/{id}")
        @Operation(summary = "Update a promotion")
        public Mono<PromotionResponse> updatePromotion(
                        @PathVariable UUID id,
                        @Valid @RequestBody UpdatePromotionRequest request) {
                Promotion update = Promotion.builder()
                                .title(request.getTitle())
                                .description(request.getDescription())
                                .promoType(request.getPromoType())
                                .discountType(request.getDiscountType())
                                .discountValue(request.getDiscountValue())
                                .promoCode(request.getPromoCode())
                                .imageUrl(request.getImageUrl())
                                .termsConditions(request.getTermsConditions())
                                .startDate(request.getStartDate())
                                .endDate(request.getEndDate())
                                .maxUses(request.getMaxUses())
                                .build();
                return promotionUseCase.updatePromotion(id, update)
                                .flatMap(presenter::present);
        }

        @PostMapping("/promotions/{id}/activate")
        @Operation(summary = "Activate a promotion")
        public Mono<PromotionResponse> activatePromotion(@PathVariable UUID id) {
                return promotionUseCase.activatePromotion(id)
                                .flatMap(presenter::present);
        }

        @PostMapping("/promotions/{id}/pause")
        @Operation(summary = "Pause a promotion")
        public Mono<PromotionResponse> pausePromotion(@PathVariable UUID id) {
                return promotionUseCase.pausePromotion(id)
                                .flatMap(presenter::present);
        }

        @PostMapping("/promotions/{id}/redeem")
        @Operation(summary = "Count one use of a promotion (business only)")
        public Mono<PromotionResponse> countUse(@PathVariable UUID id) {
                return promotionUseCase.countUse(id)
                                .flatMap(presenter::present);
        }

        @GetMapping("/promotions/validate")
        @Operation(summary = "Validate a promo code")
        public Mono<Boolean> validatePromoCode(@RequestParam String code) {
                return promotionUseCase.validatePromoCode(code);
        }

        @DeleteMapping("/promotions/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete a promotion")
        public Mono<Void> deletePromotion(@PathVariable UUID id) {
                return promotionUseCase.deletePromotion(id);
        }
}
