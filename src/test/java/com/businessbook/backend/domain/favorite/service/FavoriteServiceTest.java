package com.businessbook.backend.domain.favorite.service;

import com.businessbook.backend.domain.favorite.model.Favorite;
import com.businessbook.backend.domain.favorite.port.out.FavoriteRepository;
import com.businessbook.backend.infrastructure.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private FavoriteRepository favoriteRepository;

    private FavoriteService favoriteService;

    @BeforeEach
    void setUp() {
        favoriteService = new FavoriteService(favoriteRepository);
    }

    @Test
    void addFavorite_shouldSaveWhenNotExists() {
        Favorite favorite = Favorite.builder()
                .actorId(UUID.randomUUID())
                .favoritableType("ORGANIZATION")
                .favoritableId(UUID.randomUUID())
                .build();

        when(favoriteRepository.existsByActorIdAndFavoritableTypeAndFavoritableId(any(), any(), any()))
                .thenReturn(Mono.just(false));
        when(favoriteRepository.save(any(Favorite.class)))
                .thenReturn(Mono.just(favorite));

        StepVerifier.create(favoriteService.addFavorite(favorite))
                .expectNext(favorite)
                .verifyComplete();

        verify(favoriteRepository).save(any(Favorite.class));
    }

    @Test
    void addFavorite_shouldErrorWhenExists() {
        Favorite favorite = Favorite.builder()
                .actorId(UUID.randomUUID())
                .favoritableType("ORGANIZATION")
                .favoritableId(UUID.randomUUID())
                .build();

        when(favoriteRepository.existsByActorIdAndFavoritableTypeAndFavoritableId(any(), any(), any()))
                .thenReturn(Mono.just(true));

        StepVerifier.create(favoriteService.addFavorite(favorite))
                .expectError(ConflictException.class)
                .verify();

        verify(favoriteRepository, never()).save(any(Favorite.class));
    }

    @Test
    void removeFavorite_shouldDelete() {
        UUID id = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        when(favoriteRepository.deleteByIdAndActorId(id, actorId)).thenReturn(Mono.empty());

        StepVerifier.create(favoriteService.removeFavorite(actorId, id))
                .verifyComplete();
    }

    @Test
    void getFavoritesByActor_shouldReturnFlux() {
        Favorite f1 = Favorite.builder().id(UUID.randomUUID()).build();
        Favorite f2 = Favorite.builder().id(UUID.randomUUID()).build();

        when(favoriteRepository.findByActorId(any(), any(), anyInt(), anyInt()))
                .thenReturn(Flux.just(f1, f2));

        StepVerifier.create(favoriteService.getFavoritesByActor(UUID.randomUUID(), "ORGANIZATION", 0, 10))
                .expectNextCount(2)
                .verifyComplete();
    }
}
