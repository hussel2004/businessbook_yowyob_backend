package com.businessbook.backend.adapter.out.persistence.promotion;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Promotion entities.
 */
@Repository
public interface PromotionR2dbcRepository extends R2dbcRepository<PromotionEntity, UUID> {

    Mono<PromotionEntity> findByPromoCode(String promoCode);

    @Query("SELECT * FROM promotion WHERE organization_id = :organizationId " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findByOrganizationId(UUID organizationId, int offset, int limit);

    @Query("SELECT * FROM promotion WHERE status = 'active' AND start_date <= NOW() AND end_date >= NOW() " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findActive(int offset, int limit);

    @Query("SELECT * FROM promotion WHERE status = 'active' AND is_featured = true " +
            "AND start_date <= NOW() AND end_date >= NOW() ORDER BY created_at DESC LIMIT :limit")
    Flux<PromotionEntity> findFeatured(int limit);

    @Query("SELECT COUNT(*) FROM promotion WHERE status = 'active' AND start_date <= NOW() AND end_date >= NOW()")
    Mono<Long> countActive();

    Mono<Long> countByOrganizationId(UUID organizationId);

    @Query("UPDATE promotion SET current_uses = current_uses + 1 WHERE id = :id")
    Mono<Integer> incrementUseCount(UUID id);
}
