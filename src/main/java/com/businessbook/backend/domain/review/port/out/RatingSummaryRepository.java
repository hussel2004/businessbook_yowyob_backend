package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.RatingSummary;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for RatingSummary persistence operations.
 */
public interface RatingSummaryRepository {

    /**
     * Find summary by ID.
     */
    Mono<RatingSummary> findById(UUID id);

    /**
     * Find summary for a given entity.
     */
    Mono<RatingSummary> findByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    /**
     * Save or update summary.
     */
    Mono<RatingSummary> save(RatingSummary summary);

    /**
     * Delete summary for an entity.
     */
    Mono<Void> deleteByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    /**
     * Upsert summary - update counts when new rating is added.
     */
    Mono<RatingSummary> upsert(String ratableType, UUID ratableId, Short oldRating, Short newRating);
}
