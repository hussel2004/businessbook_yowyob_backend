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

    Mono<Actor> save(Actor actor);

    Mono<Actor> update(Actor actor);

    Mono<Void> delete(UUID id);
}
