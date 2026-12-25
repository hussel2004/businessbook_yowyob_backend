package com.businessbook.backend.domain.review.port.in;

import com.businessbook.backend.domain.review.model.Review;
import com.businessbook.backend.domain.review.model.ReviewReport;
import com.businessbook.backend.domain.review.model.ReviewResponse;
import com.businessbook.backend.domain.review.model.ReviewStats;
import com.businessbook.backend.domain.review.model.ReviewVote;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Use case interface for review operations.
 */
public interface ReviewUseCase {

    /**
     * Get reviews for an organization with pagination.
     */
    Flux<Review> getOrganizationReviews(UUID organizationId, int page, int size);

    /**
     * Get a single review by ID.
     */
    Mono<Review> getReviewById(UUID reviewId);

    /** Tous les avis non supprimés, y compris signalés : vue de gestion. {@code status} null = tous. */
    Flux<Review> getReviewsForOwner(UUID organizationId, String status, int page, int size);

    Mono<Long> countReviewsForOwner(UUID organizationId, String status);

    /**
     * Submit a new review for an organization.
     */
    Mono<Review> createReview(UUID authorId, CreateReviewCommand command);

    /**
     * Update an existing review (author only).
     */
    Mono<Review> updateReview(UUID reviewId, UUID authorId, UpdateReviewCommand command);

    /**
     * Delete a review (soft delete).
     */
    Mono<Void> deleteReview(UUID reviewId, UUID requesterId);

    /**
     * Vote on a review (helpful/not helpful).
     */
    Mono<ReviewVote> voteOnReview(UUID reviewId, UUID actorId, VoteCommand command);

    /**
     * Remove a vote from a review.
     */
    Mono<Void> removeVote(UUID reviewId, UUID actorId);

    /**
     * Report a review for moderation.
     */
    Mono<ReviewReport> reportReview(UUID reviewId, UUID reporterId, ReportReviewCommand command);

    /**
     * Respond to a review (organization owner).
     */
    Mono<ReviewResponse> respondToReview(UUID reviewId, UUID authorId, RespondToReviewCommand command);

    /**
     * Update a response to a review.
     */
    Mono<ReviewResponse> updateResponse(UUID reviewId, UUID authorId, RespondToReviewCommand command);

    /**
     * Delete a response to a review.
     */
    Mono<Void> deleteResponse(UUID reviewId, UUID authorId);

    /**
     * Get review statistics for an organization.
     */
    Mono<ReviewStats> getOrganizationReviewStats(UUID organizationId);

    /**
     * Get reviews by the current user.
     */
    Flux<Review> getMyReviews(UUID authorId);

    /**
     * Check if user has reviewed an organization.
     */
    Mono<Boolean> hasUserReviewedOrganization(UUID userId, UUID organizationId);

    // --- Moderation Operations ---

    /**
     * Get pending reviews for moderation.
     */
    Flux<Review> getPendingReviews();

    /**
     * Moderate a review (approve/reject/flag).
     */
    Mono<Review> moderateReview(UUID reviewId, UUID moderatorId, ModerateReviewCommand command);

    // --- Commands ---

    record CreateReviewCommand(
            String reviewableType, // organization, branch, service
            UUID reviewableId,
            Short rating,
            String title,
            String content,
            Boolean isVerifiedPurchase,
            LocalDate visitDate) {
    }

    record UpdateReviewCommand(
            Short rating,
            String title,
            String content,
            LocalDate visitDate) {
    }

    record VoteCommand(
            String voteType // helpful, not_helpful
    ) {
    }

    record ReportReviewCommand(
            String reason, // spam, offensive, fake, other
            String description) {
    }

    record RespondToReviewCommand(
            String content) {
    }

    record ModerateReviewCommand(
            String status, // published, rejected, flagged
            String reason) {
    }
}
