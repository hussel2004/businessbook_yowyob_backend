package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepositoryCustom;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.r2dbc.convert.MappingR2dbcConverter;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Recherche publique de l'annuaire, en SQL : aucune dépendance à un moteur externe. */
@Repository
@RequiredArgsConstructor
public class OrganizationR2dbcRepositoryImpl implements OrganizationRepositoryCustom {

    private static final int MOTS_MAX = 6;

    /** Seules les entreprises visibles : ni supprimées, ni suspendues par l'administration. */
    private static final String VISIBLE = "o.deleted_at IS NULL AND COALESCE(o.status, 'pending') <> 'suspended'";

    /** Mise en avant payée (Boost) ou accordée par l'administration, tant qu'elle n'a pas expiré. */
    private static final String MISE_EN_AVANT = """
            (EXISTS (SELECT 1 FROM boost_subscription b WHERE b.organization_id = o.id
                     AND b.status = 'ACTIVE' AND b.expires_at > now())
             OR (o.is_featured = true AND (o.featured_until IS NULL OR o.featured_until > now())))""";

    private static final String NOTE = """
            (SELECT rs.average_rating FROM review_stats rs
             WHERE rs.reviewable_type = 'organization' AND rs.reviewable_id = o.id)""";

    private static final String ADRESSES = """
            FROM agency a JOIN address ad ON ad.addressable_id = a.id AND LOWER(ad.addressable_type) = 'agency'
            WHERE a.organization_id = o.id AND a.deleted_at IS NULL""";

    // LEAST/GREATEST : un arrondi à 1,0000000001 ferait échouer acos()
    private static final String DISTANCE_KM = """
            (SELECT MIN(6371 * acos(LEAST(1, GREATEST(-1,
                cos(radians(CAST(:lat AS double precision))) * cos(radians(CAST(ad.latitude AS double precision)))
                * cos(radians(CAST(ad.longitude AS double precision)) - radians(CAST(:lon AS double precision)))
                + sin(radians(CAST(:lat AS double precision))) * sin(radians(CAST(ad.latitude AS double precision)))))))
             %s AND ad.latitude IS NOT NULL AND ad.longitude IS NOT NULL)""".formatted(ADRESSES);

    private final DatabaseClient databaseClient;
    private final OrganizationMapper organizationMapper;
    private final MappingR2dbcConverter converter;

    @Override
    public Flux<Organization> search(SearchOrganizationCriteria criteria) {
        Map<String, Object> parametres = new HashMap<>();
        String sql = "SELECT o.* FROM organization o WHERE " + filtre(criteria, parametres)
                + " ORDER BY " + tri(criteria) + " LIMIT :limit OFFSET :offset";
        parametres.put("limit", criteria.getSize());
        parametres.put("offset", (long) criteria.getPage() * criteria.getSize());
        return lire(sql, parametres);
    }

    @Override
    public Mono<Long> countSearch(SearchOrganizationCriteria criteria) {
        Map<String, Object> parametres = new HashMap<>();
        return executer("SELECT COUNT(*) AS total FROM organization o WHERE " + filtre(criteria, parametres), parametres)
                .map((row, meta) -> row.get("total", Long.class))
                .one();
    }

    @Override
    public Flux<Organization> findSimilar(UUID organizationId, int limit) {
        return lire("SELECT o.* FROM organization o WHERE " + VISIBLE + "\n" + """
                 AND o.id <> :id AND EXISTS (
                    SELECT 1 FROM organization_category oc JOIN organization_category reference
                      ON reference.category_id = oc.category_id AND reference.organization_id = :id
                    WHERE oc.organization_id = o.id)
                 ORDER BY\s""" + MISE_EN_AVANT + " DESC, " + NOTE + " DESC NULLS LAST, o.long_name LIMIT :limit",
                Map.of("id", organizationId, "limit", limit));
    }

    @Override
    public Flux<String> suggestNames(String debut, int limit) {
        return executer("SELECT o.long_name FROM organization o WHERE " + VISIBLE + " AND " + sansAccent("o.long_name")
                + " LIKE :q ORDER BY " + MISE_EN_AVANT + " DESC, o.long_name LIMIT :limit",
                Map.of("q", contient(debut), "limit", limit))
                .map((row, meta) -> row.get("long_name", String.class))
                .all();
    }

    private String filtre(SearchOrganizationCriteria criteria, Map<String, Object> parametres) {
        StringBuilder sql = new StringBuilder(VISIBLE);

        // Chaque mot doit se trouver quelque part : « salon akwa » trouve le salon décrit comme étant à Akwa.
        if (StringUtils.hasText(criteria.getQuery())) {
            String[] mots = criteria.getQuery().trim().split("\\s+");
            for (int i = 0; i < Math.min(mots.length, MOTS_MAX); i++) {
                String p = "mot" + i;
                sql.append(" AND (")
                        .append(sansAccent("concat_ws(' ', o.long_name, o.short_name, o.tagline, o.keywords, o.description)"))
                        .append(" LIKE :").append(p)
                        .append(" OR EXISTS (SELECT 1 FROM service s WHERE s.organization_id = o.id")
                        .append(" AND s.is_active IS NOT FALSE AND ")
                        .append(sansAccent("concat_ws(' ', s.name, s.description)")).append(" LIKE :").append(p).append(")")
                        .append(" OR EXISTS (SELECT 1 FROM organization_category oc JOIN business_category bc")
                        .append(" ON bc.id = oc.category_id WHERE oc.organization_id = o.id AND ")
                        .append(sansAccent("bc.name")).append(" LIKE :").append(p).append("))");
                parametres.put(p, contient(mots[i]));
            }
        }

        // Le site envoie le slug, d'autres clients l'identifiant.
        if (StringUtils.hasText(criteria.getCategoryId())) {
            sql.append(" AND EXISTS (SELECT 1 FROM organization_category oc JOIN business_category bc")
                    .append(" ON bc.id = oc.category_id WHERE oc.organization_id = o.id")
                    .append(" AND (LOWER(bc.slug) = LOWER(:categorie) OR CAST(bc.id AS text) = LOWER(:categorie)))");
            parametres.put("categorie", criteria.getCategoryId().trim());
        }

        if (criteria.hasLocation()) {
            sql.append(" AND ").append(DISTANCE_KM).append(" <= :rayon");
            parametres.put("lat", criteria.getLatitude());
            parametres.put("lon", criteria.getLongitude());
            parametres.put("rayon", criteria.getRadiusKm());
        } else if (StringUtils.hasText(criteria.getCity())) {
            sql.append(" AND EXISTS (SELECT 1 ").append(ADRESSES).append(" AND ")
                    .append(sansAccent("ad.city")).append(" = :ville)");
            parametres.put("ville", normaliser(criteria.getCity()));
        }

        if (Boolean.TRUE.equals(criteria.getIsVerified())) {
            sql.append(" AND o.is_verified = true");
        }
        if (Boolean.TRUE.equals(criteria.getIsFeatured())) {
            sql.append(" AND ").append(MISE_EN_AVANT);
        }
        return sql.toString();
    }

    private static String tri(SearchOrganizationCriteria criteria) {
        String choix = criteria.getSort() == null ? "" : criteria.getSort().toLowerCase(Locale.ROOT);
        return switch (choix) {
            case "rating" -> NOTE + " DESC NULLS LAST, o.long_name";
            case "name" -> "o.long_name";
            case "newest" -> "o.created_at DESC";
            default -> MISE_EN_AVANT + " DESC, "
                    + (criteria.hasLocation() ? DISTANCE_KM : NOTE + " DESC NULLS LAST") + ", o.long_name";
        };
    }

    private Flux<Organization> lire(String sql, Map<String, Object> parametres) {
        return executer(sql, parametres)
                .map((row, meta) -> organizationMapper.toDomain(converter.read(OrganizationEntity.class, row, meta)))
                .all();
    }

    private DatabaseClient.GenericExecuteSpec executer(String sql, Map<String, Object> parametres) {
        return databaseClient.sql(sql).bindValues(parametres);
    }

    /** Équivalent SQL de {@link #normaliser}, sans exiger l'extension « unaccent » du serveur. */
    private static String sansAccent(String expression) {
        return "translate(lower(" + expression + "), 'àâäáãåéèêëíìîïóòôöõúùûüçñ', 'aaaaaaeeeeiiiiooooouuuucn')";
    }

    private static String normaliser(String texte) {
        return Normalizer.normalize(texte.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** « % » et « _ » saisis par l'utilisateur sont du texte, pas des jokers. */
    private static String contient(String texte) {
        return "%" + normaliser(texte).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
