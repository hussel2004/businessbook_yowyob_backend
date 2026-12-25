package com.businessbook.backend.domain.favorite.port.in;

import com.businessbook.backend.domain.favorite.model.Favorite;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface FavoriteUseCase {
    Mono<Favorite> addFavorite(Favorite favorite);

    Mono<Void> removeFavorite(UUID actorId, UUID id);

    Mono<Void> removeFavoriteByTarget(UUID actorId, String favoritableType, UUID favoritableId);

    Flux<Favorite> getFavoritesByActor(UUID actorId, String favoritableType, int page, int size);

    Mono<Boolean> isFavorite(UUID actorId, String favoritableType, UUID favoritableId);

    Mono<Long> countFavorites(UUID actorId, String favoritableType);

    Mono<Long> countFavoritesForTarget(String favoritableType, UUID favoritableId);
}
