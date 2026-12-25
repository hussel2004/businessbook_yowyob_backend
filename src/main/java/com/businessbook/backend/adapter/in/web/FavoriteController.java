package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.AddFavoriteRequest;
import com.businessbook.backend.adapter.in.web.dto.FavoriteResponse;
import com.businessbook.backend.adapter.in.web.support.OrganizationPresenter;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import com.businessbook.backend.domain.analytics.port.in.AnalyticsUseCase;
import com.businessbook.backend.domain.favorite.model.Favorite;
import com.businessbook.backend.domain.favorite.port.in.FavoriteUseCase;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
@Tag(name = "Favorites", description = "Favorite management operations")
public class FavoriteController {

        private final FavoriteUseCase favoriteUseCase;
        private final OrganizationRepository organizationRepository;
        private final CurrentActor currentActor;
        private final AnalyticsUseCase analytics;
        private final OrganizationPresenter presenter;

        @PostMapping
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Add a favorite")
        public Mono<FavoriteResponse> addFavorite(@Valid @RequestBody AddFavoriteRequest request) {
                return currentActor.require()
                                .flatMap(actor -> {
                                        Favorite favorite = Favorite.builder()
                                                        .actorId(actor.getId()) // Use Actor's ID, not User's ID
                                                        .favoritableType(request.getFavoritableType().toLowerCase())
                                                        .favoritableId(request.getFavoritableId())
                                                        .notes(request.getNotes())
                                                        .build();
                                        return favoriteUseCase.addFavorite(favorite);
                                })
                                .flatMap(favorite -> analytics.trackClick(new AnalyticsUseCase.TrackEventCommand(
                                                favorite.getFavoritableType(), favorite.getFavoritableId(),
                                                AnalyticsEvent.EVENT_FAVORITE, favorite.getActorId(),
                                                null, null, null, null, null, null, null, null, null))
                                                .thenReturn(favorite))
                                .map(this::toResponse);
        }

        @GetMapping
        @Operation(summary = "List user's favorites")
        public Flux<Object> getFavorites(
                        @RequestParam(required = false) String type,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                boolean entreprises = type == null || "organization".equalsIgnoreCase(type);
                Flux<Favorite> favoris = currentActor.require()
                                .flatMapMany(actor -> favoriteUseCase.getFavoritesByActor(actor.getId(),
                                                entreprises ? "organization" : type.toLowerCase(), page, size));
                if (!entreprises) {
                        return favoris.map(this::toResponse);
                }
                return presenter.present(favoris
                                .flatMapSequential(favori -> organizationRepository.findById(favori.getFavoritableId()))
                                .filter(org -> org.getDeletedAt() == null && !"suspended".equals(org.getStatus())))
                                .cast(Object.class);
        }

        @GetMapping("/check")
        @Operation(summary = "Check if item is in favorites")
        public Mono<Boolean> isFavorite(
                        @RequestParam String type,
                        @RequestParam UUID id) {
                return currentActor.require()
                                .flatMap(actor -> favoriteUseCase.isFavorite(actor.getId(), type.toLowerCase(), id))
                                .defaultIfEmpty(false);
        }

        @GetMapping("/count")
        @Operation(summary = "Count user's favorites")
        public Mono<Long> countFavorites(@RequestParam(required = false) String type) {
                return currentActor.require()
                                .flatMap(actor -> favoriteUseCase.countFavorites(
                                                actor.getId(),
                                                type != null ? type.toLowerCase() : null));
        }

        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Remove a favorite by ID")
        public Mono<Void> removeFavorite(@PathVariable UUID id) {
                return currentActor.requireId()
                                .flatMap(actorId -> favoriteUseCase.removeFavorite(actorId, id));
        }

        @DeleteMapping
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Remove a favorite by target")
        public Mono<Void> removeFavoriteByTarget(
                        @RequestParam String type,
                        @RequestParam UUID id) {
                return currentActor.require()
                                .flatMap(actor -> favoriteUseCase.removeFavoriteByTarget(
                                                actor.getId(),
                                                type.toLowerCase(),
                                                id));
        }

        private FavoriteResponse toResponse(Favorite favorite) {
                return FavoriteResponse.builder()
                                .id(favorite.getId())
                                .favoritableType(favorite.getFavoritableType())
                                .favoritableId(favorite.getFavoritableId())
                                .notes(favorite.getNotes())
                                .createdAt(favorite.getCreatedAt())
                                .build();
        }
}
