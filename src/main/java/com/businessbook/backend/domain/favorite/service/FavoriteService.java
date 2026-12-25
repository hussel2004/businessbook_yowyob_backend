package com.businessbook.backend.domain.favorite.service;

import com.businessbook.backend.domain.favorite.model.Favorite;
import com.businessbook.backend.domain.favorite.port.in.FavoriteUseCase;
import com.businessbook.backend.domain.favorite.port.out.FavoriteRepository;
import com.businessbook.backend.infrastructure.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteService implements FavoriteUseCase {

    private final FavoriteRepository favoriteRepository;

    @Override
    public Mono<Favorite> addFavorite(Favorite favorite) {
        log.info("ADD_FAVORITE: actorId={}, favoritableType='{}', favoritableId={}",
                favorite.getActorId(), favorite.getFavoritableType(), favorite.getFavoritableId());

        return favoriteRepository.existsByActorIdAndFavoritableTypeAndFavoritableId(
                favorite.getActorId(), favorite.getFavoritableType(), favorite.getFavoritableId())
                .doOnNext(exists -> log.info("ADD_FAVORITE: exists check result = {}", exists))
                .flatMap(exists -> {
                    if (exists) {
                        log.warn("ADD_FAVORITE: Already exists, returning Conflict");
                        return Mono.error(new ConflictException("Item already in favorites"));
                    }
                    if (favorite.getId() == null) {
                        favorite.setId(UUID.randomUUID());
                    }
                    if (favorite.getCreatedAt() == null) {
                        favorite.setCreatedAt(Instant.now());
                    }
                    log.info("ADD_FAVORITE: Attempting to save new favorite with id={}", favorite.getId());
                    return favoriteRepository.save(favorite)
                            .doOnSuccess(
                                    saved -> log.info("ADD_FAVORITE: Successfully saved favorite id={}", saved.getId()))
                            .doOnError(e -> log.error("ADD_FAVORITE: Save failed with error: {}", e.getMessage()));
                });
    }

    @Override
    public Mono<Void> removeFavorite(UUID actorId, UUID id) {
        return favoriteRepository.deleteByIdAndActorId(id, actorId);
    }

    @Override
    public Mono<Void> removeFavoriteByTarget(UUID actorId, String favoritableType, UUID favoritableId) {
        return favoriteRepository.deleteByActorIdAndFavoritableTypeAndFavoritableId(actorId, favoritableType,
                favoritableId);
    }

    @Override
    public Flux<Favorite> getFavoritesByActor(UUID actorId, String favoritableType, int page, int size) {
        int offset = page * size;
        return favoriteRepository.findByActorId(actorId, favoritableType, offset, size);
    }

    @Override
    public Mono<Boolean> isFavorite(UUID actorId, String favoritableType, UUID favoritableId) {
        log.info("IS_FAVORITE: actorId={}, favoritableType='{}', favoritableId={}",
                actorId, favoritableType, favoritableId);
        return favoriteRepository.existsByActorIdAndFavoritableTypeAndFavoritableId(actorId, favoritableType,
                favoritableId)
                .doOnNext(result -> log.info("IS_FAVORITE: result = {}", result));
    }

    @Override
    public Mono<Long> countFavorites(UUID actorId, String favoritableType) {
        return favoriteRepository.countByActorId(actorId, favoritableType);
    }

    @Override
    public Mono<Long> countFavoritesForTarget(String favoritableType, UUID favoritableId) {
        return favoriteRepository.countByFavoritableTypeAndFavoritableId(favoritableType, favoritableId);
    }
}
