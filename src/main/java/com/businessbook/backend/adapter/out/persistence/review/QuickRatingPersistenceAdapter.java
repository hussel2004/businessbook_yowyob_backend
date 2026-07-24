package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.QuickRating;
import com.businessbook.backend.domain.review.port.out.QuickRatingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for QuickRating.
 */
@Component
@RequiredArgsConstructor
public class QuickRatingPersistenceAdapter implements QuickRatingRepository {

    private final QuickRatingR2dbcRepository repository;
    private final QuickRatingMapper mapper;

    @Override
    public Mono<QuickRating> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Mono<QuickRating> findByRatableTypeAndRatableIdAndActorId(String ratableType, UUID ratableId, UUID actorId) {
        return repository.findByRatableTypeAndRatableIdAndActorId(ratableType, ratableId, actorId)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<QuickRating> findByRatableTypeAndRatableId(String ratableType, UUID ratableId) {
        return repository.findByRatableTypeAndRatableId(ratableType, ratableId)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<QuickRating> findByActorId(UUID actorId) {
        return repository.findByActorId(actorId).map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByRatableTypeAndRatableIdAndActorId(String ratableType, UUID ratableId, UUID actorId) {
        return repository.existsByRatableTypeAndRatableIdAndActorId(ratableType, ratableId, actorId);
    }

    @Override
    public Mono<QuickRating> save(QuickRating rating) {
        return repository.save(mapper.toEntity(rating)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Long> countByRatableTypeAndRatableId(String ratableType, UUID ratableId) {
        return repository.countByRatableTypeAndRatableId(ratableType, ratableId);
    }

    @Override
    public Mono<Double> averageByRatableTypeAndRatableId(String ratableType, UUID ratableId) {
        return repository.averageByRatableTypeAndRatableId(ratableType, ratableId);
    }
}
