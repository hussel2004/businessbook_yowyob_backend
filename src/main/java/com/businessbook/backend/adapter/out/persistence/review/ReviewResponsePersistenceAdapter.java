package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewResponse;
import com.businessbook.backend.domain.review.port.out.ReviewResponseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for ReviewResponse.
 */
@Component
@RequiredArgsConstructor
public class ReviewResponsePersistenceAdapter implements ReviewResponseRepository {

    private final ReviewResponseR2dbcRepository repository;
    private final ReviewResponseMapper mapper;

    @Override
    public Mono<ReviewResponse> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Mono<ReviewResponse> findByReviewId(UUID reviewId) {
        return repository.findByReviewId(reviewId).map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByReviewId(UUID reviewId) {
        return repository.existsByReviewId(reviewId);
    }

    @Override
    public Mono<ReviewResponse> save(ReviewResponse response) {
        return repository.save(mapper.toEntity(response)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> deleteByReviewId(UUID reviewId) {
        return repository.deleteByReviewId(reviewId);
    }
}
