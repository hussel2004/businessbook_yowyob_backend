package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.ReviewResponse;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for ReviewResponse persistence operations.
 */
public interface ReviewResponseRepository {

    /**
     * Find a response by ID.
     */
    Mono<ReviewResponse> findById(UUID id);

    /**
     * Find the response for a review (one response per review).
     */
    Mono<ReviewResponse> findByReviewId(UUID reviewId);

    /**
     * Check if a review already has a response.
     */
    Mono<Boolean> existsByReviewId(UUID reviewId);

    /**
     * Save a response.
     */
    Mono<ReviewResponse> save(ReviewResponse response);

    /**
     * Delete a response.
     */
    Mono<Void> deleteById(UUID id);

    /**
     * Delete the response for a review.
     */
    Mono<Void> deleteByReviewId(UUID reviewId);
}
