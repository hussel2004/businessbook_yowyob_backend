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
     * Get existing actor or create a minimal one for first-time kernel users.
     */
    Mono<Actor> getOrCreateActor(UUID userId);

    /** Garde le nom et le type de compte saisis à l'inscription : le kernel ne les redonne pas à la connexion. */
    Mono<Void> rememberSignUp(String email, String firstName, String lastName, String displayName, boolean business);

    /**
     * Self-service upgrade: mark the current user's actor as a business owner
     * so they can create organizations.
     */
    Mono<Actor> becomeBusinessOwner(UUID userId);
}
