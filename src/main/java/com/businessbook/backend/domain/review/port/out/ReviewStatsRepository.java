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
     * Recompte les avis publiés. Appelé après chaque changement : les statistiques ne peuvent pas dériver.
     */
    Mono<ReviewStats> refresh(String reviewableType, UUID reviewableId);
}
