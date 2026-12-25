package com.businessbook.backend.domain.promotion.port.out;

import com.businessbook.backend.domain.promotion.model.Promotion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for Promotion persistence.
 */
public interface PromotionRepository {

    Mono<Promotion> save(Promotion promotion);

    Mono<Promotion> findById(UUID id);

    Mono<Promotion> findByPromoCode(String promoCode);

    Flux<Promotion> findByOrganizationId(UUID organizationId, int offset, int limit);

    Flux<Promotion> findActive(int offset, int limit);

    Flux<Promotion> findFeatured(int limit);

    Flux<Promotion> findVisibleByOrganizationId(UUID organizationId, int offset, int limit);

    Mono<Long> countVisibleByOrganizationId(UUID organizationId);

    /** Promotions en cours des entreprises visibles ; catégorie vide = toutes. */
    Flux<Promotion> findPublic(String categorie, int offset, int limit);

    Mono<Long> countPublic(String categorie);

    Mono<Long> countActive();

    Mono<Long> countByOrganizationId(UUID organizationId);

    Mono<Void> deleteById(UUID id);

    Mono<Integer> incrementUseCount(UUID id);
}
