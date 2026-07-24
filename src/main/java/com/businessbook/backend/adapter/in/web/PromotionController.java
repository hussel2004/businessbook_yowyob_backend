package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CreatePromotionRequest;
import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.dto.PromotionResponse;
import com.businessbook.backend.adapter.in.web.dto.RedeemPromotionRequest;
import com.businessbook.backend.adapter.in.web.dto.UpdatePromotionRequest;
import com.businessbook.backend.domain.promotion.model.Promotion;
import com.businessbook.backend.domain.promotion.port.in.PromotionUseCase;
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
                                .map(this::toResponse);
        }

        @GetMapping("/organizations/{organizationId}/promotions")
        @Operation(summary = "List promotions by organization")
        public Mono<PageResponse<PromotionResponse>> getPromotionsByOrganization(
                        @PathVariable UUID organizationId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                return Mono.zip(
                                promotionUseCase.getPromotionsByOrganization(organizationId, page, size)
                                                .map(this::toResponse)
                                                .collectList(),
                                promotionUseCase.countPromotionsByOrganization(organizationId))
                                .map(tuple -> new PageResponse<>(
                                                tuple.getT1(),
                                                page,
                                                size,
                                                tuple.getT2(),
                                                (int) Math.ceil((double) tuple.getT2() / size)));
        }

        @GetMapping("/promotions")
        @Operation(summary = "List all active promotions")
        public Flux<PromotionResponse> getActivePromotions(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                return promotionUseCase.getActivePromotions(page, size)
                                .map(this::toResponse);
        }

        @GetMapping("/promotions/featured")
        @Operation(summary = "List featured promotions")
        public Flux<PromotionResponse> getFeaturedPromotions(
                        @RequestParam(defaultValue = "5") int limit) {
                return promotionUseCase.getFeaturedPromotions(limit)
                                .map(this::toResponse);
        }

        @GetMapping("/public/promotions")
        @Operation(summary = "List all active promotions (public, no auth required)")
        public Mono<PageResponse<PromotionResponse>> getPublicActivePromotions(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        @RequestParam(required = false) String category) {
                return Mono.zip(
                                promotionUseCase.getActivePromotions(page, size)
                                                .map(this::toResponse)
                                                .collectList(),
                                promotionUseCase.countActivePromotions())
                                .map(tuple -> new PageResponse<>(
                                                tuple.getT1(),
                                                page,
                                                size,
                                                tuple.getT2(),
                                                (int) Math.ceil((double) tuple.getT2() / size)));
        }

        @GetMapping("/promotions/{id}")
        @Operation(summary = "Get a promotion by ID")
        public Mono<PromotionResponse> getPromotionById(@PathVariable UUID id) {
                return promotionUseCase.getPromotionById(id)
                                .map(this::toResponse);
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
                                .isFeatured(request.getIsFeatured())
                                .build();
                return promotionUseCase.updatePromotion(id, update)
                                .map(this::toResponse);
        }

        @PostMapping("/promotions/{id}/activate")
        @Operation(summary = "Activate a promotion")
        public Mono<PromotionResponse> activatePromotion(@PathVariable UUID id) {
                return promotionUseCase.activatePromotion(id)
                                .map(this::toResponse);
        }

        @PostMapping("/promotions/{id}/pause")
        @Operation(summary = "Pause a promotion")
        public Mono<PromotionResponse> pausePromotion(@PathVariable UUID id) {
                return promotionUseCase.pausePromotion(id)
                                .map(this::toResponse);
        }

        @PostMapping("/promotions/{id}/redeem")
        @Operation(summary = "Redeem a promotion")
        public Mono<Boolean> redeemPromotion(
                        @PathVariable UUID id,
                        @Valid @RequestBody RedeemPromotionRequest request) {
                return promotionUseCase.redeemPromotion(id, request.getPromoCode());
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

        private PromotionResponse toResponse(Promotion promotion) {
                return PromotionResponse.builder()
                                .id(promotion.getId())
                                .organizationId(promotion.getOrganizationId())
                                .agencyId(promotion.getAgencyId())
                                .title(promotion.getTitle())
                                .description(promotion.getDescription())
                                .promoType(promotion.getPromoType())
                                .discountType(promotion.getDiscountType())
                                .discountValue(promotion.getDiscountValue())
                                .promoCode(promotion.getPromoCode())
                                .imageUrl(promotion.getImageUrl())
                                .termsConditions(promotion.getTermsConditions())
                                .startDate(promotion.getStartDate())
                                .endDate(promotion.getEndDate())
                                .maxUses(promotion.getMaxUses())
                                .currentUses(promotion.getCurrentUses())
                                .status(promotion.getStatus())
                                .isFeatured(promotion.getIsFeatured())
                                .isRedeemable(promotion.canRedeem())
                                .viewsCount(promotion.getViewsCount())
                                .savesCount(promotion.getSavesCount())
                                .createdAt(promotion.getCreatedAt())
                                .updatedAt(promotion.getUpdatedAt())
                                .build();
        }
}
