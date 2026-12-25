package com.businessbook.backend.adapter.in.web.support;

import com.businessbook.backend.adapter.in.web.dto.AddressResponse;
import com.businessbook.backend.adapter.in.web.dto.AgencySearchResponse;
import com.businessbook.backend.adapter.out.persistence.organization.OrganizationSql;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import io.r2dbc.spi.Readable;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Agences à placer sur la carte. Les entreprises sont choisies par la même recherche que la page
 * « Rechercher » : un mot donne les mêmes résultats en liste et sur la carte.
 */
@Component
@RequiredArgsConstructor
public class AgencyMapSearch {

    private static final int ENTREPRISES_MAX = 500;

    private static final String AGENCES = """
            SELECT a.id, a.name, a.slug, a.agency_type, a.is_headquarters, a.logo_url, a.cover_image_url,
                   o.id AS org_id, COALESCE(o.short_name, o.long_name) AS org_name, o.slug AS org_slug, o.logo_url AS org_logo,
                   ad.id AS ad_id, ad.address_type, ad.label, ad.street_line_1, ad.street_line_2, ad.neighborhood, ad.city,
                   ad.state_province, ad.postal_code, ad.po_box, ad.country_code, ad.latitude, ad.longitude, ad.landmark,
                   ad.directions, rs.average_rating, COALESCE(rs.total_reviews, 0) AS total_reviews,
                   (SELECT bc.name FROM organization_category oc JOIN business_category bc ON bc.id = oc.category_id
                    WHERE oc.organization_id = o.id ORDER BY oc.is_primary DESC NULLS LAST, oc.display_order LIMIT 1) AS category_name,
                   """ + OrganizationSql.EN_LIGNE + """
                    AS en_ligne
            FROM agency a
            JOIN organization o ON o.id = a.organization_id
            JOIN LATERAL (SELECT * FROM address x WHERE x.addressable_id = a.id AND LOWER(x.addressable_type) = 'agency'
                          ORDER BY x.is_default DESC NULLS LAST, x.created_at LIMIT 1) ad ON TRUE
            LEFT JOIN review_stats rs ON rs.reviewable_type = 'organization' AND rs.reviewable_id = o.id
            WHERE a.organization_id IN (:entreprises) AND a.deleted_at IS NULL
              AND a.is_active IS NOT FALSE AND a.is_public IS NOT FALSE""";

    private static final String DISTANCE_KM = """
            6371 * acos(LEAST(1, GREATEST(-1,
                cos(radians(CAST(:lat AS double precision))) * cos(radians(CAST(ad.latitude AS double precision)))
                * cos(radians(CAST(ad.longitude AS double precision)) - radians(CAST(:lon AS double precision)))
                + sin(radians(CAST(:lat AS double precision))) * sin(radians(CAST(ad.latitude AS double precision))))))""";

    private final OrganizationRepository organizationRepository;
    private final DatabaseClient databaseClient;

    public record Critere(String texte, String categorie, String ville, BigDecimal latitude, BigDecimal longitude,
                          double rayonKm, Boolean verifiees, Boolean enLigne, int page, int taille) {
        boolean autourDunPoint() {
            return latitude != null && longitude != null;
        }
    }

    public Flux<AgencySearchResponse> chercher(Critere critere) {
        SearchOrganizationCriteria entreprises = SearchOrganizationCriteria.builder()
                .query(critere.texte()).categoryId(critere.categorie())
                .isVerified(critere.verifiees()).acceptsOrders(critere.enLigne())
                .page(0).size(ENTREPRISES_MAX).build();
        return organizationRepository.search(entreprises)
                .map(Organization::getId).collectList()
                .flatMapMany(ids -> ids.isEmpty() ? Flux.empty() : agences(ids, critere));
    }

    private Flux<AgencySearchResponse> agences(List<UUID> entreprises, Critere critere) {
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("entreprises", entreprises);
        StringBuilder sql = new StringBuilder(AGENCES);
        String tri = "org_name, a.is_headquarters DESC NULLS LAST, a.name";
        if (critere.autourDunPoint()) {
            sql.append(" AND ad.latitude IS NOT NULL AND ad.longitude IS NOT NULL AND ").append(DISTANCE_KM).append(" <= :rayon");
            parametres.put("lat", critere.latitude());
            parametres.put("lon", critere.longitude());
            parametres.put("rayon", critere.rayonKm());
            tri = DISTANCE_KM;
        } else if (StringUtils.hasText(critere.ville())) {
            sql.append(" AND ").append(OrganizationSql.sansAccent("ad.city")).append(" = :ville");
            parametres.put("ville", OrganizationSql.normaliser(critere.ville()));
        }
        sql.append(" ORDER BY ").append(tri).append(" LIMIT :taille OFFSET :decalage");
        parametres.put("taille", critere.taille());
        parametres.put("decalage", (long) critere.page() * critere.taille());
        return databaseClient.sql(sql.toString()).bindValues(parametres).map(AgencyMapSearch::lire).all();
    }

    private static AgencySearchResponse lire(Readable r) {
        String logo = r.get("logo_url", String.class);
        BigDecimal latitude = r.get("latitude", BigDecimal.class);
        BigDecimal longitude = r.get("longitude", BigDecimal.class);
        String ville = r.get("city", String.class);
        String rue = r.get("street_line_1", String.class);
        String quartier = r.get("neighborhood", String.class);
        AddressResponse adresse = new AddressResponse(r.get("ad_id", UUID.class), "agency", r.get("id", UUID.class),
                r.get("address_type", String.class), r.get("label", String.class), rue,
                r.get("street_line_2", String.class), quartier, ville, r.get("state_province", String.class),
                r.get("postal_code", String.class), r.get("po_box", String.class), r.get("country_code", String.class),
                latitude, longitude, r.get("landmark", String.class), r.get("directions", String.class), true, true,
                Stream.of(rue, quartier, ville).filter(Objects::nonNull).filter(StringUtils::hasText)
                        .collect(Collectors.joining(", ")));
        return new AgencySearchResponse(r.get("id", UUID.class), r.get("org_id", UUID.class),
                r.get("org_name", String.class), r.get("org_slug", String.class), r.get("name", String.class),
                r.get("slug", String.class), r.get("agency_type", String.class), r.get("is_headquarters", Boolean.class),
                logo != null ? logo : r.get("org_logo", String.class), r.get("cover_image_url", String.class),
                adresse, ville, latitude, longitude, r.get("category_name", String.class),
                r.get("average_rating", BigDecimal.class), r.get("total_reviews", Integer.class),
                r.get("en_ligne", Boolean.class));
    }
}
