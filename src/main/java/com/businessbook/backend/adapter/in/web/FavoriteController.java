package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.AddFavoriteRequest;
import com.businessbook.backend.adapter.in.web.dto.FavoriteResponse;
import com.businessbook.backend.domain.favorite.model.Favorite;
import com.businessbook.backend.domain.favorite.port.in.FavoriteUseCase;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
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
@lombok.extern.slf4j.Slf4j
public class FavoriteController {

        private final FavoriteUseCase favoriteUseCase;
        private final com.businessbook.backend.domain.organization.port.out.OrganizationRepository organizationRepository;
        private final com.businessbook.backend.domain.actor.port.out.ActorRepository actorRepository;

        @PostMapping
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Add a favorite")
        public Mono<FavoriteResponse> addFavorite(@Valid @RequestBody AddFavoriteRequest request) {
                return SecurityContextUtils.getActorId() // This returns userId from JWT
                                .flatMap(userId -> actorRepository.findByUserId(userId)) // Lookup Actor by userId
                                .flatMap(actor -> {
                                        Favorite favorite = Favorite.builder()
                                                        .actorId(actor.getId()) // Use Actor's ID, not User's ID
                                                        .favoritableType(request.getFavoritableType().toLowerCase())
                                                        .favoritableId(request.getFavoritableId())
                                                        .notes(request.getNotes())
                                                        .build();
                                        return favoriteUseCase.addFavorite(favorite);
                                })
                                .map(this::toResponse);
        }

        @GetMapping
        @Operation(summary = "List user's favorites")
        public Flux<Object> getFavorites(
                        @RequestParam(required = false) String type,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {

                // If type is explicitly organization or null (default), we try to fetch
                // organizations
                boolean fetchOrganizations = type == null || "organization".equalsIgnoreCase(type);

                return SecurityContextUtils.getActorId()
                                .flatMap(userId -> actorRepository.findByUserId(userId))
                                .flatMapMany(actor -> favoriteUseCase.getFavoritesByActor(
                                                actor.getId(),
                                                type != null ? type.toLowerCase() : null,
                                                page,
                                                size))
                                .flatMap(favorite -> {
                                        if (fetchOrganizations && "organization"
                                                        .equalsIgnoreCase(favorite.getFavoritableType())) {
                                                return organizationRepository.findById(favorite.getFavoritableId())
                                                                .map(this::toOrganizationSummaryResponse)
                                                                .cast(Object.class)
                                                                .defaultIfEmpty(toResponse(favorite)); // Fallback if
                                                                                                       // org not found
                                        }
                                        return Mono.just(toResponse(favorite));
                                });
        }

        @GetMapping("/check")
        @Operation(summary = "Check if item is in favorites")
        public Mono<Boolean> isFavorite(
                        @RequestParam String type,
                        @RequestParam UUID id) {
                log.info("CHECK_FAVORITE: Checking favorite for type='{}', id={}", type, id);
                return SecurityContextUtils.getActorId()
                                .doOnNext(userId -> log.info("CHECK_FAVORITE: userId from JWT = {}", userId))
                                .flatMap(userId -> actorRepository.findByUserId(userId))
                                .doOnNext(actor -> log.info("CHECK_FAVORITE: Found actor with id = {}", actor.getId()))
                                .flatMap(actor -> favoriteUseCase.isFavorite(actor.getId(), type.toLowerCase(), id))
                                .doOnNext(result -> log.info("CHECK_FAVORITE: isFavorite result = {}", result));
        }

        @GetMapping("/count")
        @Operation(summary = "Count user's favorites")
        public Mono<Long> countFavorites(@RequestParam(required = false) String type) {
                return SecurityContextUtils.getActorId()
                                .flatMap(userId -> actorRepository.findByUserId(userId))
                                .flatMap(actor -> favoriteUseCase.countFavorites(
                                                actor.getId(),
                                                type != null ? type.toLowerCase() : null));
        }

        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Remove a favorite by ID")
        public Mono<Void> removeFavorite(@PathVariable UUID id) {
                return favoriteUseCase.removeFavorite(id);
        }

        @DeleteMapping
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Remove a favorite by target")
        public Mono<Void> removeFavoriteByTarget(
                        @RequestParam String type,
                        @RequestParam UUID id) {
                return SecurityContextUtils.getActorId()
                                .flatMap(userId -> actorRepository.findByUserId(userId))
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

        private com.businessbook.backend.adapter.in.web.dto.OrganizationResponse toOrganizationSummaryResponse(
                        com.businessbook.backend.domain.organization.model.Organization org) {
                // reuse the same struct as OrganizationController
                return new com.businessbook.backend.adapter.in.web.dto.OrganizationResponse(
                                org.getId(),
                                org.getOwnerId(),
                                org.getCode(),
                                org.getLongName(),
                                org.getShortName(),
                                org.getSlug(),
                                org.getTagline(),
                                org.getDescription(),
                                org.getLogoUrl(),
                                org.getLogoThumbnailUrl(),
                                org.getCoverImageUrl(),
                                org.getLegalForm(),
                                org.getRegistrationNumber(),
                                org.getTaxNumber(),
                                org.getYearFounded(),
                                org.getEmployeeCountRange(),
                                org.getAnnualRevenueRange(),
                                org.getCapital(),
                                org.getWebsiteUrl(),
                                org.getSpokenLanguages(),
                                org.getAcceptedPaymentMethods(),
                                org.getStatus(),
                                org.getIsVerified(),
                                org.getVerifiedAt(),
                                org.getIsFeatured(),
                                org.getFeaturedUntil(),
                                org.getKeywords(),
                                org.getCategoryIds() != null && !org.getCategoryIds().isEmpty()
                                                ? org.getCategoryIds().get(0)
                                                : null,
                                org.getProfileCompletionPct(),
                                org.getCreatedAt(),
                                org.getUpdatedAt(),
                                java.util.Collections.emptyList() // contacts not needed for summary
                );
        }
}
