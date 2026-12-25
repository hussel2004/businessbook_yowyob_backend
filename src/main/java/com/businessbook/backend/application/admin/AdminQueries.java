package com.businessbook.backend.application.admin;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import io.r2dbc.spi.Readable;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Lectures de l'administration : chaque chiffre affiché est calculé en base au moment de la demande. */
@Component
@RequiredArgsConstructor
public class AdminQueries {

    private final DatabaseClient databaseClient;

    // ==================== Tableau de bord ====================

    public record Stats(long totalUsers, long businessOwners, long newUsersThisMonth, long suspendedUsers,
                        long totalOrganizations, long verifiedOrganizations, long suspendedOrganizations,
                        long newOrgsThisMonth, long pendingVerifications, long pendingReports, long totalReviews,
                        long activePromotions, long activeActivities, long ordersThisMonth) {
    }

    public Mono<Stats> stats() {
        return databaseClient.sql("""
                        SELECT
                          (SELECT COUNT(*) FROM actor WHERE user_id IS NOT NULL) AS total_users,
                          (SELECT COUNT(*) FROM actor WHERE user_id IS NOT NULL AND account_type = 'BUSINESS') AS business_owners,
                          (SELECT COUNT(*) FROM actor WHERE user_id IS NOT NULL AND created_at >= DATE_TRUNC('month', NOW())) AS new_users,
                          (SELECT COUNT(*) FROM actor WHERE suspended_at IS NOT NULL) AS suspended_users,
                          (SELECT COUNT(*) FROM organization WHERE deleted_at IS NULL) AS total_orgs,
                          (SELECT COUNT(*) FROM organization WHERE deleted_at IS NULL AND is_verified) AS verified_orgs,
                          (SELECT COUNT(*) FROM organization WHERE deleted_at IS NULL AND status = 'suspended') AS suspended_orgs,
                          (SELECT COUNT(*) FROM organization WHERE deleted_at IS NULL AND created_at >= DATE_TRUNC('month', NOW())) AS new_orgs,
                          (SELECT COUNT(*) FROM verification_document WHERE status = 'pending') AS pending_verifications,
                          (SELECT COUNT(*) FROM review_report WHERE status = 'pending') AS pending_reports,
                          (SELECT COUNT(*) FROM review WHERE status = 'published' AND deleted_at IS NULL) AS total_reviews,
                          (SELECT COUNT(*) FROM promotion WHERE status = 'active' AND start_date <= NOW() AND end_date >= NOW()) AS active_promotions,
                          (SELECT COUNT(*) FROM business_activation b JOIN organization o ON o.id = b.organization_id AND o.deleted_at IS NULL
                           WHERE NOT b.is_paused) AS active_activities,
                          (SELECT COUNT(*) FROM customer_order WHERE engine_trace_id IS NOT NULL
                           AND created_at >= DATE_TRUNC('month', NOW())) AS orders_month""")
                .map(r -> new Stats(nombre(r, "total_users"), nombre(r, "business_owners"), nombre(r, "new_users"),
                        nombre(r, "suspended_users"), nombre(r, "total_orgs"), nombre(r, "verified_orgs"),
                        nombre(r, "suspended_orgs"), nombre(r, "new_orgs"), nombre(r, "pending_verifications"),
                        nombre(r, "pending_reports"), nombre(r, "total_reviews"), nombre(r, "active_promotions"),
                        nombre(r, "active_activities"), nombre(r, "orders_month")))
                .one();
    }

    public record Jour(LocalDate date, long value) {
    }

    /** Un point par jour, y compris les jours sans inscription. */
    public Flux<Jour> inscriptions(int jours) {
        return databaseClient.sql("""
                        SELECT CAST(j AS date) AS jour, COUNT(a.id) AS nombre
                        FROM generate_series(CURRENT_DATE - CAST(:recul AS integer), CURRENT_DATE, INTERVAL '1 day') j
                        LEFT JOIN actor a ON a.user_id IS NOT NULL AND CAST(a.created_at AS date) = CAST(j AS date)
                        GROUP BY j ORDER BY j""")
                .bind("recul", Math.min(Math.max(jours, 1), 365) - 1)
                .map(r -> new Jour(r.get("jour", LocalDate.class), nombre(r, "nombre")))
                .all();
    }

    public record Part(String name, long value, int percentage, String color) {
    }

    public Flux<Part> repartitionCategories() {
        return repartition("""
                SELECT bc.name, bc.color, COUNT(DISTINCT o.id) AS nombre FROM business_category bc
                JOIN organization_category oc ON oc.category_id = bc.id
                JOIN organization o ON o.id = oc.organization_id AND o.deleted_at IS NULL
                GROUP BY bc.name, bc.color""");
    }

    public Flux<Part> repartitionVilles() {
        return repartition("""
                SELECT INITCAP(TRIM(ad.city)) AS name, CAST(NULL AS text) AS color, COUNT(DISTINCT o.id) AS nombre
                FROM organization o
                JOIN agency a ON a.organization_id = o.id AND a.deleted_at IS NULL
                JOIN address ad ON ad.addressable_id = a.id AND LOWER(ad.addressable_type) = 'agency'
                WHERE o.deleted_at IS NULL AND TRIM(COALESCE(ad.city, '')) <> ''
                GROUP BY 1""");
    }

    private Flux<Part> repartition(String requete) {
        return databaseClient.sql("SELECT *, CAST(ROUND(100.0 * nombre / SUM(nombre) OVER ()) AS integer) AS part FROM ("
                        + requete + ") r ORDER BY nombre DESC, name LIMIT 10")
                .map(r -> new Part(r.get("name", String.class), nombre(r, "nombre"),
                        r.get("part", Integer.class), r.get("color", String.class)))
                .all();
    }

    // ==================== Utilisateurs ====================

    /** Le compte (mot de passe, permissions) appartient au kernel ; l'adresse en est une copie, connue après la première connexion. */
    public record Utilisateur(UUID id, UUID userId, String name, String email, String avatarUrl, String city, String role,
                              boolean isSuspended, Instant suspendedAt, String suspensionReason,
                              Instant createdAt, long organizationCount, long reviewCount) {
    }

    private static final String COLONNES_UTILISATEUR = """
            SELECT a.id, a.user_id, a.email, a.avatar_url, a.city, a.account_type, a.suspended_at, a.suspension_reason, a.created_at,
                   COALESCE(NULLIF(TRIM(CONCAT_WS(' ', a.first_name, a.last_name)), ''), a.display_name) AS nom,
                   (SELECT COUNT(*) FROM organization o WHERE o.owner_id = a.id AND o.deleted_at IS NULL) AS entreprises,
                   (SELECT COUNT(*) FROM review r WHERE r.author_id = a.id AND r.deleted_at IS NULL) AS avis
            """;

    public Mono<PageResponse<Utilisateur>> utilisateurs(String recherche, String role, String statut, int page, int size) {
        return page(COLONNES_UTILISATEUR, """
                FROM actor a WHERE a.user_id IS NOT NULL
                  AND (:recherche = '' OR CONCAT_WS(' ', a.first_name, a.last_name, a.display_name, a.email, a.city) ILIKE '%' || :recherche || '%')
                  AND (:role = '' OR (:role = 'BUSINESS_OWNER') = (a.account_type = 'BUSINESS'))
                  AND (:statut = '' OR (:statut = 'SUSPENDED') = (a.suspended_at IS NOT NULL))""",
                Map.of("recherche", texte(recherche), "role", filtre(role), "statut", filtre(statut)),
                "a.created_at DESC", page, size, AdminQueries::lireUtilisateur);
    }

    public Mono<Utilisateur> utilisateur(UUID id) {
        return databaseClient.sql(COLONNES_UTILISATEUR + " FROM actor a WHERE a.id = :id")
                .bind("id", id).map(AdminQueries::lireUtilisateur).one();
    }

    private static Utilisateur lireUtilisateur(Readable r) {
        return new Utilisateur(r.get("id", UUID.class), r.get("user_id", UUID.class), r.get("nom", String.class),
                r.get("email", String.class), r.get("avatar_url", String.class), r.get("city", String.class),
                "BUSINESS".equals(r.get("account_type", String.class)) ? "BUSINESS_OWNER" : "VISITOR",
                instant(r, "suspended_at") != null, instant(r, "suspended_at"),
                r.get("suspension_reason", String.class), instant(r, "created_at"),
                nombre(r, "entreprises"), nombre(r, "avis"));
    }

    // ==================== Entreprises ====================

    public record Entreprise(UUID id, UUID ownerId, String ownerName, String ownerEmail, String longName, String slug, String logoUrl,
                             String status, boolean isVerified, Instant verifiedAt, boolean isFeatured,
                             Instant featuredUntil, Instant createdAt, String city, String categoryName,
                             long reviewCount, BigDecimal averageRating, long viewsThisMonth, boolean kernelLinked) {
    }

    private static final String COLONNES_ENTREPRISE = """
            SELECT o.id, o.owner_id, o.long_name, o.slug, o.logo_url, o.status, o.is_verified, o.verified_at,
                   o.featured_until, o.created_at, o.kernel_org_id,
                   COALESCE(NULLIF(TRIM(CONCAT_WS(' ', p.first_name, p.last_name)), ''), p.display_name) AS proprietaire, p.email AS adresse,
                   (o.is_featured AND (o.featured_until IS NULL OR o.featured_until > NOW()))
                     OR EXISTS (SELECT 1 FROM boost_subscription b
                                WHERE b.organization_id = o.id AND b.status = 'ACTIVE' AND b.expires_at > NOW()) AS mise_en_avant,
                   (SELECT ad.city FROM agency a JOIN address ad ON ad.addressable_id = a.id AND LOWER(ad.addressable_type) = 'agency'
                    WHERE a.organization_id = o.id AND a.deleted_at IS NULL
                    ORDER BY a.is_headquarters DESC NULLS LAST, a.created_at LIMIT 1) AS ville,
                   (SELECT bc.name FROM organization_category oc JOIN business_category bc ON bc.id = oc.category_id
                    WHERE oc.organization_id = o.id ORDER BY oc.is_primary DESC NULLS LAST, oc.display_order LIMIT 1) AS categorie,
                   COALESCE(rs.total_reviews, 0) AS avis, rs.average_rating,
                   COALESCE((SELECT SUM(d.views) FROM analytics_daily d WHERE d.target_type = 'organization'
                             AND d.target_id = o.id AND d.date >= DATE_TRUNC('month', NOW())), 0) AS vues
            """;

    private static final String DEPUIS_ENTREPRISE = """
            FROM organization o
            LEFT JOIN actor p ON p.id = o.owner_id
            LEFT JOIN review_stats rs ON rs.reviewable_type = 'organization' AND rs.reviewable_id = o.id
            WHERE o.deleted_at IS NULL
            """;

    public Mono<PageResponse<Entreprise>> entreprises(String recherche, String statut, Boolean verifiee, int page, int size) {
        return page(COLONNES_ENTREPRISE, DEPUIS_ENTREPRISE + """
                  AND (:recherche = '' OR CONCAT_WS(' ', o.long_name, o.short_name, p.first_name, p.last_name, p.display_name, p.email)
                        ILIKE '%' || :recherche || '%')
                  AND (:statut = '' OR UPPER(o.status) = :statut)
                  AND (:verifiee = '' OR (:verifiee = 'true') = COALESCE(o.is_verified, FALSE))""",
                Map.of("recherche", texte(recherche), "statut", filtre(statut),
                        "verifiee", verifiee == null ? "" : verifiee.toString()),
                "o.created_at DESC", page, size, AdminQueries::lireEntreprise);
    }

    public Mono<Entreprise> entreprise(UUID id) {
        return databaseClient.sql(COLONNES_ENTREPRISE + DEPUIS_ENTREPRISE + " AND o.id = :id")
                .bind("id", id).map(AdminQueries::lireEntreprise).one();
    }

    private static Entreprise lireEntreprise(Readable r) {
        return new Entreprise(r.get("id", UUID.class), r.get("owner_id", UUID.class), r.get("proprietaire", String.class),
                r.get("adresse", String.class),
                r.get("long_name", String.class), r.get("slug", String.class), r.get("logo_url", String.class),
                r.get("status", String.class), vrai(r, "is_verified"), instant(r, "verified_at"),
                vrai(r, "mise_en_avant"), instant(r, "featured_until"),
                instant(r, "created_at"), r.get("ville", String.class), r.get("categorie", String.class),
                nombre(r, "avis"), r.get("average_rating", BigDecimal.class), nombre(r, "vues"),
                r.get("kernel_org_id", UUID.class) != null);
    }

    // ==================== Signalements ====================

    public record Signalement(UUID id, String type, UUID targetId, String targetTitle, String targetContent,
                              int targetRating, String targetStatus, String targetAuthor, long reportCount,
                              String organizationName, String organizationSlug, String reason, String description,
                              UUID reporterId, String reporterName, String status, String actionTaken,
                              String moderatorNotes, Instant createdAt, Instant resolvedAt) {
    }

    private static final String COLONNES_SIGNALEMENT = """
            SELECT s.id, s.review_id, s.reason, s.description, s.reporter_id, s.status, s.action_taken, s.moderator_notes,
                   s.created_at, s.reviewed_at, r.title, r.content, r.rating, r.status AS statut_avis, r.report_count,
                   COALESCE(NULLIF(TRIM(CONCAT_WS(' ', au.first_name, au.last_name)), ''), au.display_name, r.author_name) AS auteur,
                   COALESCE(NULLIF(TRIM(CONCAT_WS(' ', si.first_name, si.last_name)), ''), si.display_name) AS signaleur,
                   o.long_name, o.slug
            """;

    private static final String DEPUIS_SIGNALEMENT = """
            FROM review_report s
            JOIN review r ON r.id = s.review_id
            LEFT JOIN actor au ON au.id = r.author_id
            LEFT JOIN actor si ON si.id = s.reporter_id
            LEFT JOIN organization o ON o.id = r.reviewable_id AND LOWER(r.reviewable_type) = 'organization'
            WHERE TRUE
            """;

    public Mono<PageResponse<Signalement>> signalements(String statut, int page, int size) {
        return page(COLONNES_SIGNALEMENT, DEPUIS_SIGNALEMENT + """
                  AND (:statut = '' OR :statut = CASE s.status WHEN 'pending' THEN 'PENDING'
                        WHEN 'dismissed' THEN 'DISMISSED' ELSE 'RESOLVED' END)""",
                Map.of("statut", filtre(statut)), "(s.status = 'pending') DESC, s.created_at DESC", page, size,
                AdminQueries::lireSignalement);
    }

    public Mono<Signalement> signalement(UUID id) {
        return databaseClient.sql(COLONNES_SIGNALEMENT + DEPUIS_SIGNALEMENT + " AND s.id = :id")
                .bind("id", id).map(AdminQueries::lireSignalement).one();
    }

    public Mono<Long> signalementsEnAttente() {
        return databaseClient.sql("SELECT COUNT(*) AS nombre FROM review_report WHERE status = 'pending'")
                .map(r -> nombre(r, "nombre")).one();
    }

    private static Signalement lireSignalement(Readable r) {
        String statut = r.get("status", String.class);
        return new Signalement(r.get("id", UUID.class), "REVIEW", r.get("review_id", UUID.class),
                r.get("title", String.class), r.get("content", String.class), r.get("rating", Integer.class),
                r.get("statut_avis", String.class), r.get("auteur", String.class), nombre(r, "report_count"),
                r.get("long_name", String.class), r.get("slug", String.class),
                texte(r.get("reason", String.class)).toUpperCase(), r.get("description", String.class),
                r.get("reporter_id", UUID.class), r.get("signaleur", String.class),
                "pending".equals(statut) ? "PENDING" : "dismissed".equals(statut) ? "DISMISSED" : "RESOLVED",
                r.get("action_taken", String.class), r.get("moderator_notes", String.class),
                instant(r, "created_at"), instant(r, "reviewed_at"));
    }

    // ==================== Outils ====================

    private <T> Mono<PageResponse<T>> page(String colonnes, String depuis, Map<String, Object> parametres, String tri,
                                           int page, int size, Function<Readable, T> lecture) {
        int taille = Math.min(Math.max(size, 1), 100);
        int numero = Math.max(page, 0);
        Map<String, Object> avecPage = new HashMap<>(parametres);
        avecPage.put("taille", taille);
        avecPage.put("decalage", (long) numero * taille);
        return Mono.zip(
                        databaseClient.sql(colonnes + depuis + " ORDER BY " + tri + " LIMIT :taille OFFSET :decalage")
                                .bindValues(avecPage).map(lecture).all().collectList(),
                        databaseClient.sql("SELECT COUNT(*) AS nombre " + depuis)
                                .bindValues(parametres).map(r -> nombre(r, "nombre")).one())
                .map(r -> new PageResponse<>(r.getT1(), numero, taille, r.getT2(),
                        (int) Math.ceil((double) r.getT2() / taille)));
    }

    private static long nombre(Readable r, String colonne) {
        Number valeur = r.get(colonne, Number.class);
        return valeur == null ? 0 : valeur.longValue();
    }

    /** Même conversion que Spring Data pour les colonnes sans fuseau, afin que toutes les dates de l'API concordent. */
    private static Instant instant(Readable r, String colonne) {
        LocalDateTime valeur = r.get(colonne, LocalDateTime.class);
        return valeur == null ? null : valeur.atZone(ZoneId.systemDefault()).toInstant();
    }

    private static boolean vrai(Readable r, String colonne) {
        return Boolean.TRUE.equals(r.get(colonne, Boolean.class));
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }

    /** Les listes déroulantes envoient « ALL » pour dire « sans filtre ». */
    private static String filtre(String valeur) {
        String v = texte(valeur).toUpperCase();
        return "ALL".equals(v) ? "" : v;
    }
}
