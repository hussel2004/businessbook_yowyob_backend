package com.businessbook.backend.domain.review.service;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.review.model.*;
import com.businessbook.backend.domain.review.port.in.ReviewUseCase;
import com.businessbook.backend.domain.review.port.out.*;
import com.businessbook.backend.infrastructure.exception.ConflictException;
import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Service implementation for review operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService implements ReviewUseCase {

    private final ReviewRepository reviewRepository;
    private final ReviewVoteRepository reviewVoteRepository;
    private final ReviewResponseRepository reviewResponseRepository;
    private final ReviewReportRepository reviewReportRepository;
    private final ReviewStatsRepository reviewStatsRepository;
    private final ActorRepository actorRepository;
    private final com.businessbook.backend.domain.organization.port.out.OrganizationRepository organizationRepository;

    private static final int MAX_PAGE_SIZE = 100;
    private static final String AUTEUR_SANS_NOM = "Utilisateur";

    /** Un profil créé à la première connexion n'a pas encore de nom : l'avis doit passer quand même. */
    private static String nomPublic(Actor actor) {
        return Stream.of(actor.getFullName(), actor.getDisplayName())
                .filter(nom -> nom != null && !nom.isBlank())
                .findFirst().orElse(AUTEUR_SANS_NOM);
    }

    @Override
    public Flux<Review> getOrganizationReviews(UUID organizationId, int page, int size) {
        log.debug("Fetching reviews for organization: {}, page: {}, size: {}", organizationId, page, size);
        int effectiveSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int offset = page * effectiveSize;
        return reviewRepository.findByReviewableTypeAndReviewableIdPaged(
                Review.TYPE_ORGANIZATION, organizationId, offset, effectiveSize);
    }

    @Override
    public Flux<Review> getReviewsForOwner(UUID organizationId, String status, int page, int size) {
        int effectiveSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return reviewRepository.findForOwner(Review.TYPE_ORGANIZATION, organizationId, status,
                Math.max(page, 0) * effectiveSize, effectiveSize);
    }

    @Override
    public Mono<Long> countReviewsForOwner(UUID organizationId, String status) {
        return reviewRepository.countForOwner(Review.TYPE_ORGANIZATION, organizationId, status);
    }

    @Override
    public Mono<Review> getReviewById(UUID reviewId) {
        log.debug("Fetching review by ID: {}", reviewId);
        return reviewRepository.findById(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Review not found: " + reviewId)));
    }

    @Override
    @Transactional
    public Mono<Review> createReview(UUID authorId, CreateReviewCommand command) {
        log.info("Creating review for {} {} by author {}",
                command.reviewableType(), command.reviewableId(), authorId);

        // Validate rating
        if (command.rating() == null || command.rating() < 1 || command.rating() > 5) {
            return Mono.error(new ValidationException("Rating must be between 1 and 5"));
        }

        // Validate self-review for organization
        Mono<Void> validateSelfReview = Mono.empty();
        if (Review.TYPE_ORGANIZATION.equals(command.reviewableType())) {
            validateSelfReview = organizationRepository.findById(command.reviewableId())
                    .switchIfEmpty(Mono.error(new NotFoundException("Organization not found")))
                    .flatMap(org -> {
                        if (org.getOwnerId() != null && org.getOwnerId().equals(authorId)) {
                            return Mono.error(new ValidationException("You cannot review your own organization"));
                        }
                        return Mono.empty();
                    })
                    .then();
        }

        // Check if author has already reviewed this entity
        return validateSelfReview.then(reviewRepository.existsByAuthorIdAndReviewableTypeAndReviewableId(
                authorId, command.reviewableType(), command.reviewableId()))
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(
                                new ConflictException("You have already reviewed this " + command.reviewableType()));
                    }

                    // Fetch actor to get the author name
                    return actorRepository.findById(authorId)
                            .map(ReviewService::nomPublic)
                            .defaultIfEmpty(AUTEUR_SANS_NOM)
                            .flatMap(authorName -> {
                                Review review = Review.builder()
                                        .id(UUID.randomUUID())
                                        .reviewableType(command.reviewableType())
                                        .reviewableId(command.reviewableId())
                                        .authorId(authorId)
                                        .authorName(authorName)
                                        .rating(command.rating())
                                        .title(command.title())
                                        .content(command.content())
                                        .isVerifiedPurchase(
                                                command.isVerifiedPurchase() != null ? command.isVerifiedPurchase()
                                                        : false)
                                        .visitDate(command.visitDate())
                                        .status(Review.STATUS_PUBLISHED) // Auto-publish for now, can add moderation
                                                                         // later
                                        .helpfulCount(0)
                                        .notHelpfulCount(0)
                                        .reportCount(0)
                                        .createdAt(Instant.now())
                                        .build();

                                return reviewRepository.save(review)
                                        .flatMap(savedReview ->
                                // Update stats
                                reviewStatsRepository.refresh(command.reviewableType(), command.reviewableId())
                                        .thenReturn(savedReview));
                            });
                });
    }

    @Override
    @Transactional
    public Mono<Review> updateReview(UUID reviewId, UUID authorId, UpdateReviewCommand command) {
        log.info("Updating review: {} by author: {}", reviewId, authorId);

        return reviewRepository.findById(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Review not found: " + reviewId)))
                .flatMap(existing -> {
                    // Check ownership
                    if (!authorId.equals(existing.getAuthorId())) {
                        return Mono.error(new ForbiddenException("You can only edit your own reviews"));
                    }

                    Short oldRating = existing.getRating();

                    if (command.rating() != null) {
                        if (command.rating() < 1 || command.rating() > 5) {
                            return Mono.error(new ValidationException("Rating must be between 1 and 5"));
                        }
                        existing.setRating(command.rating());
                    }
                    if (command.title() != null)
                        existing.setTitle(command.title());
                    if (command.content() != null)
                        existing.setContent(command.content());
                    if (command.visitDate() != null)
                        existing.setVisitDate(command.visitDate());
                    existing.setUpdatedAt(Instant.now());

                    return reviewRepository.save(existing)
                            .flatMap(savedReview -> {
                                // Update stats if rating changed
                                if (command.rating() != null && !command.rating().equals(oldRating)) {
                                    return reviewStatsRepository
                                            .refresh(existing.getReviewableType(), existing.getReviewableId())
                                            .thenReturn(savedReview);
                                }
                                return Mono.just(savedReview);
                            });
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteReview(UUID reviewId, UUID requesterId) {
        log.info("Deleting review: {} by requester: {}", reviewId, requesterId);

        return reviewRepository.findById(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Review not found: " + reviewId)))
                .flatMap(review -> {
                    // Check ownership (or admin)
                    if (!requesterId.equals(review.getAuthorId())) {
                        return Mono.error(new ForbiddenException("You can only delete your own reviews"));
                    }

                    // Soft delete
                    review.setStatus(Review.STATUS_DELETED);
                    review.setDeletedAt(Instant.now());

                    return reviewRepository.save(review)
                            .flatMap(saved ->
                    // Update stats
                    reviewStatsRepository.refresh(saved.getReviewableType(), saved.getReviewableId()).then());
                });
    }

    /** Un votant a un seul avis sur la question : revoter remplace le vote précédent. */
    @Override
    @Transactional
    public Mono<ReviewVote> voteOnReview(UUID reviewId, UUID actorId, VoteCommand command) {
        String type = command.voteType();
        if (!ReviewVote.VOTE_HELPFUL.equals(type) && !ReviewVote.VOTE_NOT_HELPFUL.equals(type)) {
            return Mono.error(new ValidationException("Le vote doit être « helpful » ou « not_helpful »"));
        }
        String oppose = ReviewVote.VOTE_HELPFUL.equals(type) ? ReviewVote.VOTE_NOT_HELPFUL : ReviewVote.VOTE_HELPFUL;
        return getReviewById(reviewId)
                .flatMap(review -> {
                    if (actorId.equals(review.getAuthorId())) {
                        return Mono.error(new ValidationException("You cannot vote on your own review"));
                    }
                    return reviewVoteRepository.findByReviewIdAndActorIdAndVoteType(reviewId, actorId, type)
                            .switchIfEmpty(Mono.defer(() -> reviewVoteRepository
                                    .findByReviewIdAndActorIdAndVoteType(reviewId, actorId, oppose)
                                    .flatMap(ancien -> reviewVoteRepository.deleteById(ancien.getId()))
                                    .then(reviewVoteRepository.save(ReviewVote.builder()
                                            .id(UUID.randomUUID())
                                            .reviewId(reviewId)
                                            .actorId(actorId)
                                            .voteType(type)
                                            .createdAt(Instant.now())
                                            .build()))));
                })
                .flatMap(vote -> recompterVotes(reviewId).thenReturn(vote));
    }

    @Override
    @Transactional
    public Mono<Void> removeVote(UUID reviewId, UUID actorId) {
        log.info("Removing vote on review: {} by actor: {}", reviewId, actorId);
        return reviewVoteRepository.findByReviewIdAndActorIdAndVoteType(reviewId, actorId, ReviewVote.VOTE_HELPFUL)
                .switchIfEmpty(reviewVoteRepository.findByReviewIdAndActorIdAndVoteType(reviewId, actorId,
                        ReviewVote.VOTE_NOT_HELPFUL))
                .switchIfEmpty(Mono.error(new NotFoundException("Vote not found")))
                .flatMap(vote -> reviewVoteRepository.deleteById(vote.getId())
                        .then(recompterVotes(reviewId)));
    }

    private Mono<Void> recompterVotes(UUID reviewId) {
        return Mono.zip(getReviewById(reviewId),
                        reviewVoteRepository.countHelpfulByReviewId(reviewId),
                        reviewVoteRepository.countNotHelpfulByReviewId(reviewId))
                .flatMap(r -> {
                    r.getT1().setHelpfulCount(r.getT2().intValue());
                    r.getT1().setNotHelpfulCount(r.getT3().intValue());
                    return reviewRepository.save(r.getT1());
                })
                .then();
    }

    @Override
    @Transactional
    public Mono<ReviewReport> reportReview(UUID reviewId, UUID reporterId, ReportReviewCommand command) {
        log.info("Reporting review: {} by reporter: {}", reviewId, reporterId);

        return reviewRepository.findById(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Review not found: " + reviewId)))
                .flatMap(review -> {
                    // Cannot report own review
                    if (reporterId.equals(review.getAuthorId())) {
                        return Mono.error(new ValidationException("You cannot report your own review"));
                    }

                    // Check if already reported
                    return reviewReportRepository.existsByReviewIdAndReporterId(reviewId, reporterId)
                            .flatMap(exists -> {
                                if (exists) {
                                    return Mono.error(new ConflictException("You have already reported this review"));
                                }

                                ReviewReport report = ReviewReport.builder()
                                        .id(UUID.randomUUID())
                                        .reviewId(reviewId)
                                        .reporterId(reporterId)
                                        .reason(command.reason())
                                        .description(command.description())
                                        .status(ReviewReport.STATUS_PENDING)
                                        .createdAt(Instant.now())
                                        .build();

                                return reviewReportRepository.save(report)
                                        .flatMap(savedReport -> {
                                            // Increment report count
                                            review.setReportCount(
                                                    (review.getReportCount() != null ? review.getReportCount() : 0)
                                                            + 1);

                                            // Auto-flag if too many reports
                                            if (review.getReportCount() >= 3) {
                                                review.setStatus(Review.STATUS_FLAGGED);
                                            }

                                            return reviewRepository.save(review)
                                                    .then(reviewStatsRepository.refresh(
                                                            review.getReviewableType(), review.getReviewableId()))
                                                    .thenReturn(savedReport);
                                        });
                            });
                });
    }

    @Override
    @Transactional
    public Mono<ReviewResponse> respondToReview(UUID reviewId, UUID authorId, RespondToReviewCommand command) {
        log.info("Responding to review: {} by author: {}", reviewId, authorId);

        return reviewRepository.findById(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Review not found: " + reviewId)))
                .flatMap(review ->
                // Check if response already exists
                reviewResponseRepository.existsByReviewId(reviewId)
                        .flatMap(exists -> {
                            if (exists) {
                                return Mono.error(new ConflictException("A response already exists for this review"));
                            }

                            ReviewResponse response = ReviewResponse.builder()
                                    .id(UUID.randomUUID())
                                    .reviewId(reviewId)
                                    .authorId(authorId)
                                    .content(command.content())
                                    .status(ReviewResponse.STATUS_VISIBLE)
                                    .isEdited(false)
                                    .createdAt(Instant.now())
                                    .build();

                            return reviewResponseRepository.save(response);
                        }));
    }

    @Override
    @Transactional
    public Mono<ReviewResponse> updateResponse(UUID reviewId, UUID authorId, RespondToReviewCommand command) {
        log.info("Updating response to review: {} by author: {}", reviewId, authorId);

        return reviewResponseRepository.findByReviewId(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Response not found for review: " + reviewId)))
                .flatMap(response -> {
                    if (!response.getAuthorId().equals(authorId)) {
                        return Mono.error(new ForbiddenException("You can only edit your own responses"));
                    }

                    response.setContent(command.content());
                    response.setIsEdited(true);
                    response.setEditedAt(Instant.now());
                    response.setUpdatedAt(Instant.now());

                    return reviewResponseRepository.save(response);
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteResponse(UUID reviewId, UUID authorId) {
        log.info("Deleting response to review: {} by author: {}", reviewId, authorId);

        return reviewResponseRepository.findByReviewId(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Response not found for review: " + reviewId)))
                .flatMap(response -> {
                    if (!response.getAuthorId().equals(authorId)) {
                        return Mono.error(new ForbiddenException("You can only delete your own responses"));
                    }
                    return reviewResponseRepository.deleteById(response.getId());
                });
    }

    @Override
    public Mono<ReviewStats> getOrganizationReviewStats(UUID organizationId) {
        log.debug("Fetching review stats for organization: {}", organizationId);
        return reviewStatsRepository.findByReviewableTypeAndReviewableId(Review.TYPE_ORGANIZATION, organizationId)
                .switchIfEmpty(Mono.just(ReviewStats.builder()
                        .reviewableType(Review.TYPE_ORGANIZATION)
                        .reviewableId(organizationId)
                        .totalReviews(0)
                        .rating1Count(0)
                        .rating2Count(0)
                        .rating3Count(0)
                        .rating4Count(0)
                        .rating5Count(0)
                        .build()));
    }

    @Override
    public Flux<Review> getMyReviews(UUID authorId) {
        log.debug("Fetching reviews by author: {}", authorId);
        return reviewRepository.findByAuthorId(authorId);
    }

    @Override
    public Mono<Boolean> hasUserReviewedOrganization(UUID userId, UUID organizationId) {
        return reviewRepository.existsByAuthorIdAndReviewableTypeAndReviewableId(
                userId, Review.TYPE_ORGANIZATION, organizationId);
    }

    @Override
    public Flux<Review> getPendingReviews() {
        log.debug("Fetching pending reviews for moderation");
        return reviewRepository.findByStatus(Review.STATUS_PENDING)
                .concatWith(reviewRepository.findByStatus(Review.STATUS_FLAGGED));
    }

    @Override
    @Transactional
    public Mono<Review> moderateReview(UUID reviewId, UUID moderatorId, ModerateReviewCommand command) {
        log.info("Moderating review: {} by moderator: {}, status: {}", reviewId, moderatorId, command.status());

        return reviewRepository.findById(reviewId)
                .switchIfEmpty(Mono.error(new NotFoundException("Review not found: " + reviewId)))
                .flatMap(review -> {
                    review.setStatus(command.status());
                    review.setModeratedAt(Instant.now());
                    review.setModeratedBy(moderatorId);
                    review.setModerationReason(command.reason());

                    return reviewRepository.save(review)
                            .flatMap(saved -> reviewStatsRepository
                                    .refresh(saved.getReviewableType(), saved.getReviewableId())
                                    .thenReturn(saved));
                });
    }
}
