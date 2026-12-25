package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewStats;
import com.businessbook.backend.domain.review.port.out.ReviewStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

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
    public Mono<ReviewStats> refresh(String reviewableType, UUID reviewableId) {
        return repository.refresh(reviewableType, reviewableId)
                .then(findByReviewableTypeAndReviewableId(reviewableType, reviewableId));
    }
}
