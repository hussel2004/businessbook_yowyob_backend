package com.businessbook.backend.infrastructure.security;

import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Répond à la seule question utile : cet utilisateur a-t-il le droit de gérer cette entreprise ? */
@Component
@RequiredArgsConstructor
public class OrganizationAccess {

    /** Ce que l'on demande à un membre de l'équipe ; le propriétaire a toujours tous les droits. */
    public enum Droit {
        /** Traiter les commandes et les messages : ouvert à toute l'équipe. */
        TRAITER("TRUE"),
        EDITER("m.can_edit"),
        GERER_EQUIPE("m.can_manage_members"),
        PROPRIETAIRE("FALSE");

        private final String condition;

        Droit(String condition) {
            this.condition = condition;
        }
    }

    private final DatabaseClient databaseClient;

    /** @param userId identifiant kernel de l'utilisateur (claim {@code sub}), pas celui de l'acteur */
    public Mono<Boolean> autorise(UUID userId, UUID organizationId, Droit droit) {
        return databaseClient.sql("""
                        SELECT 1 FROM organization o
                        JOIN actor a ON a.user_id = :userId
                        WHERE o.id = :organizationId AND o.deleted_at IS NULL
                          AND (o.owner_id = a.id OR EXISTS (
                                SELECT 1 FROM organization_member m
                                WHERE m.organization_id = o.id AND m.actor_id = a.id
                                  AND m.status = 'active' AND %s))
                        LIMIT 1""".formatted(droit.condition))
                .bind("userId", userId)
                .bind("organizationId", organizationId)
                .fetch().first()
                .hasElement();
    }

    /** Compte suspendu par l'administration de la plateforme. */
    public Mono<Boolean> suspendu(UUID userId) {
        return databaseClient.sql("SELECT 1 FROM actor WHERE user_id = :userId AND suspended_at IS NOT NULL")
                .bind("userId", userId)
                .fetch().first()
                .hasElement();
    }

    /** Vrai si l'utilisateur connecté est dans l'équipe de l'entreprise, ou administrateur de la plateforme. */
    public Mono<Boolean> peutGerer(UUID organizationId) {
        return ReactiveSecurityContextHolder.getContext()
                .map(contexte -> contexte.getAuthentication().getPrincipal())
                .ofType(AuthenticatedUser.class)
                .flatMap(user -> user.isPlatformAdmin() ? Mono.just(true)
                        : autorise(user.getId(), organizationId, Droit.EDITER))
                .defaultIfEmpty(false);
    }

    /** Vide si l'utilisateur connecté peut agir, erreur 403 sinon. */
    public Mono<Void> exiger(UUID organizationId, Droit droit) {
        Mono<Boolean> verdict = droit == Droit.EDITER ? peutGerer(organizationId)
                : SecurityContextUtils.getActorId().flatMap(userId -> autorise(userId, organizationId, droit));
        return verdict.defaultIfEmpty(false)
                .flatMap(ok -> ok ? Mono.empty()
                        : Mono.error(new ForbiddenException("Vous n'avez pas le droit de gérer cette entreprise")));
    }
}
