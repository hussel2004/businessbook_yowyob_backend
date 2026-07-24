package com.businessbook.backend.adapter.out.persistence.review;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for QuickRating entities.
 */
@Repository
public interface QuickRatingR2dbcRepository extends ReactiveCrudRepository<QuickRatingEntity, UUID> {

    Mono<QuickRatingEntity> findByRatableTypeAndRatableIdAndActorId(String ratableType, UUID ratableId, UUID actorId);

    Flux<QuickRatingEntity> findByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    Flux<QuickRatingEntity> findByActorId(UUID actorId);

    Mono<Boolean> existsByRatableTypeAndRatableIdAndActorId(String ratableType, UUID ratableId, UUID actorId);

    Mono<Long> countByRatableTypeAndRatableId(String ratableType, UUID ratableId);

    @Query("SELECT AVG(rating) FROM quick_rating WHERE ratable_type = :ratableType AND ratable_id = :ratableId")
    Mono<Double> averageByRatableTypeAndRatableId(String ratableType, UUID ratableId);
}
