package com.businessbook.backend.adapter.out.persistence.category;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for business_category table.
 */
@Repository
public interface BusinessCategoryR2dbcRepository extends ReactiveCrudRepository<BusinessCategoryEntity, UUID> {

    Mono<BusinessCategoryEntity> findBySlug(String slug);

    Mono<BusinessCategoryEntity> findByCode(String code);

    Flux<BusinessCategoryEntity> findByParentIdOrderByDisplayOrderAsc(UUID parentId);

    @Query("SELECT * FROM business_category WHERE parent_id IS NULL AND is_active = true ORDER BY display_order ASC")
    Flux<BusinessCategoryEntity> findRootCategories();

    @Query("SELECT * FROM business_category WHERE is_featured = true AND is_active = true ORDER BY display_order ASC")
    Flux<BusinessCategoryEntity> findFeatured();

    @Query("SELECT * FROM business_category WHERE is_active = true ORDER BY level ASC, display_order ASC")
    Flux<BusinessCategoryEntity> findActiveOrderByLevelAndDisplayOrder();

    /** Une catégorie compte aussi les entreprises de ses sous-catégories, comme la recherche. */
    @Modifying
    @Query("""
            UPDATE business_category c SET organization_count = x.nombre
            FROM (SELECT bc.id, COUNT(DISTINCT o.id) AS nombre FROM business_category bc
                  LEFT JOIN business_category sous ON sous.id = bc.id OR sous.parent_id = bc.id
                  LEFT JOIN organization_category oc ON oc.category_id = sous.id
                  LEFT JOIN organization o ON o.id = oc.organization_id AND o.deleted_at IS NULL
                       AND COALESCE(o.status, 'pending') <> 'suspended'
                  GROUP BY bc.id) x
            WHERE c.id = x.id AND c.organization_count IS DISTINCT FROM x.nombre""")
    Mono<Void> refreshOrganizationCounts();
}
