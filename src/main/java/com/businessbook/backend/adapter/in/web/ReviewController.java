package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.adapter.in.web.support.ReviewPresenter;
import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.application.order.OrderRepository;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase;
import com.businessbook.backend.domain.review.model.RatingSummary;
import com.businessbook.backend.domain.review.model.ReviewStats;
import com.businessbook.backend.domain.review.port.in.QuickRatingUseCase;
import com.businessbook.backend.domain.review.port.in.ReviewUseCase;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
        private final GetOrganizationUseCase organizationUseCase;
        private final CurrentActor currentActor;
        private final ReviewPresenter presenter;
        private final Notifier notifier;
        private final OrderRepository orders;

        // ==================== REVIEWS ====================

        @GetMapping("/organizations/{organizationId}/reviews")
        @Operation(summary = "List organization reviews", description = "Get paginated reviews for an organization")
        public Flux<ReviewResponse> getOrganizationReviews(
                        @PathVariable UUID organizationId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                return presenter.present(reviewUseCase.getOrganizationReviews(organizationId, page, size));
        }

        @GetMapping("/organizations/{organizationId}/reviews/manage")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Manage organization reviews", description = "Get reviews for organization owner (includes pending/flagged)")
        public Mono<PageResponse<ReviewResponse>> getOwnerReviews(
                        @PathVariable UUID organizationId,
                        @RequestParam(required = false) String status,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                return Mono.zip(
                                presenter.present(reviewUseCase.getReviewsForOwner(organizationId, status, page, size)).collectList(),
                                reviewUseCase.countReviewsForOwner(organizationId, status))
                                .map(r -> new PageResponse<>(r.getT1(), page, size, r.getT2(),
                                                (int) Math.ceil((double) r.getT2() / Math.max(size, 1))));
        }

        @GetMapping("/reviews/{id}")
        @Operation(summary = "Get review", description = "Get a single review by ID")
        public Mono<ReviewResponse> getReview(@PathVariable UUID id) {
                return reviewUseCase.getReviewById(id)
                                .flatMap(presenter::present);
        }

        @PostMapping("/organizations/{organizationId}/reviews")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Submit review", description = "Submit a new review for an organization")
        public Mono<ReviewResponse> createReview(
                        @PathVariable UUID organizationId,
                        @RequestBody CreateReviewRequest request) {
                return currentActor.requireId()
                                // « Client vérifié » se constate dans les commandes terminées, il ne se déclare pas
                                .flatMap(actorId -> orders.served(organizationId, actorId).flatMap(servi ->
                                                reviewUseCase.createReview(actorId, new ReviewUseCase.CreateReviewCommand(
                                                "organization",
                                                organizationId,
                                                request.rating(),
                                                request.title(),
                                                request.content(),
                                                servi,
                                                request.visitDate()))))
                                .flatMap(review -> notifier.entreprise(organizationId, "/reviews", new Notifier.Message(
                                                Notification.TYPE_REVIEW_RECEIVED,
                                                "Nouvel avis : " + review.getRating() + "/5",
                                                review.getAuthorName() + " a donné son avis sur votre entreprise.",
                                                "review", review.getId())).thenReturn(review))
                                .flatMap(presenter::present);
        }

        @PutMapping("/reviews/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Update review", description = "Update an existing review (author only)")
        public Mono<ReviewResponse> updateReview(
                        @PathVariable UUID id,
                        @RequestBody UpdateReviewRequest request) {
                var command = new ReviewUseCase.UpdateReviewCommand(
                                request.rating(),
                                request.title(),
                                request.content(),
                                request.visitDate());
                return currentActor.requireId().flatMap(actorId -> reviewUseCase.updateReview(id, actorId, command))
                                .flatMap(presenter::present);
        }

        @DeleteMapping("/reviews/{id}")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete review", description = "Delete a review (author only)")
        public Mono<Void> deleteReview(
                        @PathVariable UUID id) {
                return currentActor.requireId().flatMap(actorId -> reviewUseCase.deleteReview(id, actorId));
        }

        // ==================== VOTING ====================

        @PostMapping("/reviews/{id}/vote")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Vote on review", description = "Vote helpful or not helpful on a review")
        public Mono<VoteResultResponse> voteOnReview(
                        @PathVariable UUID id,
                        @RequestBody VoteReviewRequest request) {
                var command = new ReviewUseCase.VoteCommand(request.voteType());
                return currentActor.requireId()
                                .flatMap(actorId -> reviewUseCase.voteOnReview(id, actorId, command))
                                .then(reviewUseCase.getReviewById(id))
                                .map(review -> new VoteResultResponse(review.getHelpfulCount(), review.getNotHelpfulCount()));
        }

        @DeleteMapping("/reviews/{id}/vote")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Remove vote", description = "Remove your vote from a review")
        public Mono<Void> removeVote(
                        @PathVariable UUID id) {
                return currentActor.requireId().flatMap(actorId -> reviewUseCase.removeVote(id, actorId));
        }

        // ==================== REPORTING ====================

        @PostMapping("/reviews/{id}/report")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Report review", description = "Report a review for moderation")
        public Mono<Void> reportReview(
                        @PathVariable UUID id,
                        @RequestBody ReportReviewRequest request) {
                var command = new ReviewUseCase.ReportReviewCommand(
                                request.reason(),
                                request.description());
                return currentActor.requireId().flatMap(actorId -> reviewUseCase.reportReview(id, actorId, command)).then();
        }

        // ==================== OWNER RESPONSE ====================

        @PostMapping("/reviews/{id}/respond")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Respond to review", description = "Organization owner responds to a review")
        public Mono<ReviewResponse.ReviewResponseDetails> respondToReview(
                        @PathVariable UUID id,
                        @RequestBody RespondToReviewRequest request) {
                var command = new ReviewUseCase.RespondToReviewCommand(request.content());
                return currentActor.requireId()
                                .flatMap(actorId -> reviewUseCase.respondToReview(id, actorId, command))
                                .flatMap(response -> prevenirAuteur(id).thenReturn(response))
                                .map(this::toResponseDetails);
        }

        @PutMapping("/reviews/{id}/respond")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Update response", description = "Update a response to a review")
        public Mono<ReviewResponse.ReviewResponseDetails> updateResponse(
                        @PathVariable UUID id,
                        @RequestBody RespondToReviewRequest request) {
                var command = new ReviewUseCase.RespondToReviewCommand(request.content());
                return currentActor.requireId().flatMap(actorId -> reviewUseCase.updateResponse(id, actorId, command))
                                .map(this::toResponseDetails);
        }

        @DeleteMapping("/reviews/{id}/respond")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete response", description = "Delete a response to a review")
        public Mono<Void> deleteResponse(
                        @PathVariable UUID id) {
                return currentActor.requireId().flatMap(actorId -> reviewUseCase.deleteResponse(id, actorId));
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
                        @RequestBody QuickRateRequest request) {
                var command = new QuickRatingUseCase.QuickRateCommand(
                                "organization",
                                organizationId,
                                request.rating());
                return currentActor.requireId().flatMap(actorId -> quickRatingUseCase.submitQuickRating(actorId, command)).then();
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
        public Flux<ReviewResponse> getMyReviews() {
                return currentActor.find().flatMapMany(actor -> presenter.present(reviewUseCase.getMyReviews(actor.getId())));
        }

        @GetMapping("/organizations/{organizationId}/reviews/check")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Check if reviewed", description = "Check if current user has already reviewed an organization")
        public Mono<Boolean> hasUserReviewedOrganization(
                        @PathVariable UUID organizationId) {
                return currentActor.find()
                                .flatMap(actor -> reviewUseCase.hasUserReviewedOrganization(actor.getId(), organizationId))
                                .defaultIfEmpty(false);
        }

        // ==================== MAPPERS ====================

        public record VoteResultResponse(Integer helpfulCount, Integer unhelpfulCount) {
        }

        private Mono<Void> prevenirAuteur(UUID reviewId) {
                return reviewUseCase.getReviewById(reviewId)
                                .flatMap(review -> organizationUseCase.getById(review.getReviewableId())
                                                .flatMap(org -> notifier.acteur(review.getAuthorId(),
                                                                "/business/" + org.getSlug(),
                                                                new Notifier.Message(Notification.TYPE_REVIEW_RESPONSE,
                                                                                org.getLongName() + " a répondu à votre avis",
                                                                                null, "review", reviewId))))
                                .onErrorResume(e -> Mono.empty());
        }

        private ReviewResponse.ReviewResponseDetails toResponseDetails(
                        com.businessbook.backend.domain.review.model.ReviewResponse response) {
                return new ReviewResponse.ReviewResponseDetails(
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
