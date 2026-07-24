package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.ReviewVote;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for ReviewVote persistence operations.
 */
public interface ReviewVoteRepository {

    /**
     * Find a vote by ID.
     */
    Mono<ReviewVote> findById(UUID id);

    /**
     * Find a vote by review, actor, and vote type.
     */
    Mono<ReviewVote> findByReviewIdAndActorIdAndVoteType(UUID reviewId, UUID actorId, String voteType);

    /**
     * Find all votes for a review.
     */
    Flux<ReviewVote> findByReviewId(UUID reviewId);

    /**
     * Find all votes by an actor.
     */
    Flux<ReviewVote> findByActorId(UUID actorId);

    /**
     * Check if an actor has voted on a review.
     */
    Mono<Boolean> existsByReviewIdAndActorId(UUID reviewId, UUID actorId);

    /**
     * Save a vote.
     */
    Mono<ReviewVote> save(ReviewVote vote);

    /**
     * Delete a vote.
     */
    Mono<Void> deleteById(UUID id);

    /**
     * Delete all votes for a review.
     */
    Mono<Void> deleteByReviewId(UUID reviewId);

    /**
     * Count helpful votes for a review.
     */
    Mono<Long> countHelpfulByReviewId(UUID reviewId);

    /**
     * Count not helpful votes for a review.
     */
    Mono<Long> countNotHelpfulByReviewId(UUID reviewId);
}
