package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewVote;
import com.businessbook.backend.domain.review.port.out.ReviewVoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for ReviewVote.
 */
@Component
@RequiredArgsConstructor
public class ReviewVotePersistenceAdapter implements ReviewVoteRepository {

    private final ReviewVoteR2dbcRepository repository;
    private final ReviewVoteMapper mapper;

    @Override
    public Mono<ReviewVote> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Mono<ReviewVote> findByReviewIdAndActorIdAndVoteType(UUID reviewId, UUID actorId, String voteType) {
        return repository.findByReviewIdAndActorIdAndVoteType(reviewId, actorId, voteType)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<ReviewVote> findByReviewId(UUID reviewId) {
        return repository.findByReviewId(reviewId).map(mapper::toDomain);
    }

    @Override
    public Flux<ReviewVote> findByActorId(UUID actorId) {
        return repository.findByActorId(actorId).map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByReviewIdAndActorId(UUID reviewId, UUID actorId) {
        return repository.existsByReviewIdAndActorId(reviewId, actorId);
    }

    @Override
    public Mono<ReviewVote> save(ReviewVote vote) {
        return repository.save(mapper.toEntity(vote)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> deleteByReviewId(UUID reviewId) {
        return repository.deleteByReviewId(reviewId);
    }

    @Override
    public Mono<Long> countHelpfulByReviewId(UUID reviewId) {
        return repository.countHelpfulByReviewId(reviewId);
    }

    @Override
    public Mono<Long> countNotHelpfulByReviewId(UUID reviewId) {
        return repository.countNotHelpfulByReviewId(reviewId);
    }
}
