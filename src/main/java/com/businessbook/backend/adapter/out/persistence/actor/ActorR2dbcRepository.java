package com.businessbook.backend.adapter.out.persistence.actor;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for actor persistence.
 */
@Repository
public interface ActorR2dbcRepository extends ReactiveCrudRepository<ActorEntity, UUID> {

    Mono<ActorEntity> findByUserId(UUID userId);
}
