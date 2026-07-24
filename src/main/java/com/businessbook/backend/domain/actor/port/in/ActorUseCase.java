package com.businessbook.backend.domain.actor.port.in;

import com.businessbook.backend.domain.actor.model.Actor;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface defining actor (profile) use cases.
 */
public interface ActorUseCase {

    /**
     * Get current user's actor profile.
     */
    Mono<Actor> getMyProfile(UUID userId);

    /**
     * Update current user's actor profile.
     */
    Mono<Actor> updateMyProfile(UUID userId, Actor actor);

    /**
     * Get a public actor profile by ID.
     */
    Mono<Actor> getPublicProfile(UUID actorId);

    /**
     * Update avatar URL for current user's actor.
     */
    Mono<Actor> updateAvatar(UUID userId, String avatarUrl, String thumbnailUrl);

    /**
     * Get existing actor or create a minimal one for first-time kernel users.
     */
    Mono<Actor> getOrCreateActor(UUID userId);

    /**
     * Self-service upgrade: mark the current user's actor as a business owner
     * so they can create organizations.
     */
    Mono<Actor> becomeBusinessOwner(UUID userId);
}
