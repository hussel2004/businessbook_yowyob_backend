package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for ReviewStats entities.
 */
@Repository
public interface ReviewStatsR2dbcRepository extends ReactiveCrudRepository<ReviewStatsEntity, UUID> {

    Mono<ReviewStatsEntity> findByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);

    @Modifying
    @Query("""
            INSERT INTO review_stats (id, reviewable_type, reviewable_id, total_reviews, average_rating,
                rating_1_count, rating_2_count, rating_3_count, rating_4_count, rating_5_count, last_review_at, updated_at)
            SELECT gen_random_uuid(), :reviewableType, :reviewableId, COUNT(*), ROUND(AVG(rating), 1),
                COUNT(*) FILTER (WHERE rating = 1), COUNT(*) FILTER (WHERE rating = 2),
                COUNT(*) FILTER (WHERE rating = 3), COUNT(*) FILTER (WHERE rating = 4),
                COUNT(*) FILTER (WHERE rating = 5), MAX(created_at), now()
            FROM review
            WHERE reviewable_type = :reviewableType AND reviewable_id = :reviewableId
              AND status = 'published' AND deleted_at IS NULL
            ON CONFLICT (reviewable_type, reviewable_id) DO UPDATE SET
                total_reviews = EXCLUDED.total_reviews, average_rating = EXCLUDED.average_rating,
                rating_1_count = EXCLUDED.rating_1_count, rating_2_count = EXCLUDED.rating_2_count,
                rating_3_count = EXCLUDED.rating_3_count, rating_4_count = EXCLUDED.rating_4_count,
                rating_5_count = EXCLUDED.rating_5_count, last_review_at = EXCLUDED.last_review_at,
                updated_at = EXCLUDED.updated_at""")
    Mono<Integer> refresh(String reviewableType, UUID reviewableId);

    Mono<Void> deleteByReviewableTypeAndReviewableId(String reviewableType, UUID reviewableId);
}
