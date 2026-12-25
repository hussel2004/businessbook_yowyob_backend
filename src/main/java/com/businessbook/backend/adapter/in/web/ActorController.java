package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.ActorResponse;
import com.businessbook.backend.adapter.in.web.dto.UpdateActorRequest;
import com.businessbook.backend.adapter.in.web.dto.UploadAvatarRequest;
import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.service.ActorService;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for actor (profile) endpoints.
 */
@RestController
@RequestMapping("/api/actors")
@RequiredArgsConstructor
@Tag(name = "Actors", description = "Actor profile management endpoints")
public class ActorController {

    private final ActorService actorService;

    /**
     * Get current user's profile.
     * GET /api/actors/me
     */
    @GetMapping("/me")
    @Operation(summary = "Get my profile", description = "Get the current authenticated user's actor profile")
    public Mono<ActorResponse> getMyProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return actorService.getOrCreateActor(user.getId())
                .map(this::toResponse);
    }

    /**
     * Update current user's profile.
     * PUT /api/actors/me
     */
    @PutMapping("/me")
    @Operation(summary = "Update my profile", description = "Update the current authenticated user's actor profile")
    public Mono<ActorResponse> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateActorRequest request) {
        Actor update = Actor.builder()
                .displayName(request.displayName())
                .firstName(request.firstName())
                .lastName(request.lastName())
                .bio(request.bio())
                .city(request.city())
                .countryCode(request.countryCode())
                .languagePreference(request.languagePreference())
                .timezone(request.timezone())
                .build();
        return actorService.getOrCreateActor(user.getId())
                .then(actorService.updateMyProfile(user.getId(), update))
                .map(this::toResponse);
    }

    /**
     * Self-service upgrade to business owner, so the current user can create organizations.
     * POST /api/actors/me/become-business-owner
     */
    @PostMapping("/me/become-business-owner")
    @Operation(summary = "Become a business owner", description = "Upgrade the current authenticated user to a business owner account")
    public Mono<ActorResponse> becomeBusinessOwner(@AuthenticationPrincipal AuthenticatedUser user) {
        return actorService.becomeBusinessOwner(user.getId())
                .map(this::toResponse);
    }

    /**
     * Get a public actor profile by ID.
     * GET /api/actors/{id}
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get public profile", description = "Get a public actor profile by ID")
    public Mono<ActorResponse> getPublicProfile(@PathVariable UUID id) {
        return actorService.getPublicProfile(id)
                .map(this::toResponse);
    }

    /**
     * Upload/update avatar for current user's profile.
     * POST /api/actors/me/avatar
     */
    @PostMapping("/me/avatar")
    @Operation(summary = "Update avatar", description = "Upload or update avatar for the current user's profile")
    public Mono<ActorResponse> updateAvatar(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UploadAvatarRequest request) {
        return actorService.getOrCreateActor(user.getId())
                .then(actorService.updateAvatar(user.getId(), request.avatarUrl(), request.thumbnailUrl()))
                .map(this::toResponse);
    }

    private ActorResponse toResponse(Actor actor) {
        return new ActorResponse(
                actor.getId(),
                actor.getUserId(),
                actor.getActorType(),
                actor.getDisplayName(),
                actor.getFirstName(),
                actor.getLastName(),
                actor.getFullName(),
                actor.getBio(),
                actor.getAvatarUrl(),
                actor.getAvatarThumbnailUrl(),
                actor.getCity(),
                actor.getCountryCode(),
                actor.getLanguagePreference(),
                actor.getTimezone(),
                actor.getAccountType() != null ? actor.getAccountType().name() : "VISITOR",
                actor.getCreatedAt(),
                actor.getUpdatedAt());
    }
}
