package com.businessbook.backend.application.team;

import io.r2dbc.spi.Readable;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

/** Équipe d'une entreprise, avec le nom des personnes. */
@Component
@RequiredArgsConstructor
public class TeamQueries {

    /** @param id identifiant de l'appartenance, null pour le propriétaire (on ne le retire pas) */
    public record Membre(UUID id, UUID actorId, String name, String email, String avatarUrl, String role,
                         String status, Instant invitedAt, Instant joinedAt) {
    }

    public record Invitation(UUID id, UUID organizationId, String organizationName, String organizationSlug,
                             String organizationLogo, String role, Instant invitedAt) {
    }

    /** Entreprise où l'on travaille, et à quel titre. */
    public record Appartenance(UUID organizationId, String role) {
    }

    private static final String NOM =
            "COALESCE(NULLIF(TRIM(CONCAT_WS(' ', a.first_name, a.last_name)), ''), a.display_name) AS nom";

    private final DatabaseClient databaseClient;

    public Flux<Membre> membres(UUID organizationId) {
        return databaseClient.sql("""
                        SELECT CAST(NULL AS uuid) AS id, a.id AS actor_id, %1$s, a.email, a.avatar_url, 'OWNER' AS role,
                               'active' AS status, CAST(NULL AS timestamp) AS invited_at, o.created_at AS joined_at, 0 AS rang
                        FROM organization o JOIN actor a ON a.id = o.owner_id WHERE o.id = :id
                        UNION ALL
                        SELECT m.id, a.id, %1$s, a.email, a.avatar_url, UPPER(m.role), m.status, m.invited_at, m.joined_at, 1
                        FROM organization_member m JOIN actor a ON a.id = m.actor_id
                        JOIN organization o ON o.id = m.organization_id AND o.owner_id <> m.actor_id
                        WHERE m.organization_id = :id
                        ORDER BY rang, nom""".formatted(NOM))
                .bind("id", organizationId)
                .map(r -> new Membre(r.get("id", UUID.class), r.get("actor_id", UUID.class), r.get("nom", String.class),
                        r.get("email", String.class), r.get("avatar_url", String.class), r.get("role", String.class),
                        r.get("status", String.class), instant(r, "invited_at"), instant(r, "joined_at")))
                .all();
    }

    public Mono<Membre> membre(UUID organizationId, UUID memberId) {
        return membres(organizationId).filter(m -> memberId.equals(m.id())).next();
    }

    public Flux<Invitation> invitations(UUID actorId) {
        return databaseClient.sql("""
                        SELECT m.id, o.id AS organization_id, o.long_name, o.slug, o.logo_url, UPPER(m.role) AS role, m.invited_at
                        FROM organization_member m JOIN organization o ON o.id = m.organization_id AND o.deleted_at IS NULL
                        WHERE m.actor_id = :acteur AND m.status = 'pending' ORDER BY m.invited_at DESC""")
                .bind("acteur", actorId)
                .map(r -> new Invitation(r.get("id", UUID.class), r.get("organization_id", UUID.class),
                        r.get("long_name", String.class), r.get("slug", String.class), r.get("logo_url", String.class),
                        r.get("role", String.class), instant(r, "invited_at")))
                .all();
    }

    /** Entreprises possédées puis entreprises rejointes. */
    public Flux<Appartenance> appartenances(UUID actorId) {
        return databaseClient.sql("""
                        SELECT o.id, CASE WHEN o.owner_id = :acteur THEN 'OWNER' ELSE UPPER(m.role) END AS role
                        FROM organization o
                        LEFT JOIN organization_member m ON m.organization_id = o.id AND m.actor_id = :acteur AND m.status = 'active'
                        WHERE o.deleted_at IS NULL AND (o.owner_id = :acteur OR m.id IS NOT NULL)
                        ORDER BY (o.owner_id = :acteur) DESC, o.created_at""")
                .bind("acteur", actorId)
                .map(r -> new Appartenance(r.get("id", UUID.class), r.get("role", String.class)))
                .all();
    }

    private static Instant instant(Readable r, String colonne) {
        LocalDateTime valeur = r.get(colonne, LocalDateTime.class);
        return valeur == null ? null : valeur.atZone(ZoneId.systemDefault()).toInstant();
    }
}
