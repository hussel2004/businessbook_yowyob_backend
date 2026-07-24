package com.businessbook.backend.domain.category.port.in;

import com.businessbook.backend.domain.category.model.OrganizationCategory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Use case for managing organization-category relationships.
 */
public interface OrganizationCategoryUseCase {

    /**
     * Get all categories for an organization.
     */
    Flux<OrganizationCategory> getCategoriesForOrganization(UUID organizationId);

    /**
     * Set categories for an organization (replaces existing).
     */
    Flux<OrganizationCategory> setCategories(UUID organizationId, List<UUID> categoryIds, UUID primaryCategoryId);

    /**
     * Add a category to an organization.
     */
    Mono<OrganizationCategory> addCategory(UUID organizationId, UUID categoryId, boolean isPrimary);

    /**
     * Remove a category from an organization.
     */
    Mono<Void> removeCategory(UUID organizationId, UUID categoryId);

    /**
     * Set primary category for an organization.
     */
    Mono<Void> setPrimaryCategory(UUID organizationId, UUID categoryId);
}
