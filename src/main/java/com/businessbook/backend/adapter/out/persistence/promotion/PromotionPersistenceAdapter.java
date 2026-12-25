package com.businessbook.backend.adapter.out.persistence.promotion;

import com.businessbook.backend.domain.promotion.model.Promotion;
import com.businessbook.backend.domain.promotion.port.out.PromotionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing PromotionRepository port.
 */
@Component
@RequiredArgsConstructor
public class PromotionPersistenceAdapter implements PromotionRepository {

    private final PromotionR2dbcRepository promotionR2dbcRepository;
    private final PromotionMapper promotionMapper;

    @Override
    public Mono<Promotion> save(Promotion promotion) {
        PromotionEntity entity = promotionMapper.toEntity(promotion);

        // If ID is null, this is a new entity
        if (promotion.getId() == null) {
            entity.setNewEntity(true);
            return promotionR2dbcRepository.save(entity)
                    .map(promotionMapper::toDomain);
        }

        // Check if entity exists to determine INSERT vs UPDATE
        return promotionR2dbcRepository.existsById(promotion.getId())
                .flatMap(exists -> {
                    entity.setNewEntity(!exists);
                    return promotionR2dbcRepository.save(entity);
                })
                .map(promotionMapper::toDomain);
    }

    @Override
    public Mono<Promotion> findById(UUID id) {
        return promotionR2dbcRepository.findById(id)
                .map(promotionMapper::toDomain);
    }

    @Override
    public Mono<Promotion> findByPromoCode(String promoCode) {
        return promotionR2dbcRepository.findByPromoCode(promoCode)
                .map(promotionMapper::toDomain);
    }

    @Override
    public Flux<Promotion> findByOrganizationId(UUID organizationId, int offset, int limit) {
        return promotionR2dbcRepository.findByOrganizationId(organizationId, offset, limit)
                .map(promotionMapper::toDomain);
    }

    @Override
    public Flux<Promotion> findActive(int offset, int limit) {
        return promotionR2dbcRepository.findActive(offset, limit)
                .map(promotionMapper::toDomain);
    }

    @Override
    public Flux<Promotion> findFeatured(int limit) {
        return promotionR2dbcRepository.findFeatured(limit)
                .map(promotionMapper::toDomain);
    }

    @Override
    public Flux<Promotion> findVisibleByOrganizationId(UUID organizationId, int offset, int limit) {
        return promotionR2dbcRepository.findVisibleByOrganizationId(organizationId, offset, limit)
                .map(promotionMapper::toDomain);
    }

    @Override
    public Mono<Long> countVisibleByOrganizationId(UUID organizationId) {
        return promotionR2dbcRepository.countVisibleByOrganizationId(organizationId);
    }

    @Override
    public Flux<Promotion> findPublic(String categorie, int offset, int limit) {
        return promotionR2dbcRepository.findPublic(categorie, offset, limit).map(promotionMapper::toDomain);
    }

    @Override
    public Mono<Long> countPublic(String categorie) {
        return promotionR2dbcRepository.countPublic(categorie);
    }

    @Override
    public Mono<Long> countActive() {
        return promotionR2dbcRepository.countActive();
    }

    @Override
    public Mono<Long> countByOrganizationId(UUID organizationId) {
        return promotionR2dbcRepository.countByOrganizationId(organizationId);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return promotionR2dbcRepository.deleteById(id);
    }

    @Override
    public Mono<Integer> incrementUseCount(UUID id) {
        return promotionR2dbcRepository.incrementUseCount(id);
    }
}
