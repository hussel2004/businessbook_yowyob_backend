package com.businessbook.backend.adapter.out.persistence.actor;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for actor persistence.
 */
@Repository
public interface ActorR2dbcRepository extends ReactiveCrudRepository<ActorEntity, UUID> {

    // LIMIT 1 : des doublons créés avant l'index unique ne doivent pas bloquer la connexion
    @Query("SELECT * FROM actor WHERE user_id = :userId ORDER BY created_at LIMIT 1")
    Mono<ActorEntity> findByUserId(UUID userId);

    @Query("SELECT * FROM actor WHERE LOWER(email) = LOWER(:email) ORDER BY created_at LIMIT 1")
    Mono<ActorEntity> findByEmail(String email);
}
