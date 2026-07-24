package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepositoryCustom;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
@Slf4j
public class OrganizationR2dbcRepositoryImpl implements OrganizationRepositoryCustom {

    private final DatabaseClient databaseClient;
    private final OrganizationMapper organizationMapper;
    private final org.springframework.data.r2dbc.convert.MappingR2dbcConverter converter;

    @Override
    public Flux<Organization> search(SearchOrganizationCriteria criteria) {
        StringBuilder sql = new StringBuilder("""
                SELECT o.*
                FROM organization o
                        LEFT JOIN agency a ON o.id = a.organization_id
                        LEFT JOIN address addr ON addr.addressable_id = a.id AND addr.addressable_type = 'AGENCY'
                        WHERE o.deleted_at IS NULL
                    """);

        java.util.Map<String, Object> params = new java.util.HashMap<>();

        // 1. Text Search (Name, Tagline, Description)
        if (criteria.getQuery() != null && !criteria.getQuery().isBlank()) {
            sql.append(
                    " AND (LOWER(o.long_name) LIKE :query OR LOWER(o.short_name) LIKE :query OR LOWER(o.keywords) LIKE :query)");
            params.put("query", "%" + criteria.getQuery().toLowerCase() + "%");
        }

        // 2. Category Filter - supports both UUID and slug
        if (criteria.getCategoryId() != null && !criteria.getCategoryId().isBlank()) {
            try {
                // Try parsing as UUID first
                UUID categoryUuid = UUID.fromString(criteria.getCategoryId());
                sql.append(
                        " AND EXISTS (SELECT 1 FROM organization_category oc WHERE oc.organization_id = o.id AND oc.category_id = :categoryId)");
                params.put("categoryId", categoryUuid);
            } catch (IllegalArgumentException e) {
                // Not a UUID, treat as a slug and join to category table
                sql.append(
                        " AND EXISTS (SELECT 1 FROM organization_category oc JOIN business_category bc ON oc.category_id = bc.id WHERE oc.organization_id = o.id AND LOWER(bc.slug) = LOWER(:categorySlug))");
                params.put("categorySlug", criteria.getCategoryId());
            }
        }

        // 3. Proximity / Location Filter
        if (criteria.hasLocation()) {
            // Haversine formula
            String haversine = " (6371 * acos(cos(radians(CAST(:lat AS DOUBLE PRECISION))) * cos(radians(CAST(addr.latitude AS DOUBLE PRECISION))) * cos(radians(CAST(addr.longitude AS DOUBLE PRECISION)) - radians(CAST(:lon AS DOUBLE PRECISION))) + sin(radians(CAST(:lat AS DOUBLE PRECISION))) * sin(radians(CAST(addr.latitude AS DOUBLE PRECISION))))) ";

            sql.append(" AND addr.latitude IS NOT NULL AND addr.longitude IS NOT NULL");
            sql.append(" AND " + haversine + " <= :radius");

            params.put("lat", criteria.getLatitude());
            params.put("lon", criteria.getLongitude());
            params.put("radius", criteria.getRadiusKm());
        } else if (criteria.getCity() != null && !criteria.getCity().isBlank()) {
            sql.append(" AND LOWER(addr.city) = :city");
            params.put("city", criteria.getCity().toLowerCase());
        }

        // 4. Verified
        if (criteria.getIsVerified() != null && criteria.getIsVerified()) {
            sql.append(" AND o.is_verified = true");
        }

        // Sorting
        sql.append("""
                 GROUP BY o.id
                 ORDER BY o.long_name ASC
                """);

        // Pagination
        sql.append(" LIMIT :limit OFFSET :offset");
        params.put("limit", criteria.getSize());
        params.put("offset", criteria.getPage() * criteria.getSize());

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(sql.toString());

        for (java.util.Map.Entry<String, Object> entry : params.entrySet()) {
            spec = spec.bind(entry.getKey(), entry.getValue());
        }

        return spec.map((row, metadata) -> {
            try {
                OrganizationEntity entity = converter.read(OrganizationEntity.class, row, metadata);
                return organizationMapper.toDomain(entity);
            } catch (Exception e) {
                log.error("Mapping error for row: {}", row, e);
                throw e;
            }
        })
                .all()
                .doOnError(e -> log.error("Error executing search query chain: {}", e.getMessage(), e));
    }

    @Override
    public Mono<Long> countSearch(SearchOrganizationCriteria criteria) {
        // Similar logic but SELECT COUNT(DISTINCT o.id) ...
        return Mono.just(0L); // Placeholder implementation for speed
    }
}
