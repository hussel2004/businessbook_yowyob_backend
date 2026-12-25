package com.businessbook.backend.application.admin;

import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.organization.port.in.UpdateOrganizationUseCase;
import com.businessbook.backend.domain.review.model.Review;
import com.businessbook.backend.domain.review.port.out.ReviewStatsRepository;
import com.businessbook.backend.infrastructure.exception.ConflictException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Décisions de l'administration. Chaque décision est expliquée à la personne concernée. */
@Service
@RequiredArgsConstructor
public class ModerationService {

    public enum Decision { DELETE, WARN, DISMISS }

    private final DatabaseClient databaseClient;
    private final UpdateOrganizationUseCase organizations;
    private final ReviewStatsRepository reviewStats;
    private final CategoryUseCase categories;
    private final Notifier notifier;

    // ==================== Utilisateurs ====================

    /**
     * Un compte suspendu peut toujours se connecter (le compte vit dans le kernel) et lire, mais toute
     * écriture lui est refusée par {@code OrganizationAccessFilter}.
     */
    public Mono<Void> suspendreUtilisateur(UUID actorId, UUID auteur, String motif) {
        if (actorId.equals(auteur)) {
            return Mono.error(new ConflictException("Vous ne pouvez pas suspendre votre propre compte"));
        }
        return exigerMotif(motif).flatMap(texte -> modifierUn(databaseClient
                .sql("UPDATE actor SET suspended_at = NOW(), suspension_reason = :motif WHERE id = :id")
                .bind("motif", texte).bind("id", actorId), "Utilisateur introuvable"));
    }

    public Mono<Void> reactiverUtilisateur(UUID actorId) {
        return modifierUn(databaseClient
                .sql("UPDATE actor SET suspended_at = NULL, suspension_reason = NULL WHERE id = :id")
                .bind("id", actorId), "Utilisateur introuvable");
    }

    /** Motif de la suspension, ou vide si le compte est actif. */
    public Mono<String> suspension(UUID actorId) {
        return databaseClient.sql("""
                        SELECT COALESCE(suspension_reason, '') AS motif FROM actor
                        WHERE id = :id AND suspended_at IS NOT NULL""")
                .bind("id", actorId).map(r -> r.get("motif", String.class)).one();
    }

    // ==================== Entreprises ====================

    public Mono<Void> suspendreEntreprise(UUID id, String motif) {
        return exigerMotif(motif).flatMap(texte -> organizations.updateStatus(id, "suspended")
                .then(categories.syncCategoryCounts())
                .then(prevenir(id, "Votre entreprise a été suspendue", texte)));
    }

    public Mono<Void> reactiverEntreprise(UUID id) {
        return organizations.updateStatus(id, "active")
                .then(categories.syncCategoryCounts())
                .then(prevenir(id, "Votre entreprise est de nouveau visible", null));
    }

    public Mono<Void> verifierEntreprise(UUID id) {
        return organizations.verify(id).then(prevenir(id, "Votre entreprise est vérifiée",
                "Le badge « vérifié » s'affiche maintenant sur votre fiche."));
    }

    public Mono<Void> retirerVerification(UUID id) {
        return organizations.unverify(id)
                .then(prevenir(id, "Le badge « vérifié » a été retiré de votre fiche", null));
    }

    /** Mise en avant offerte ; elle prolonge celle en cours. */
    public Mono<Void> mettreEnAvant(UUID id, int jours) {
        if (jours < 1 || jours > 365) {
            return Mono.error(new ValidationException("La durée doit être comprise entre 1 et 365 jours"));
        }
        return modifierUn(databaseClient.sql("""
                        UPDATE organization SET is_featured = TRUE, updated_at = NOW(),
                            featured_until = GREATEST(COALESCE(featured_until, NOW()), NOW()) + :jours * INTERVAL '1 day'
                        WHERE id = :id AND deleted_at IS NULL""")
                .bind("jours", jours).bind("id", id), "Entreprise introuvable")
                .then(prevenir(id, "Votre entreprise est mise en avant pendant " + jours + " jours", null));
    }

    private Mono<Void> prevenir(UUID id, String titre, String texte) {
        return Mono.defer(() -> notifier.entreprise(id, "", new Notifier.Message(
                Notification.TYPE_ORGANIZATION_STATUS, titre, texte, "organization", id)));
    }

    // ==================== Signalements ====================

    private record Dossier(UUID avis, UUID auteur, String type, UUID cible, String slug) {
    }

    /**
     * Une décision porte sur l'avis : elle clôt tous ses signalements en attente, pas seulement celui
     * qui était ouvert à l'écran.
     */
    @Transactional
    public Mono<Void> traiterSignalement(UUID signalementId, UUID moderateur, Decision decision, String notes) {
        return databaseClient.sql("""
                        SELECT r.id, r.author_id, r.reviewable_type, r.reviewable_id, o.slug FROM review_report s
                        JOIN review r ON r.id = s.review_id
                        LEFT JOIN organization o ON o.id = r.reviewable_id
                        WHERE s.id = :id AND s.status = 'pending'""")
                .bind("id", signalementId)
                .map(r -> new Dossier(r.get("id", UUID.class), r.get("author_id", UUID.class),
                        r.get("reviewable_type", String.class), r.get("reviewable_id", UUID.class),
                        r.get("slug", String.class)))
                .one()
                .switchIfEmpty(Mono.error(new NotFoundException("Signalement introuvable ou déjà traité")))
                .flatMap(dossier -> appliquer(dossier, moderateur, decision, notes)
                        .then(cloturer(dossier, moderateur, decision, notes))
                        .then(reviewStats.refresh(dossier.type(), dossier.cible()))
                        .then(expliquer(dossier, decision, notes)));
    }

    private Mono<Void> appliquer(Dossier dossier, UUID moderateur, Decision decision, String notes) {
        // Rejeter le signalement remet en ligne un avis masqué automatiquement par l'accumulation de signalements.
        String statut = decision == Decision.DELETE ? Review.STATUS_REJECTED : Review.STATUS_PUBLISHED;
        return databaseClient.sql("""
                        UPDATE review SET status = :statut, moderated_at = NOW(), moderated_by = :moderateur,
                               moderation_reason = :notes, report_count = CASE WHEN :statut = 'published' THEN 0 ELSE report_count END
                        WHERE id = :id""")
                .bind("statut", statut).bind("moderateur", moderateur)
                .bind("notes", notes == null ? "" : notes).bind("id", dossier.avis())
                .then();
    }

    private Mono<Void> cloturer(Dossier dossier, UUID moderateur, Decision decision, String notes) {
        return databaseClient.sql("""
                        UPDATE review_report SET status = :statut, action_taken = :action, moderator_notes = :notes,
                               reviewed_at = NOW(), reviewed_by = :moderateur
                        WHERE review_id = :avis AND status = 'pending'""")
                .bind("statut", decision == Decision.DISMISS ? "dismissed" : "action_taken")
                .bind("action", switch (decision) {
                    case DELETE -> "deleted";
                    case WARN -> "warning";
                    case DISMISS -> "none";
                })
                .bind("notes", notes == null ? "" : notes)
                .bind("moderateur", moderateur).bind("avis", dossier.avis())
                .then();
    }

    private Mono<Void> expliquer(Dossier dossier, Decision decision, String notes) {
        return decision == Decision.DISMISS ? Mono.empty()
                : notifier.acteur(dossier.auteur(), "/business/" + dossier.slug(), new Notifier.Message(
                        Notification.TYPE_REVIEW_MODERATED,
                        decision == Decision.DELETE ? "Votre avis a été retiré" : "Votre avis a fait l'objet d'un avertissement",
                        notes, "review", dossier.avis()));
    }

    // ==================== Outils ====================

    private static Mono<String> exigerMotif(String motif) {
        return motif == null || motif.isBlank()
                ? Mono.error(new ValidationException("Indiquez le motif de la suspension")) : Mono.just(motif.trim());
    }

    private static Mono<Void> modifierUn(DatabaseClient.GenericExecuteSpec requete, String introuvable) {
        return requete.fetch().rowsUpdated()
                .flatMap(lignes -> lignes > 0 ? Mono.<Void>empty() : Mono.error(new NotFoundException(introuvable)));
    }
}
