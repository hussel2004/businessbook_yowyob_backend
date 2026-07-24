package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for ReviewResponse entities.
 */
@Repository
public interface ReviewResponseR2dbcRepository extends ReactiveCrudRepository<ReviewResponseEntity, UUID> {

    Mono<ReviewResponseEntity> findByReviewId(UUID reviewId);

    Mono<Boolean> existsByReviewId(UUID reviewId);

    Mono<Void> deleteByReviewId(UUID reviewId);
}
