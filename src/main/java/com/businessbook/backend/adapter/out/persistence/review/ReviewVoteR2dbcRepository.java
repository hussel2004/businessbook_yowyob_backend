package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for ReviewVote entities.
 */
@Repository
public interface ReviewVoteR2dbcRepository extends ReactiveCrudRepository<ReviewVoteEntity, UUID> {

    Mono<ReviewVoteEntity> findByReviewIdAndActorIdAndVoteType(UUID reviewId, UUID actorId, String voteType);

    Flux<ReviewVoteEntity> findByReviewId(UUID reviewId);

    Flux<ReviewVoteEntity> findByActorId(UUID actorId);

    Mono<Boolean> existsByReviewIdAndActorId(UUID reviewId, UUID actorId);

    Mono<Void> deleteByReviewId(UUID reviewId);

    @Query("SELECT COUNT(*) FROM review_vote WHERE review_id = :reviewId AND vote_type = 'helpful'")
    Mono<Long> countHelpfulByReviewId(UUID reviewId);

    @Query("SELECT COUNT(*) FROM review_vote WHERE review_id = :reviewId AND vote_type = 'not_helpful'")
    Mono<Long> countNotHelpfulByReviewId(UUID reviewId);
}
