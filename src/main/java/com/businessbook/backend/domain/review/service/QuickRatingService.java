package com.businessbook.backend.domain.review.service;

import com.businessbook.backend.domain.review.model.QuickRating;
import com.businessbook.backend.domain.review.model.RatingSummary;
import com.businessbook.backend.domain.review.port.in.QuickRatingUseCase;
import com.businessbook.backend.domain.review.port.out.QuickRatingRepository;
import com.businessbook.backend.domain.review.port.out.RatingSummaryRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for quick rating operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuickRatingService implements QuickRatingUseCase {

    private final QuickRatingRepository quickRatingRepository;
    private final RatingSummaryRepository ratingSummaryRepository;

    @Override
    @Transactional
    public Mono<QuickRating> submitQuickRating(UUID actorId, QuickRateCommand command) {
        log.info("Submitting quick rating for {} {} by actor {}",
                command.ratableType(), command.ratableId(), actorId);

        // Validate rating
        if (command.rating() == null || command.rating() < 1 || command.rating() > 5) {
            return Mono.error(new ValidationException("Rating must be between 1 and 5"));
        }

        // Check if already rated - if so, update instead
        return quickRatingRepository.findByRatableTypeAndRatableIdAndActorId(
                command.ratableType(), command.ratableId(), actorId)
                .flatMap(existingRating -> {
                    // Update existing rating
                    Short oldRating = existingRating.getRating();
                    existingRating.setRating(command.rating());
                    existingRating.setUpdatedAt(Instant.now());

                    return quickRatingRepository.save(existingRating)
                            .flatMap(saved ->
                    // Update summary with old/new rating
                    ratingSummaryRepository.upsert(
                            command.ratableType(),
                            command.ratableId(),
                            oldRating,
                            command.rating())
                            .thenReturn(saved));
                })
                .switchIfEmpty(Mono.defer(() -> {
                    // Create new rating
                    QuickRating rating = QuickRating.builder()
                            .id(UUID.randomUUID())
                            .ratableType(command.ratableType())
                            .ratableId(command.ratableId())
                            .actorId(actorId)
                            .rating(command.rating())
                            .createdAt(Instant.now())
                            .build();

                    return quickRatingRepository.save(rating)
                            .flatMap(saved ->
                    // Update summary with new rating (null old rating)
                    ratingSummaryRepository.upsert(
                            command.ratableType(),
                            command.ratableId(),
                            null, // no old rating
                            command.rating())
                            .thenReturn(saved));
                }));
    }

    @Override
    @Transactional
    public Mono<QuickRating> updateQuickRating(UUID actorId, QuickRateCommand command) {
        log.info("Updating quick rating for {} {} by actor {}",
                command.ratableType(), command.ratableId(), actorId);

        // Validate rating
        if (command.rating() == null || command.rating() < 1 || command.rating() > 5) {
            return Mono.error(new ValidationException("Rating must be between 1 and 5"));
        }

        return quickRatingRepository.findByRatableTypeAndRatableIdAndActorId(
                command.ratableType(), command.ratableId(), actorId)
                .switchIfEmpty(Mono.error(new NotFoundException("Rating not found")))
                .flatMap(existingRating -> {
                    Short oldRating = existingRating.getRating();
                    existingRating.setRating(command.rating());
                    existingRating.setUpdatedAt(Instant.now());

                    return quickRatingRepository.save(existingRating)
                            .flatMap(saved -> ratingSummaryRepository.upsert(
                                    command.ratableType(),
                                    command.ratableId(),
                                    oldRating,
                                    command.rating())
                                    .thenReturn(saved));
                });
    }

    @Override
    @Transactional
    public Mono<Void> removeQuickRating(UUID actorId, String ratableType, UUID ratableId) {
        log.info("Removing quick rating for {} {} by actor {}", ratableType, ratableId, actorId);

        return quickRatingRepository.findByRatableTypeAndRatableIdAndActorId(ratableType, ratableId, actorId)
                .switchIfEmpty(Mono.error(new NotFoundException("Rating not found")))
                .flatMap(rating -> quickRatingRepository.deleteById(rating.getId())
                        .then(ratingSummaryRepository.upsert(
                                ratableType,
                                ratableId,
                                rating.getRating(), // old rating to decrement
                                null)) // no new rating
                        .then());
    }

    @Override
    public Mono<QuickRating> getUserQuickRating(UUID actorId, String ratableType, UUID ratableId) {
        log.debug("Fetching quick rating for {} {} by actor {}", ratableType, ratableId, actorId);
        return quickRatingRepository.findByRatableTypeAndRatableIdAndActorId(ratableType, ratableId, actorId);
    }

    @Override
    public Mono<RatingSummary> getOrganizationRatingSummary(UUID organizationId) {
        return getRatingSummary(QuickRating.TYPE_ORGANIZATION, organizationId);
    }

    @Override
    public Mono<RatingSummary> getRatingSummary(String ratableType, UUID ratableId) {
        log.debug("Fetching rating summary for {} {}", ratableType, ratableId);
        return ratingSummaryRepository.findByRatableTypeAndRatableId(ratableType, ratableId)
                .switchIfEmpty(Mono.just(RatingSummary.builder()
                        .ratableType(ratableType)
                        .ratableId(ratableId)
                        .totalRatings(0)
                        .averageRating(BigDecimal.ZERO)
                        .rating1Count(0)
                        .rating2Count(0)
                        .rating3Count(0)
                        .rating4Count(0)
                        .rating5Count(0)
                        .build()));
    }

    @Override
    public Flux<QuickRating> getUserQuickRatings(UUID actorId) {
        log.debug("Fetching all quick ratings by actor {}", actorId);
        return quickRatingRepository.findByActorId(actorId);
    }

    @Override
    public Mono<Boolean> hasUserRatedOrganization(UUID userId, UUID organizationId) {
        return quickRatingRepository.existsByRatableTypeAndRatableIdAndActorId(
                QuickRating.TYPE_ORGANIZATION, organizationId, userId);
    }
}
