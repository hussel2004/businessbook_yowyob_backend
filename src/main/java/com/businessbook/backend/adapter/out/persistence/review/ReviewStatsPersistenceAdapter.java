package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewStats;
import com.businessbook.backend.domain.review.port.out.ReviewStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter for ReviewStats.
 */
@Component
@RequiredArgsConstructor
public class ReviewStatsPersistenceAdapter implements ReviewStatsRepository {

    private final ReviewStatsR2dbcRepository repository;
    private final ReviewStatsMapper mapper;

    @Override
    public Mono<ReviewStats> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Mono<ReviewStats> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId) {
        return repository.findByReviewableTypeAndReviewableId(reviewableType, reviewableId)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<ReviewStats> save(ReviewStats stats) {
        return repository.save(mapper.toEntity(stats)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId) {
        return repository.deleteByReviewableTypeAndReviewableId(reviewableType, reviewableId);
    }

    @Override
    public Mono<ReviewStats> upsert(String reviewableType, UUID reviewableId, Short rating, boolean increment) {
        return repository.findByReviewableTypeAndReviewableId(reviewableType, reviewableId)
                .doOnNext(entity -> entity.setNewEntity(false)) // Mark as existing (for UPDATE)
                .switchIfEmpty(Mono.defer(() -> {
                    // Create new stats entity
                    ReviewStatsEntity newEntity = ReviewStatsEntity.builder()
                            .id(UUID.randomUUID())
                            .reviewableType(reviewableType)
                            .reviewableId(reviewableId)
                            .totalReviews(0)
                            .rating1Count(0)
                            .rating2Count(0)
                            .rating3Count(0)
                            .rating4Count(0)
                            .rating5Count(0)
                            .newEntity(true) // Mark as new (for INSERT)
                            .updatedAt(Instant.now())
                            .build();
                    return repository.save(newEntity)
                            .doOnNext(e -> e.setNewEntity(false)); // After first save, mark as existing
                }))
                .flatMap(entity -> {
                    // Update the appropriate rating count
                    if (rating != null) {
                        int delta = increment ? 1 : -1;
                        switch (rating) {
                            case 1 -> entity.setRating1Count(Math.max(0, entity.getRating1Count() + delta));
                            case 2 -> entity.setRating2Count(Math.max(0, entity.getRating2Count() + delta));
                            case 3 -> entity.setRating3Count(Math.max(0, entity.getRating3Count() + delta));
                            case 4 -> entity.setRating4Count(Math.max(0, entity.getRating4Count() + delta));
                            case 5 -> entity.setRating5Count(Math.max(0, entity.getRating5Count() + delta));
                        }
                    }

                    // Recalculate total and average
                    int total = entity.getRating1Count() + entity.getRating2Count()
                            + entity.getRating3Count() + entity.getRating4Count() + entity.getRating5Count();
                    entity.setTotalReviews(total);

                    if (total > 0) {
                        int sum = entity.getRating1Count() * 1 + entity.getRating2Count() * 2
                                + entity.getRating3Count() * 3 + entity.getRating4Count() * 4
                                + entity.getRating5Count() * 5;
                        entity.setAverageRating(BigDecimal.valueOf(sum)
                                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP));
                    } else {
                        entity.setAverageRating(null);
                    }

                    if (increment) {
                        entity.setLastReviewAt(Instant.now());
                    }
                    entity.setUpdatedAt(Instant.now());

                    return repository.save(entity);
                })
                .map(mapper::toDomain);
    }
}
