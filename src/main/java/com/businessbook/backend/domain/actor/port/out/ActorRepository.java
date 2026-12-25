package com.businessbook.backend.domain.actor.port.out;

import com.businessbook.backend.domain.actor.model.Actor;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for actor persistence operations.
 */
public interface ActorRepository {

    Mono<Actor> findById(UUID id);

    Mono<Actor> findByUserId(UUID userId);

    Mono<Actor> findByEmail(String email);

    /** Ce qui a été saisi à l'inscription, gardé jusqu'à la première connexion. */
    record SignUp(String firstName, String lastName, String displayName, boolean business) {
    }

    Mono<Void> rememberSignUp(String email, SignUp signUp);

    /** Rend ce qui a été saisi à l'inscription et l'oublie. */
    Mono<SignUp> takeSignUp(String email);

    Mono<Actor> save(Actor actor);

    Mono<Actor> update(Actor actor);

    Mono<Void> delete(UUID id);
}
