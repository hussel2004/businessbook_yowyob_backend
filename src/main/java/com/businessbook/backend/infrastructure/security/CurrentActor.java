package com.businessbook.backend.infrastructure.security;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.in.ActorUseCase;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.infrastructure.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Profil local ({@code actor}) de l'utilisateur connecté.
 *
 * <p>Le jeton du kernel porte l'identifiant de l'<em>utilisateur</em> ; toutes les tables métier
 * référencent l'identifiant de l'<em>acteur</em>. Passer par ici évite de confondre les deux.
 */
@Component
@RequiredArgsConstructor
public class CurrentActor {

    private final ActorRepository actorRepository;
    private final ActorUseCase actorUseCase;

    /** Acteur connecté, ou vide pour un visiteur anonyme. */
    public Mono<Actor> find() {
        // getOrCreateActor retente une synchronisation avec le kernel : on ne l'appelle que si le profil manque.
        return SecurityContextUtils.getActorId()
                .flatMap(userId -> actorRepository.findByUserId(userId)
                        .switchIfEmpty(Mono.defer(() -> actorUseCase.getOrCreateActor(userId))));
    }

    /** Acteur connecté, erreur 401 sinon. */
    public Mono<Actor> require() {
        return find().switchIfEmpty(Mono.error(new UnauthorizedException("Connexion requise")));
    }

    public Mono<UUID> requireId() {
        return require().map(Actor::getId);
    }
}
