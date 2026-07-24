package com.businessbook.backend.adapter.out.persistence.category;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for organization_category junction table.
 */
@Repository
public interface OrganizationCategoryR2dbcRepository extends ReactiveCrudRepository<OrganizationCategoryEntity, UUID> {

    Flux<OrganizationCategoryEntity> findByOrganizationIdOrderByDisplayOrderAsc(UUID organizationId);

    Flux<OrganizationCategoryEntity> findByCategoryId(UUID categoryId);

    Mono<OrganizationCategoryEntity> findByOrganizationIdAndCategoryId(UUID organizationId, UUID categoryId);

    Mono<Void> deleteByOrganizationId(UUID organizationId);

    Mono<Void> deleteByOrganizationIdAndCategoryId(UUID organizationId, UUID categoryId);

    @Modifying
    @Query("UPDATE organization_category SET is_primary = false WHERE organization_id = :organizationId")
    Mono<Void> clearPrimaryForOrganization(UUID organizationId);

    Mono<Long> countByOrganizationId(UUID organizationId);

    Mono<Long> countByCategoryId(UUID categoryId);
}
