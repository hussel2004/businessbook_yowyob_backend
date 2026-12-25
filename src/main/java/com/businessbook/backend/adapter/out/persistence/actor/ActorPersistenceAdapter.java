package com.businessbook.backend.adapter.out.persistence.actor;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.user.model.AccountType;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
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
    private final DatabaseClient databaseClient;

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
    public Mono<Actor> findByEmail(String email) {
        return actorRepository.findByEmail(email.trim())
                .map(actorMapper::toDomain);
    }

    @Override
    public Mono<Void> rememberSignUp(String email, SignUp signUp) {
        return databaseClient.sql("""
                        INSERT INTO signup_profile (email, first_name, last_name, display_name, account_type)
                        VALUES (LOWER(:email), NULLIF(:prenom, ''), NULLIF(:nom, ''), NULLIF(:affichage, ''), :type)
                        ON CONFLICT (email) DO UPDATE SET first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name,
                            display_name = EXCLUDED.display_name, account_type = EXCLUDED.account_type""")
                .bind("email", email.trim()).bind("prenom", texte(signUp.firstName()))
                .bind("nom", texte(signUp.lastName())).bind("affichage", texte(signUp.displayName()))
                .bind("type", (signUp.business() ? AccountType.BUSINESS : AccountType.VISITOR).name())
                .then();
    }

    @Override
    public Mono<SignUp> takeSignUp(String email) {
        return databaseClient.sql("DELETE FROM signup_profile WHERE email = LOWER(:email) RETURNING first_name, last_name, display_name, account_type")
                .bind("email", email.trim())
                .map(r -> new SignUp(r.get("first_name", String.class), r.get("last_name", String.class),
                        r.get("display_name", String.class),
                        AccountType.BUSINESS.name().equals(r.get("account_type", String.class))))
                .one();
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur.trim();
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
