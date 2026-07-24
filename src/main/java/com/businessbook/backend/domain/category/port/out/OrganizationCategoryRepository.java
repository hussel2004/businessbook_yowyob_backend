package com.businessbook.backend.domain.category.port.out;

import com.businessbook.backend.domain.category.model.OrganizationCategory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for organization-category relationship persistence.
 */
public interface OrganizationCategoryRepository {

    Flux<OrganizationCategory> findByOrganizationId(UUID organizationId);

    Flux<OrganizationCategory> findByCategoryId(UUID categoryId);

    Mono<OrganizationCategory> findByOrganizationIdAndCategoryId(UUID organizationId, UUID categoryId);

    Mono<OrganizationCategory> save(OrganizationCategory organizationCategory);

    Mono<Void> deleteByOrganizationId(UUID organizationId);

    Mono<Void> deleteByOrganizationIdAndCategoryId(UUID organizationId, UUID categoryId);

    Mono<Void> clearPrimaryForOrganization(UUID organizationId);

    Mono<Long> countByOrganizationId(UUID organizationId);

    Mono<Long> countByCategoryId(UUID categoryId);
}
