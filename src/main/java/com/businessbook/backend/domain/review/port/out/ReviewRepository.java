package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.Review;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for Review persistence operations.
 */
public interface ReviewRepository {

    /**
     * Find a review by ID.
     */
    Mono<Review> findById(UUID id);

    /**
     * Find all reviews for a given entity (organization, branch, or service).
     */
    Flux<Review> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    /**
     * Find published reviews for a given entity.
     */
    Flux<Review> findPublishedByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    /**
     * Find all reviews by author.
     */
    Flux<Review> findByAuthorId(UUID authorId);

    /**
     * Find reviews by status (for moderation).
     */
    Flux<Review> findByStatus(String status);

    /**
     * Check if an author has already reviewed an entity.
     */
    Mono<Boolean> existsByAuthorIdAndReviewableTypeAndReviewableId(UUID authorId, String reviewableType,
            UUID reviewableId);

    /**
     * Save a review.
     */
    /** Avis non supprimés, y compris signalés ou en attente ; {@code status} null = tous. */
    Flux<Review> findForOwner(String reviewableType, UUID reviewableId, String status, int offset, int limit);

    Mono<Long> countForOwner(String reviewableType, UUID reviewableId, String status);

    Mono<Review> save(Review review);

    /**
     * Delete a review by ID (soft delete preferred).
     */
    Mono<Void> deleteById(UUID id);

    /**
     * Count reviews for a given entity.
     */
    Mono<Long> countByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    /**
     * Count reviews by rating for a given entity.
     */
    Mono<Long> countByReviewableTypeAndReviewableIdAndRating(String reviewableType, UUID reviewableId, Short rating);

    /**
     * Find reviews with pagination.
     */
    Flux<Review> findByReviewableTypeAndReviewableIdPaged(String reviewableType, UUID reviewableId, int offset,
            int limit);
}
