package com.businessbook.backend.domain.category.port.in;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for category operations.
 */
public interface CategoryUseCase {

    /**
     * Get all categories as a flat list.
     */
    Flux<BusinessCategory> getAllCategories();

    /** Every category, inactive ones included. */
    Flux<BusinessCategory> getAllCategoriesForAdmin();

    /**
     * Get all root categories (top-level).
     */
    Flux<BusinessCategory> getRootCategories();

    /**
     * Get children of a category.
     */
    Flux<BusinessCategory> getChildren(UUID parentId);

    /**
     * Get category by ID with its children.
     */
    Mono<BusinessCategory> getCategoryById(UUID id);

    /**
     * Get category by slug.
     */
    Mono<BusinessCategory> getCategoryBySlug(String slug);

    /**
     * Get all featured categories.
     */
    Flux<BusinessCategory> getFeaturedCategories();

    /**
     * Create a new category.
     */
    Mono<BusinessCategory> createCategory(BusinessCategory category);

    /**
     * Update an existing category.
     */
    Mono<BusinessCategory> updateCategory(BusinessCategory category);

    /**
     * Delete a category.
     */
    Mono<Void> deleteCategory(UUID id);

    /**
     * Recalculate and update organization counts for all categories.
     */
    Mono<Void> syncCategoryCounts();
}
