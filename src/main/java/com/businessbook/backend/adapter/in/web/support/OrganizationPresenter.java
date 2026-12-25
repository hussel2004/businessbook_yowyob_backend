package com.businessbook.backend.adapter.in.web.support;

import com.businessbook.backend.adapter.in.web.dto.ContactInfoResponse;
import com.businessbook.backend.adapter.in.web.dto.OrganizationResponse;
import com.businessbook.backend.adapter.out.persistence.organization.OrganizationSql;
import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.organization.model.Organization;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Seul endroit où une entreprise devient une réponse d'API.
 *
 * <p>Il ajoute ce que le modèle ne porte pas mais que tous les écrans affichent : note moyenne, nombre
 * d'avis, ville, catégorie et mise en avant payée. Une seule requête par liste, quel que soit son nombre
 * d'entreprises.
 */
@Component
@RequiredArgsConstructor
public class OrganizationPresenter {

    private static final String COMPLEMENTS = """
            SELECT o.id, rs.average_rating, COALESCE(rs.total_reviews, 0) AS total_reviews,
                   lieu.city, lieu.latitude, lieu.longitude,
                   cat.category_id, cat.name AS category_name,
                   EXISTS (SELECT 1 FROM boost_subscription b
                           WHERE b.organization_id = o.id AND b.status = 'ACTIVE' AND b.expires_at > now()) AS boosted,
                   """ + OrganizationSql.EN_LIGNE + """
                    AS en_ligne
            FROM organization o
            LEFT JOIN review_stats rs ON rs.reviewable_type = 'organization' AND rs.reviewable_id = o.id
            LEFT JOIN LATERAL (
                SELECT ad.city, ad.latitude, ad.longitude FROM agency a
                JOIN address ad ON ad.addressable_id = a.id AND LOWER(ad.addressable_type) = 'agency'
                WHERE a.organization_id = o.id AND a.deleted_at IS NULL
                ORDER BY a.is_headquarters DESC NULLS LAST, a.created_at LIMIT 1) lieu ON TRUE
            LEFT JOIN LATERAL (
                SELECT oc.category_id, bc.name FROM organization_category oc
                JOIN business_category bc ON bc.id = oc.category_id
                WHERE oc.organization_id = o.id
                ORDER BY oc.is_primary DESC NULLS LAST, oc.display_order LIMIT 1) cat ON TRUE
            WHERE o.id IN (:ids)""";

    private final DatabaseClient databaseClient;

    private record Complement(UUID id, BigDecimal note, int avis, String ville, BigDecimal latitude,
                              BigDecimal longitude, UUID categorie, String nomCategorie, boolean misEnAvant,
                              boolean enLigne) {
        static Complement vide(UUID id) {
            return new Complement(id, null, 0, null, null, null, null, null, false, false);
        }
    }

    public Mono<OrganizationResponse> present(Organization organization) {
        return present(List.of(organization)).next();
    }

    public Flux<OrganizationResponse> present(Flux<Organization> organizations) {
        return organizations.collectList().flatMapMany(this::present);
    }

    /** Conserve l'ordre reçu : c'est celui du classement de la recherche. */
    public Flux<OrganizationResponse> present(List<Organization> organizations) {
        if (organizations.isEmpty()) {
            return Flux.empty();
        }
        return databaseClient.sql(COMPLEMENTS)
                .bind("ids", organizations.stream().map(Organization::getId).toList())
                .map((row, meta) -> new Complement(
                        row.get("id", UUID.class),
                        row.get("average_rating", BigDecimal.class),
                        row.get("total_reviews", Integer.class),
                        row.get("city", String.class),
                        row.get("latitude", BigDecimal.class),
                        row.get("longitude", BigDecimal.class),
                        row.get("category_id", UUID.class),
                        row.get("category_name", String.class),
                        Boolean.TRUE.equals(row.get("boosted", Boolean.class)),
                        Boolean.TRUE.equals(row.get("en_ligne", Boolean.class))))
                .all()
                .collectMap(Complement::id)
                .flatMapIterable(complements -> organizations.stream()
                        .map(o -> toResponse(o, complements.getOrDefault(o.getId(), Complement.vide(o.getId()))))
                        .toList());
    }

    private static OrganizationResponse toResponse(Organization org, Complement c) {
        List<ContactInfoResponse> contacts = org.getContacts() == null ? List.of()
                : org.getContacts().stream().map(OrganizationPresenter::toContactResponse).toList();
        UUID categorie = org.getCategoryIds() != null && !org.getCategoryIds().isEmpty()
                ? org.getCategoryIds().get(0) : c.categorie();
        return new OrganizationResponse(
                org.getId(), org.getOwnerId(), org.getCode(), org.getLongName(), org.getShortName(), org.getSlug(),
                org.getTagline(), org.getDescription(), org.getLogoUrl(), org.getLogoThumbnailUrl(),
                org.getCoverImageUrl(), org.getLegalForm(), org.getRegistrationNumber(), org.getTaxNumber(),
                org.getYearFounded(), org.getEmployeeCountRange(), org.getAnnualRevenueRange(), org.getCapital(),
                org.getWebsiteUrl(), org.getSpokenLanguages(), org.getAcceptedPaymentMethods(), org.getStatus(),
                org.getIsVerified(), org.getVerifiedAt(),
                c.misEnAvant() || estMiseEnAvant(org),
                org.getFeaturedUntil(), org.getKeywords(), categorie, org.getProfileCompletionPct(),
                org.getCreatedAt(), org.getUpdatedAt(), contacts,
                c.nomCategorie(), c.note(), c.avis(), c.ville(), c.latitude(), c.longitude(),
                org.getKernelOrgId() != null, c.enLigne(), null);
    }

    private static boolean estMiseEnAvant(Organization org) {
        return Boolean.TRUE.equals(org.getIsFeatured())
                && (org.getFeaturedUntil() == null || org.getFeaturedUntil().isAfter(Instant.now()));
    }

    private static ContactInfoResponse toContactResponse(ContactInfo contact) {
        return new ContactInfoResponse(
                contact.getId(), contact.getContactableType(), contact.getContactableId(), contact.getContactType(),
                contact.getLabel(), contact.getValue(), contact.getIsPrimary(), contact.getIsPublic(),
                contact.getIsVerified(), contact.getDisplayOrder());
    }
}
