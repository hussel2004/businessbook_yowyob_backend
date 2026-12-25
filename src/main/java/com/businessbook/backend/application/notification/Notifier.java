package com.businessbook.backend.application.notification;

import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.notification.port.in.NotificationUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Prévient les personnes concernées par un événement.
 *
 * <p>Une notification qui échoue ne doit jamais faire échouer l'action qui l'a provoquée : l'avis est
 * enregistré même si l'entreprise n'a pas pu être prévenue.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Notifier {

    private static final String EQUIPE = """
            SELECT o.slug, a.id AS actor_id FROM organization o
            JOIN actor a ON a.id = o.owner_id OR a.id IN (
                SELECT m.actor_id FROM organization_member m
                WHERE m.organization_id = o.id AND m.status = 'active' AND (m.can_edit OR :tous))
            WHERE o.id = :id""";

    private final NotificationUseCase notifications;
    private final DatabaseClient databaseClient;

    /** @param type une des constantes {@code Notification.TYPE_*} */
    public record Message(String type, String titre, String texte, String objet, UUID objetId) {
    }

    /**
     * Prévient le propriétaire et les membres qui peuvent modifier la fiche.
     *
     * @param page page de gestion à ouvrir, relative à l'espace de l'entreprise (« /reviews »)
     */
    public Mono<Void> entreprise(UUID organizationId, String page, Message message) {
        return prevenir(organizationId, false, page, message);
    }

    /** Prévient toute l'équipe, employés compris : ce sont souvent eux qui préparent les commandes. */
    public Mono<Void> equipe(UUID organizationId, String page, Message message) {
        return prevenir(organizationId, true, page, message);
    }

    private Mono<Void> prevenir(UUID organizationId, boolean tous, String page, Message message) {
        return databaseClient.sql(EQUIPE).bind("id", organizationId).bind("tous", tous)
                .map((row, meta) -> envoyer(row.get("actor_id", UUID.class),
                        "/organizations/" + row.get("slug", String.class) + page, message))
                .all()
                .concatMap(envoi -> envoi)
                .then()
                .onErrorResume(e -> ignorer(message, e));
    }

    public Mono<Void> acteur(UUID actorId, String lien, Message message) {
        return actorId == null ? Mono.empty()
                : envoyer(actorId, lien, message).onErrorResume(e -> ignorer(message, e));
    }

    private Mono<Void> envoyer(UUID actorId, String lien, Message message) {
        return notifications.sendNotification(Notification.builder()
                .recipientId(actorId)
                .type(message.type())
                .title(message.titre())
                .body(message.texte())
                .actionUrl(lien)
                .referenceType(message.objet())
                .referenceId(message.objetId())
                .build()).then();
    }

    private static Mono<Void> ignorer(Message message, Throwable e) {
        log.warn("Notification « {} » non enregistrée : {}", message.type(), e.getMessage());
        return Mono.empty();
    }
}
