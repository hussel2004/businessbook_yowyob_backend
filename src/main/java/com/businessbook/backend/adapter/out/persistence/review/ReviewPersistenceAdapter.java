package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.Review;
import com.businessbook.backend.domain.review.port.out.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for Review.
 */
@Component
@RequiredArgsConstructor
public class ReviewPersistenceAdapter implements ReviewRepository {

    private final ReviewR2dbcRepository repository;
    private final ReviewMapper mapper;

    @Override
    public Mono<Review> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Flux<Review> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId) {
        return repository.findByReviewableTypeAndReviewableId(reviewableType, reviewableId)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<Review> findPublishedByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId) {
        return repository.findPublishedByReviewableTypeAndReviewableId(reviewableType, reviewableId)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<Review> findByAuthorId(UUID authorId) {
        return repository.findByAuthorId(authorId).map(mapper::toDomain);
    }

    @Override
    public Flux<Review> findByStatus(String status) {
        return repository.findByStatus(status).map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByAuthorIdAndReviewableTypeAndReviewableId(UUID authorId, String reviewableType,
            UUID reviewableId) {
        return repository.existsByAuthorIdAndReviewableTypeAndReviewableId(authorId, reviewableType, reviewableId);
    }

    @Override
    public Flux<Review> findForOwner(String reviewableType, UUID reviewableId, String status, int offset, int limit) {
        return repository.findForOwner(reviewableType, reviewableId, status == null ? "" : status, offset, limit)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Long> countForOwner(String reviewableType, UUID reviewableId, String status) {
        return repository.countForOwner(reviewableType, reviewableId, status == null ? "" : status);
    }

    @Override
    public Mono<Review> save(Review review) {
        return repository.save(mapper.toEntity(review)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Long> countByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId) {
        return repository.countByReviewableTypeAndReviewableId(reviewableType, reviewableId);
    }

    @Override
    public Mono<Long> countByReviewableTypeAndReviewableIdAndRating(String reviewableType, UUID reviewableId,
            Short rating) {
        return repository.countByReviewableTypeAndReviewableIdAndRating(reviewableType, reviewableId, rating);
    }

    @Override
    public Flux<Review> findByReviewableTypeAndReviewableIdPaged(String reviewableType, UUID reviewableId, int offset,
            int limit) {
        return repository.findByReviewableTypeAndReviewableIdPaged(reviewableType, reviewableId, offset, limit)
                .map(mapper::toDomain);
    }
}
