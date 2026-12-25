package com.businessbook.backend.domain.favorite.port.out;

import com.businessbook.backend.domain.favorite.model.Favorite;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface FavoriteRepository {
    Mono<Favorite> save(Favorite favorite);

    /** Sans effet si le favori appartient à quelqu'un d'autre. */
    Mono<Void> deleteByIdAndActorId(UUID id, UUID actorId);

    Flux<Favorite> findByActorId(UUID actorId, String favoritableType, int offset, int limit);

    Mono<Boolean> existsByActorIdAndFavoritableTypeAndFavoritableId(UUID actorId, String favoritableType,
            UUID favoritableId);

    Mono<Long> countByActorId(UUID actorId, String favoritableType);

    Mono<Long> countByFavoritableTypeAndFavoritableId(String favoritableType, UUID favoritableId);

    Mono<Void> deleteByActorIdAndFavoritableTypeAndFavoritableId(UUID actorId, String favoritableType,
            UUID favoritableId);
}
