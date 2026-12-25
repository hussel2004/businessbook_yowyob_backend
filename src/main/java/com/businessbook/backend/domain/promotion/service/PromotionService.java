package com.businessbook.backend.domain.promotion.service;

import com.businessbook.backend.domain.promotion.model.Promotion;
import com.businessbook.backend.domain.promotion.port.in.PromotionUseCase;
import com.businessbook.backend.domain.promotion.port.out.PromotionRepository;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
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
        promotion.setDescription(texte(promotion.getDescription()));
        promotion.setPromoCode(texte(promotion.getPromoCode()));
        promotion.setImageUrl(texte(promotion.getImageUrl()));
        promotion.setTermsConditions(texte(promotion.getTermsConditions()));
        return Mono.fromCallable(() -> verifier(promotion)).flatMap(promotionRepository::save);
    }

    @Override
    public Mono<Promotion> updatePromotion(UUID id, Promotion update) {
        return promotionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Promotion not found: " + id)))
                .flatMap(existing -> {
                    if (update.getTitle() != null)
                        existing.setTitle(update.getTitle());
                    existing.setDescription(texte(update.getDescription(), existing.getDescription()));
                    existing.setPromoCode(texte(update.getPromoCode(), existing.getPromoCode()));
                    existing.setImageUrl(texte(update.getImageUrl(), existing.getImageUrl()));
                    existing.setTermsConditions(texte(update.getTermsConditions(), existing.getTermsConditions()));
                    if (update.getPromoType() != null)
                        existing.setPromoType(update.getPromoType());
                    if (update.getDiscountType() != null) {
                        existing.setDiscountType(update.getDiscountType());
                        existing.setDiscountValue(update.getDiscountValue());
                    } else if (update.getDiscountValue() != null) {
                        existing.setDiscountValue(update.getDiscountValue());
                    }
                    if (update.getStartDate() != null)
                        existing.setStartDate(update.getStartDate());
                    if (update.getEndDate() != null)
                        existing.setEndDate(update.getEndDate());
                    if (update.getMaxUses() != null)
                        existing.setMaxUses(update.getMaxUses());
                    existing.setUpdatedAt(Instant.now());
                    return promotionRepository.save(verifier(existing));
                });
    }

    /** Un champ absent ne change pas ; un texte vide efface. */
    private static String texte(String nouveau, String ancien) {
        return nouveau == null ? ancien : nouveau.isBlank() ? null : nouveau.trim();
    }

    private static String texte(String valeur) {
        return texte(valeur, null);
    }

    /** Refuse une promotion qu'un client ne pourrait pas comprendre ou qui ne s'afficherait jamais. */
    private static Promotion verifier(Promotion p) {
        BigDecimal reduction = p.getDiscountValue();
        boolean positive = reduction != null && reduction.signum() > 0;
        if (p.getTitle() == null || p.getTitle().isBlank()) {
            throw invalide("Donnez un titre à la promotion.");
        }
        if (p.getStartDate() != null && p.getEndDate() != null && !p.getEndDate().isAfter(p.getStartDate())) {
            throw invalide("La fin de la promotion doit venir après son début.");
        }
        if (Promotion.DISCOUNT_PERCENTAGE.equals(p.getDiscountType())
                && (!positive || reduction.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw invalide("Une réduction en pourcentage va de 1 à 100.");
        }
        if (Promotion.DISCOUNT_FIXED.equals(p.getDiscountType()) && !positive) {
            throw invalide("Indiquez le montant de la réduction.");
        }
        if (p.getDiscountType() == null || p.getDiscountType().isBlank()) {
            p.setDiscountType(null);
            p.setDiscountValue(null);
        }
        if (p.getMaxUses() != null && p.getMaxUses() <= 0) {
            p.setMaxUses(null);
        }
        return p;
    }

    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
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
    public Mono<Promotion> countUse(UUID id) {
        return getPromotionById(id)
                .filter(Promotion::canRedeem)
                .flatMap(promo -> promotionRepository.incrementUseCount(id))
                .filter(lignes -> lignes > 0)
                .switchIfEmpty(Mono.error(() -> new BusinessException("Cette promotion n'est pas utilisable en ce moment.",
                        HttpStatus.CONFLICT, "PROMOTION_UNAVAILABLE")))
                .flatMap(lignes -> getPromotionById(id));
    }

    @Override
    public Mono<Void> deletePromotion(UUID id) {
        return promotionRepository.deleteById(id);
    }

    @Override
    public Mono<Boolean> validatePromoCode(String promoCode) {
        // Deux entreprises peuvent avoir choisi le même code
        return promotionRepository.findByPromoCode(promoCode).any(Promotion::canRedeem);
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
