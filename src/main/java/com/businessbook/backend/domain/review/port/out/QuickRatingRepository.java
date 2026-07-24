package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.QuickRating;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for QuickRating persistence operations.
 */
public interface QuickRatingRepository {

    /**
     * Find a quick rating by ID.
     */
    Mono<QuickRating> findById(UUID id);

    /**
     * Find a quick rating by actor and target entity.
     */
    Mono<QuickRating> findByRatableTypeAndRatableIdAndActorId(String ratableType, UUID ratableId, UUID actorId);

    /**
     * Find all quick ratings for a given entity.
     */
    Flux<QuickRating> findByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    /**
     * Find all quick ratings by an actor.
     */
    Flux<QuickRating> findByActorId(UUID actorId);

    /**
     * Check if an actor has already rated an entity.
     */
    Mono<Boolean> existsByRatableTypeAndRatableIdAndActorId(String ratableType, UUID ratableId, UUID actorId);

    /**
     * Save a quick rating.
     */
    Mono<QuickRating> save(QuickRating rating);

    /**
     * Delete a quick rating.
     */
    Mono<Void> deleteById(UUID id);

    /**
     * Count ratings for an entity.
     */
    Mono<Long> countByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    /**
     * Calculate average rating for an entity.
     */
    Mono<Double> averageByRatableTypeAndRatableId(String ratableType, UUID ratableId);
}
