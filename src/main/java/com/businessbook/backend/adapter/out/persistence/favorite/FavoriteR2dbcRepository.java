package com.businessbook.backend.adapter.out.persistence.favorite;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
public interface FavoriteR2dbcRepository extends R2dbcRepository<FavoriteEntity, UUID> {

    @Query("SELECT * FROM favorite WHERE actor_id = :actorId " +
            "AND LOWER(favoritable_type) = LOWER(:favoritableType) AND favoritable_id = :favoritableId")
    Mono<FavoriteEntity> findByActorIdAndFavoritableTypeAndFavoritableId(
            UUID actorId, String favoritableType, UUID favoritableId);

    @Query("SELECT * FROM favorite WHERE actor_id = :actorId " +
            "AND (:favoritableType IS NULL OR LOWER(favoritable_type) = LOWER(:favoritableType)) " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<FavoriteEntity> findByActorId(UUID actorId, String favoritableType, int offset, int limit);

    @Query("SELECT EXISTS(SELECT 1 FROM favorite WHERE actor_id = :actorId " +
            "AND LOWER(favoritable_type) = LOWER(:favoritableType) AND favoritable_id = :favoritableId)")
    Mono<Boolean> existsByActorIdAndFavoritableTypeAndFavoritableId(
            UUID actorId, String favoritableType, UUID favoritableId);

    @Query("SELECT COUNT(*) FROM favorite WHERE actor_id = :actorId " +
            "AND (:favoritableType IS NULL OR LOWER(favoritable_type) = LOWER(:favoritableType))")
    Mono<Long> countByActorId(UUID actorId, String favoritableType);

    @Query("SELECT COUNT(*) FROM favorite WHERE LOWER(favoritable_type) = LOWER(:favoritableType) AND favoritable_id = :favoritableId")
    Mono<Long> countByFavoritableTypeAndFavoritableId(String favoritableType, UUID favoritableId);

    @Query("DELETE FROM favorite WHERE actor_id = :actorId AND LOWER(favoritable_type) = LOWER(:favoritableType) " +
            "AND favoritable_id = :favoritableId")
    Mono<Void> deleteByActorIdAndFavoritableTypeAndFavoritableId(
            UUID actorId, String favoritableType, UUID favoritableId);

    Mono<Void> deleteByIdAndActorId(UUID id, UUID actorId);
}
