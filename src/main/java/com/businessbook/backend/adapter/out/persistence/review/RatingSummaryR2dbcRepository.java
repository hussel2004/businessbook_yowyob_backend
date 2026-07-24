package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for RatingSummary entities.
 */
@Repository
public interface RatingSummaryR2dbcRepository extends ReactiveCrudRepository<RatingSummaryEntity, UUID> {

    Mono<RatingSummaryEntity> findByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    Mono<Void> deleteByRatableTypeAndRatableId(String ratableType, UUID ratableId);
}
