package com.businessbook.backend.domain.promotion.port.in;

import com.businessbook.backend.domain.promotion.model.Promotion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for Promotion operations.
 */
public interface PromotionUseCase {

    Mono<Promotion> createPromotion(Promotion promotion);

    Mono<Promotion> updatePromotion(UUID id, Promotion promotion);

    Mono<Promotion> getPromotionById(UUID id);

    Flux<Promotion> getPromotionsByOrganization(UUID organizationId, int page, int size);

    Flux<Promotion> getActivePromotions(int page, int size);

    Flux<Promotion> getFeaturedPromotions(int limit);

    /** @param visiblesSeulement vrai pour un visiteur : uniquement les promotions en cours */
    Flux<Promotion> getPromotionsByOrganization(UUID organizationId, boolean visiblesSeulement, int page, int size);

    Mono<Long> countPromotionsByOrganization(UUID organizationId, boolean visiblesSeulement);

    /** Promotions en cours des entreprises visibles. @param categorie slug ou identifiant, null = toutes */
    Flux<Promotion> getPublicPromotions(String categorie, int page, int size);

    Mono<Long> countPublicPromotions(String categorie);

    Mono<Long> countPromotionsByOrganization(UUID organizationId);

    Mono<Long> countActivePromotions();

    Mono<Promotion> activatePromotion(UUID id);

    Mono<Promotion> pausePromotion(UUID id);

    /** L'entreprise compte une utilisation, jusqu'à la limite qu'elle a fixée. */
    Mono<Promotion> countUse(UUID id);

    Mono<Void> deletePromotion(UUID id);

    Mono<Boolean> validatePromoCode(String promoCode);
}
