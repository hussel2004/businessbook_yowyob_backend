package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for ReviewReport entities.
 */
@Repository
public interface ReviewReportR2dbcRepository extends ReactiveCrudRepository<ReviewReportEntity, UUID> {

    Flux<ReviewReportEntity> findByReviewId(UUID reviewId);

    Flux<ReviewReportEntity> findByStatus(String status);

    Flux<ReviewReportEntity> findByReporterId(UUID reporterId);

    Mono<Boolean> existsByReviewIdAndReporterId(UUID reviewId, UUID reporterId);

    Mono<Long> countByReviewIdAndStatus(UUID reviewId, String status);
}
