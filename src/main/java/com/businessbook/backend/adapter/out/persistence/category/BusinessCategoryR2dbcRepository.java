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

    @Modifying
    @Query("UPDATE business_category SET organization_count = organization_count + 1 WHERE id = :categoryId")
    Mono<Void> incrementOrganizationCount(UUID categoryId);

    @Modifying
    @Query("UPDATE business_category SET organization_count = GREATEST(0, organization_count - 1) WHERE id = :categoryId")
    Mono<Void> decrementOrganizationCount(UUID categoryId);
}
