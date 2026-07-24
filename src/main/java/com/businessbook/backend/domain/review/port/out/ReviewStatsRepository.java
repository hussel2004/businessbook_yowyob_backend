package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.ReviewStats;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for ReviewStats persistence operations.
 */
public interface ReviewStatsRepository {

    /**
     * Find stats by ID.
     */
    Mono<ReviewStats> findById(UUID id);

    /**
     * Find stats for a given entity.
     */
    Mono<ReviewStats> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    /**
     * Save or update stats.
     */
    Mono<ReviewStats> save(ReviewStats stats);

    /**
     * Delete stats for an entity.
     */
    Mono<Void> deleteByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    /**
     * Upsert stats - create if not exists, update if exists.
     */
    Mono<ReviewStats> upsert(String reviewableType, UUID reviewableId, Short rating, boolean increment);
}
