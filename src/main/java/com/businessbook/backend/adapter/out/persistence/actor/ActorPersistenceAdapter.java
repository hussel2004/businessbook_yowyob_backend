package com.businessbook.backend.adapter.out.persistence.actor;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter implementing the ActorRepository port.
 */
@Component
@RequiredArgsConstructor
public class ActorPersistenceAdapter implements ActorRepository {

    private final ActorR2dbcRepository actorRepository;
    private final ActorMapper actorMapper;

    @Override
    public Mono<Actor> findById(UUID id) {
        return actorRepository.findById(id)
                .map(actorMapper::toDomain);
    }

    @Override
    public Mono<Actor> findByUserId(UUID userId) {
        return actorRepository.findByUserId(userId)
                .map(actorMapper::toDomain);
    }

    @Override
    public Mono<Actor> save(Actor actor) {
        ActorEntity entity = actorMapper.toEntity(actor);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        entity.setUpdatedAt(Instant.now());
        return actorRepository.save(entity)
                .map(actorMapper::toDomain);
    }

    @Override
    public Mono<Actor> update(Actor actor) {
        return save(actor);
    }

    @Override
    public Mono<Void> delete(UUID id) {
        return actorRepository.deleteById(id);
    }
}
