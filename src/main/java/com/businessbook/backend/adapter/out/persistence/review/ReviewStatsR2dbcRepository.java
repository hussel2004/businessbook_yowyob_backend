package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for ReviewStats entities.
 */
@Repository
public interface ReviewStatsR2dbcRepository extends ReactiveCrudRepository<ReviewStatsEntity, UUID> {

    Mono<ReviewStatsEntity> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    Mono<Void> deleteByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);
}
