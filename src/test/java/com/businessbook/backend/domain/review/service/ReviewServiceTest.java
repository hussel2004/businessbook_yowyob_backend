package com.businessbook.backend.domain.review.service;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.domain.review.model.*;
import com.businessbook.backend.domain.review.port.out.*;
import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReviewService Tests")
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceTest {

        @Mock
        private ReviewRepository reviewRepository;

        @Mock
        private ReviewVoteRepository reviewVoteRepository;

        @Mock
        private ReviewResponseRepository reviewResponseRepository;

        @Mock
        private ReviewReportRepository reviewReportRepository;

        @Mock
        private ReviewStatsRepository reviewStatsRepository;

        @Mock
        private ActorRepository actorRepository;

        @Mock
        private OrganizationRepository organizationRepository;

        @InjectMocks
        private ReviewService reviewService;

        private UUID authorId;
        private UUID reviewId;
        private UUID organizationId;
        private Review testReview;
        private Actor testActor;

        @BeforeEach
        void setUp() {
                authorId = UUID.randomUUID();
                reviewId = UUID.randomUUID();
                organizationId = UUID.randomUUID();

                testActor = Actor.builder()
                                .id(authorId)
                                .userId(UUID.randomUUID())
                                .displayName("Test Author")
                                .build();

                testReview = Review.builder()
                                .id(reviewId)
                                .authorId(authorId)
                                .reviewableType(Review.TYPE_ORGANIZATION)
                                .reviewableId(organizationId)
                                .rating((short) 5)
                                .title("Great service")
                                .content("Excellent experience")
                                .status(Review.STATUS_PUBLISHED)
                                .createdAt(Instant.now())
                                .build();
        }

        @Nested
        @DisplayName("getOrganizationReviews Tests")
        class GetOrganizationReviewsTests {

                @Test
                @DisplayName("Should return reviews for organization")
                void getReviews_success() {
                        when(reviewRepository.findByReviewableTypeAndReviewableIdPaged(
                                        eq(Review.TYPE_ORGANIZATION), eq(organizationId), anyInt(), anyInt()))
                                        .thenReturn(Flux.just(testReview));

                        StepVerifier.create(reviewService.getOrganizationReviews(organizationId, 0, 10))
                                        .expectNextMatches(review -> review.getReviewableId().equals(organizationId) &&
                                                        review.getRating() == 5)
                                        .verifyComplete();
                }

                @Test
                @DisplayName("Should return empty when no reviews")
                void getReviews_empty() {
                        when(reviewRepository.findByReviewableTypeAndReviewableIdPaged(
                                        eq(Review.TYPE_ORGANIZATION), eq(organizationId), anyInt(), anyInt()))
                                        .thenReturn(Flux.empty());

                        StepVerifier.create(reviewService.getOrganizationReviews(organizationId, 0, 10))
                                        .verifyComplete();
                }
        }

        @Nested
        @DisplayName("getReviewById Tests")
        class GetReviewByIdTests {

                @Test
                @DisplayName("Should return review when found")
                void getById_found() {
                        when(reviewRepository.findById(reviewId)).thenReturn(Mono.just(testReview));

                        StepVerifier.create(reviewService.getReviewById(reviewId))
                                        .expectNextMatches(review -> review.getId().equals(reviewId))
                                        .verifyComplete();
                }

                @Test
                @DisplayName("Should error when review not found")
                void getById_notFound() {
                        when(reviewRepository.findById(reviewId)).thenReturn(Mono.empty());

                        StepVerifier.create(reviewService.getReviewById(reviewId))
                                        .expectError(NotFoundException.class)
                                        .verify();
                }
        }

        @Nested
        @DisplayName("deleteReview Tests")
        class DeleteReviewTests {

                @Test
                @DisplayName("Should soft delete review when requester is author")
                void delete_success() {
                        when(reviewRepository.findById(reviewId)).thenReturn(Mono.just(testReview));
                        when(reviewRepository.save(any(Review.class))).thenReturn(Mono.just(testReview));
                        when(reviewStatsRepository.upsert(anyString(), any(UUID.class), any(Short.class), eq(false)))
                                        .thenReturn(Mono.empty());

                        StepVerifier.create(reviewService.deleteReview(reviewId, authorId))
                                        .verifyComplete();

                        verify(reviewRepository).save(any(Review.class));
                        verify(reviewStatsRepository).upsert(anyString(), any(UUID.class), any(Short.class), eq(false));
                }

                @Test
                @DisplayName("Should reject delete when requester is not author")
                void delete_forbidden() {
                        UUID otherUserId = UUID.randomUUID();
                        when(reviewRepository.findById(reviewId)).thenReturn(Mono.just(testReview));

                        StepVerifier.create(reviewService.deleteReview(reviewId, otherUserId))
                                        .expectError(ForbiddenException.class)
                                        .verify();

                        verify(reviewRepository, never()).save(any());
                }
        }

        @Nested
        @DisplayName("hasUserReviewedOrganization Tests")
        class HasUserReviewedTests {

                @Test
                @DisplayName("Should return true when user has reviewed")
                void hasReviewed_true() {
                        when(reviewRepository.existsByAuthorIdAndReviewableTypeAndReviewableId(
                                        authorId, Review.TYPE_ORGANIZATION, organizationId))
                                        .thenReturn(Mono.just(true));

                        StepVerifier.create(reviewService.hasUserReviewedOrganization(authorId, organizationId))
                                        .expectNext(true)
                                        .verifyComplete();
                }

                @Test
                @DisplayName("Should return false when user has not reviewed")
                void hasReviewed_false() {
                        when(reviewRepository.existsByAuthorIdAndReviewableTypeAndReviewableId(
                                        authorId, Review.TYPE_ORGANIZATION, organizationId))
                                        .thenReturn(Mono.just(false));

                        StepVerifier.create(reviewService.hasUserReviewedOrganization(authorId, organizationId))
                                        .expectNext(false)
                                        .verifyComplete();
                }
        }
}
