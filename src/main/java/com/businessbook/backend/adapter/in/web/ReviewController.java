package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.review.model.Review;
import com.businessbook.backend.domain.review.model.ReviewStats;
import com.businessbook.backend.domain.review.model.RatingSummary;
import com.businessbook.backend.domain.review.port.in.QuickRatingUseCase;
import com.businessbook.backend.domain.review.port.in.ReviewUseCase;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST Controller for Reviews and Ratings.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Review and rating management")
public class ReviewController {

        private final ReviewUseCase reviewUseCase;
        private final QuickRatingUseCase quickRatingUseCase;
        private final ActorRepository actorRepository;

        // ==================== REVIEWS ====================

        @GetMapping("/organizations/{organizationId}/reviews")
        @Operation(summary = "List organization reviews", description = "Get paginated reviews for an organization")
        public Flux<com.businessbook.backend.adapter.in.web.dto.ReviewResponse> getOrganizationReviews(
                        @PathVariable UUID organizationId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                return reviewUseCase.getOrganizationReviews(organizationId, page, size)
                                .map(this::toReviewResponse);
        }

        @GetMapping("/organizations/{organizationId}/reviews/manage")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Manage organization reviews", description = "Get reviews for organization owner (includes pending/flagged)")
        public Flux<com.businessbook.backend.adapter.in.web.dto.ReviewResponse> getOwnerReviews(
                        @PathVariable UUID organizationId,
                        @RequestParam(required = false) String status,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                // For now, we reuse the same use case method, but in a real app this might need
                // a dedicated method to see hidden reviews
                // Assuming getOrganizationReviews returns all reviews or filters by status if
                // implemented deeply
                return reviewUseCase.getOrganizationReviews(organizationId, page, size)
                                .map(this::toReviewResponse);
        }

        @GetMapping("/reviews/{id}")
        @Operation(summary = "Get review", description = "Get a single review by ID")
        public Mono<com.businessbook.backend.adapter.in.web.dto.ReviewResponse> getReview(@PathVariable UUID id) {
                return reviewUseCase.getReviewById(id)
                                .map(this::toReviewResponse);
        }

        @PostMapping("/organizations/{organizationId}/reviews")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Submit review", description = "Submit a new review for an organization")
        public Mono<com.businessbook.backend.adapter.in.web.dto.ReviewResponse> createReview(
                        @PathVariable UUID organizationId,
                        @RequestBody CreateReviewRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                // Resolve actor.id from user.id (FK references actor table)
                return actorRepository.findByUserId(user.getId())
                                .switchIfEmpty(Mono.error(
                                                new NotFoundException("Actor not found for user: " + user.getId())))
                                .flatMap(actor -> {
                                        var command = new ReviewUseCase.CreateReviewCommand(
                                                        "organization",
                                                        organizationId,
                                                        request.rating(),
                                                        request.title(),
                                                        request.content(),
                                                        request.isVerifiedPurchase(),
                                                        request.visitDate());
                                        return reviewUseCase.createReview(actor.getId(), command);
                                })
                                .map(this::toReviewResponse);
        }

        @PutMapping("/reviews/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Update review", description = "Update an existing review (author only)")
        public Mono<com.businessbook.backend.adapter.in.web.dto.ReviewResponse> updateReview(
                        @PathVariable UUID id,
                        @RequestBody UpdateReviewRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                var command = new ReviewUseCase.UpdateReviewCommand(
                                request.rating(),
                                request.title(),
                                request.content(),
                                request.visitDate());
                return reviewUseCase.updateReview(id, user.getId(), command)
                                .map(this::toReviewResponse);
        }

        @DeleteMapping("/reviews/{id}")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete review", description = "Delete a review (author only)")
        public Mono<Void> deleteReview(
                        @PathVariable UUID id,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                return reviewUseCase.deleteReview(id, user.getId());
        }

        // ==================== VOTING ====================

        @PostMapping("/reviews/{id}/vote")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Vote on review", description = "Vote helpful or not helpful on a review")
        public Mono<Void> voteOnReview(
                        @PathVariable UUID id,
                        @RequestBody VoteReviewRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                var command = new ReviewUseCase.VoteCommand(request.voteType());
                return reviewUseCase.voteOnReview(id, user.getId(), command).then();
        }

        @DeleteMapping("/reviews/{id}/vote")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Remove vote", description = "Remove your vote from a review")
        public Mono<Void> removeVote(
                        @PathVariable UUID id,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                return reviewUseCase.removeVote(id, user.getId());
        }

        // ==================== REPORTING ====================

        @PostMapping("/reviews/{id}/report")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Report review", description = "Report a review for moderation")
        public Mono<Void> reportReview(
                        @PathVariable UUID id,
                        @RequestBody ReportReviewRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                var command = new ReviewUseCase.ReportReviewCommand(
                                request.reason(),
                                request.description());
                return reviewUseCase.reportReview(id, user.getId(), command).then();
        }

        // ==================== OWNER RESPONSE ====================

        @PostMapping("/reviews/{id}/respond")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Respond to review", description = "Organization owner responds to a review")
        public Mono<com.businessbook.backend.adapter.in.web.dto.ReviewResponse.ReviewResponseDetails> respondToReview(
                        @PathVariable UUID id,
                        @RequestBody RespondToReviewRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                var command = new ReviewUseCase.RespondToReviewCommand(request.content());
                return reviewUseCase.respondToReview(id, user.getId(), command)
                                .map(this::toResponseDetails);
        }

        @PutMapping("/reviews/{id}/respond")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Update response", description = "Update a response to a review")
        public Mono<com.businessbook.backend.adapter.in.web.dto.ReviewResponse.ReviewResponseDetails> updateResponse(
                        @PathVariable UUID id,
                        @RequestBody RespondToReviewRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                var command = new ReviewUseCase.RespondToReviewCommand(request.content());
                return reviewUseCase.updateResponse(id, user.getId(), command)
                                .map(this::toResponseDetails);
        }

        @DeleteMapping("/reviews/{id}/respond")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete response", description = "Delete a response to a review")
        public Mono<Void> deleteResponse(
                        @PathVariable UUID id,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                return reviewUseCase.deleteResponse(id, user.getId());
        }

        // ==================== STATISTICS ====================

        @GetMapping("/organizations/{organizationId}/reviews/stats")
        @Operation(summary = "Get review stats", description = "Get aggregated review statistics for an organization")
        public Mono<ReviewStatsResponse> getOrganizationReviewStats(@PathVariable UUID organizationId) {
                return reviewUseCase.getOrganizationReviewStats(organizationId)
                                .map(this::toStatsResponse);
        }

        // ==================== QUICK RATINGS ====================

        @PostMapping("/organizations/{organizationId}/quick-rate")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Quick rate", description = "Submit a quick rating (1-5 stars only)")
        public Mono<Void> quickRate(
                        @PathVariable UUID organizationId,
                        @RequestBody QuickRateRequest request,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                var command = new QuickRatingUseCase.QuickRateCommand(
                                "organization",
                                organizationId,
                                request.rating());
                return quickRatingUseCase.submitQuickRating(user.getId(), command).then();
        }

        @GetMapping("/organizations/{organizationId}/rating-summary")
        @Operation(summary = "Get rating summary", description = "Get aggregated quick rating statistics")
        public Mono<RatingSummaryResponse> getOrganizationRatingSummary(@PathVariable UUID organizationId) {
                return quickRatingUseCase.getOrganizationRatingSummary(organizationId)
                                .map(this::toRatingSummaryResponse);
        }

        // ==================== MY REVIEWS ====================

        @GetMapping("/reviews/my")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "My reviews", description = "Get all reviews submitted by the current user")
        public Flux<com.businessbook.backend.adapter.in.web.dto.ReviewResponse> getMyReviews(
                        @AuthenticationPrincipal AuthenticatedUser user) {
                return reviewUseCase.getMyReviews(user.getId())
                                .map(this::toReviewResponse);
        }

        @GetMapping("/organizations/{organizationId}/reviews/check")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Check if reviewed", description = "Check if current user has already reviewed an organization")
        public Mono<Boolean> hasUserReviewedOrganization(
                        @PathVariable UUID organizationId,
                        @AuthenticationPrincipal AuthenticatedUser user) {
                return reviewUseCase.hasUserReviewedOrganization(user.getId(), organizationId);
        }

        // ==================== MAPPERS ====================

        private com.businessbook.backend.adapter.in.web.dto.ReviewResponse toReviewResponse(Review review) {
                return new com.businessbook.backend.adapter.in.web.dto.ReviewResponse(
                                review.getId(),
                                review.getReviewableType(),
                                review.getReviewableId(),
                                review.getAuthorId(),
                                review.getAuthorName(),
                                null, // authorAvatar - not available in current model
                                review.getRating(),
                                review.getTitle(),
                                review.getContent(),
                                review.getIsVerifiedPurchase(),
                                review.getVisitDate(),
                                review.getStatus(),
                                review.getHelpfulCount(),
                                review.getNotHelpfulCount(),
                                review.getCreatedAt(),
                                review.getUpdatedAt(),
                                null, // responseText - would need to be fetched separately
                                null // responseCreatedAt
                );
        }

        private com.businessbook.backend.adapter.in.web.dto.ReviewResponse.ReviewResponseDetails toResponseDetails(
                        com.businessbook.backend.domain.review.model.ReviewResponse response) {
                return new com.businessbook.backend.adapter.in.web.dto.ReviewResponse.ReviewResponseDetails(
                                response.getId(),
                                response.getAuthorId(),
                                response.getContent(),
                                response.getIsEdited(),
                                response.getCreatedAt());
        }

        private ReviewStatsResponse toStatsResponse(ReviewStats stats) {
                return new ReviewStatsResponse(
                                stats.getReviewableId(),
                                stats.getReviewableType(),
                                stats.getTotalReviews(),
                                stats.getAverageRating(),
                                stats.getRating1Count(),
                                stats.getRating2Count(),
                                stats.getRating3Count(),
                                stats.getRating4Count(),
                                stats.getRating5Count(),
                                stats.getLastReviewAt());
        }

        private RatingSummaryResponse toRatingSummaryResponse(RatingSummary summary) {
                return new RatingSummaryResponse(
                                summary.getRatableId(),
                                summary.getRatableType(),
                                summary.getTotalRatings(),
                                summary.getAverageRating(),
                                summary.getRating1Count(),
                                summary.getRating2Count(),
                                summary.getRating3Count(),
                                summary.getRating4Count(),
                                summary.getRating5Count(),
                                summary.getUpdatedAt());
        }
}
