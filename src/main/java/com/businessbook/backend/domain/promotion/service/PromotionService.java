package com.businessbook.backend.domain.promotion.service;

import com.businessbook.backend.domain.promotion.model.Promotion;
import com.businessbook.backend.domain.promotion.port.in.PromotionUseCase;
import com.businessbook.backend.domain.promotion.port.out.PromotionRepository;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for Promotion operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PromotionService implements PromotionUseCase {

    private final PromotionRepository promotionRepository;

    @Override
    public Mono<Promotion> createPromotion(Promotion promotion) {
        log.info("Creating promotion for organization: {}", promotion.getOrganizationId());
        promotion.setId(UUID.randomUUID());
        promotion.setCreatedAt(Instant.now());
        promotion.setStatus(Promotion.STATUS_DRAFT);
        promotion.setCurrentUses(0);
        promotion.setViewsCount(0);
        promotion.setSavesCount(0);
        promotion.setIsFeatured(false);
        return promotionRepository.save(promotion);
    }

    @Override
    public Mono<Promotion> updatePromotion(UUID id, Promotion update) {
        return promotionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Promotion not found: " + id)))
                .flatMap(existing -> {
                    if (update.getTitle() != null)
                        existing.setTitle(update.getTitle());
                    if (update.getDescription() != null)
                        existing.setDescription(update.getDescription());
                    if (update.getPromoType() != null)
                        existing.setPromoType(update.getPromoType());
                    if (update.getDiscountType() != null)
                        existing.setDiscountType(update.getDiscountType());
                    if (update.getDiscountValue() != null)
                        existing.setDiscountValue(update.getDiscountValue());
                    if (update.getPromoCode() != null)
                        existing.setPromoCode(update.getPromoCode());
                    if (update.getImageUrl() != null)
                        existing.setImageUrl(update.getImageUrl());
                    if (update.getTermsConditions() != null)
                        existing.setTermsConditions(update.getTermsConditions());
                    if (update.getStartDate() != null)
                        existing.setStartDate(update.getStartDate());
                    if (update.getEndDate() != null)
                        existing.setEndDate(update.getEndDate());
                    if (update.getMaxUses() != null)
                        existing.setMaxUses(update.getMaxUses());
                    if (update.getIsFeatured() != null)
                        existing.setIsFeatured(update.getIsFeatured());
                    existing.setUpdatedAt(Instant.now());
                    return promotionRepository.save(existing);
                });
    }

    @Override
    public Mono<Promotion> getPromotionById(UUID id) {
        return promotionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Promotion not found: " + id)));
    }

    @Override
    public Flux<Promotion> getPromotionsByOrganization(UUID organizationId, int page, int size) {
        int offset = page * size;
        return promotionRepository.findByOrganizationId(organizationId, offset, size);
    }

    @Override
    public Flux<Promotion> getActivePromotions(int page, int size) {
        int offset = page * size;
        return promotionRepository.findActive(offset, size);
    }

    @Override
    public Flux<Promotion> getFeaturedPromotions(int limit) {
        return promotionRepository.findFeatured(limit);
    }

    @Override
    public Mono<Long> countPromotionsByOrganization(UUID organizationId) {
        return promotionRepository.countByOrganizationId(organizationId);
    }

    @Override
    public Mono<Long> countActivePromotions() {
        return promotionRepository.countActive();
    }

    @Override
    public Mono<Promotion> activatePromotion(UUID id) {
        return promotionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Promotion not found: " + id)))
                .flatMap(promo -> {
                    promo.setStatus(Promotion.STATUS_ACTIVE);
                    promo.setUpdatedAt(Instant.now());
                    return promotionRepository.save(promo);
                });
    }

    @Override
    public Mono<Promotion> pausePromotion(UUID id) {
        return promotionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Promotion not found: " + id)))
                .flatMap(promo -> {
                    promo.setStatus(Promotion.STATUS_PAUSED);
                    promo.setUpdatedAt(Instant.now());
                    return promotionRepository.save(promo);
                });
    }

    @Override
    public Mono<Boolean> redeemPromotion(UUID id, String promoCode) {
        return promotionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Promotion not found: " + id)))
                .flatMap(promo -> {
                    if (!promo.canRedeem()) {
                        return Mono.error(new BusinessException("Promotion is not redeemable"));
                    }
                    if (promo.getPromoCode() != null && !promo.getPromoCode().equalsIgnoreCase(promoCode)) {
                        return Mono.error(new BusinessException("Invalid promo code"));
                    }
                    return promotionRepository.incrementUseCount(id)
                            .thenReturn(true);
                });
    }

    @Override
    public Mono<Void> deletePromotion(UUID id) {
        return promotionRepository.deleteById(id);
    }

    @Override
    public Mono<Boolean> validatePromoCode(String promoCode) {
        return promotionRepository.findByPromoCode(promoCode)
                .map(Promotion::canRedeem)
                .defaultIfEmpty(false);
    }

    @Override
    public Flux<Promotion> getPromotionsByOrganization(UUID organizationId, boolean visiblesSeulement, int page, int size) {
        return visiblesSeulement
                ? promotionRepository.findVisibleByOrganizationId(organizationId, page * size, size)
                : getPromotionsByOrganization(organizationId, page, size);
    }

    @Override
    public Mono<Long> countPromotionsByOrganization(UUID organizationId, boolean visiblesSeulement) {
        return visiblesSeulement
                ? promotionRepository.countVisibleByOrganizationId(organizationId)
                : countPromotionsByOrganization(organizationId);
    }

    @Override
    public Flux<Promotion> getPublicPromotions(String categorie, int page, int size) {
        return promotionRepository.findPublic(categorie == null ? "" : categorie.trim(), page * size, size);
    }

    @Override
    public Mono<Long> countPublicPromotions(String categorie) {
        return promotionRepository.countPublic(categorie == null ? "" : categorie.trim());
    }
}
