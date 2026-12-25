package com.businessbook.backend.adapter.out.persistence.favorite;

import com.businessbook.backend.domain.favorite.model.Favorite;
import com.businessbook.backend.domain.favorite.port.out.FavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FavoritePersistenceAdapter implements FavoriteRepository {

    private final FavoriteR2dbcRepository repository;
    private final FavoriteMapper mapper;

    @Override
    public Mono<Favorite> save(Favorite favorite) {
        FavoriteEntity entity = mapper.toEntity(favorite);
        // FORCE INSERT for new entities with manual ID
        if (favorite.getId() != null && favorite.getCreatedAt() != null) {
            entity.setNewFavorite(true);
        }
        return repository.save(entity)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteByIdAndActorId(UUID id, UUID actorId) {
        return repository.deleteByIdAndActorId(id, actorId);
    }

    @Override
    public Flux<Favorite> findByActorId(UUID actorId, String favoritableType, int offset, int limit) {
        return repository.findByActorId(actorId, favoritableType, offset, limit)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByActorIdAndFavoritableTypeAndFavoritableId(UUID actorId, String favoritableType,
            UUID favoritableId) {
        return repository.existsByActorIdAndFavoritableTypeAndFavoritableId(actorId, favoritableType, favoritableId);
    }

    @Override
    public Mono<Long> countByActorId(UUID actorId, String favoritableType) {
        return repository.countByActorId(actorId, favoritableType);
    }

    @Override
    public Mono<Long> countByFavoritableTypeAndFavoritableId(String favoritableType, UUID favoritableId) {
        return repository.countByFavoritableTypeAndFavoritableId(favoritableType, favoritableId);
    }

    @Override
    public Mono<Void> deleteByActorIdAndFavoritableTypeAndFavoritableId(UUID actorId, String favoritableType,
            UUID favoritableId) {
        return repository.deleteByActorIdAndFavoritableTypeAndFavoritableId(actorId, favoritableType, favoritableId);
    }
}
