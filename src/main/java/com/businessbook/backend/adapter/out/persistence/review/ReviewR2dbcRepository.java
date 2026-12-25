package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Review entities.
 */
@Repository
public interface ReviewR2dbcRepository extends ReactiveCrudRepository<ReviewEntity, UUID> {

    Flux<ReviewEntity> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    @Query("SELECT * FROM review WHERE reviewable_type = :reviewableType AND reviewable_id = :reviewableId AND status = 'published' AND deleted_at IS NULL ORDER BY created_at DESC")
    Flux<ReviewEntity> findPublishedByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    @Query("SELECT * FROM review WHERE author_id = :authorId AND deleted_at IS NULL ORDER BY created_at DESC")
    Flux<ReviewEntity> findByAuthorId(UUID authorId);

    Flux<ReviewEntity> findByStatus(String status);

    @Query("SELECT EXISTS (SELECT 1 FROM review WHERE author_id = :authorId AND reviewable_type = :reviewableType AND reviewable_id = :reviewableId AND deleted_at IS NULL)")
    Mono<Boolean> existsByAuthorIdAndReviewableTypeAndReviewableId(UUID authorId, String reviewableType,
            UUID reviewableId);

    Mono<Long> countByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    @Query("SELECT COUNT(*) FROM review WHERE reviewable_type = :reviewableType AND reviewable_id = :reviewableId AND rating = :rating AND deleted_at IS NULL")
    Mono<Long> countByReviewableTypeAndReviewableIdAndRating(String reviewableType, UUID reviewableId, Short rating);

    @Query("SELECT * FROM review WHERE reviewable_type = :reviewableType AND reviewable_id = :reviewableId AND status = 'published' AND deleted_at IS NULL ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<ReviewEntity> findByReviewableTypeAndReviewableIdPaged(String reviewableType, UUID reviewableId, int offset,
            int limit);

    @Query("SELECT * FROM review WHERE reviewable_type = :reviewableType AND reviewable_id = :reviewableId AND deleted_at IS NULL AND (:status = '' OR status = :status) ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<ReviewEntity> findForOwner(String reviewableType, UUID reviewableId, String status, int offset, int limit);

    @Query("SELECT COUNT(*) FROM review WHERE reviewable_type = :reviewableType AND reviewable_id = :reviewableId AND deleted_at IS NULL AND (:status = '' OR status = :status)")
    Mono<Long> countForOwner(String reviewableType, UUID reviewableId, String status);
}
