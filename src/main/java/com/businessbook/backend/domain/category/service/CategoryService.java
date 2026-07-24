package com.businessbook.backend.domain.category.service;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.model.OrganizationCategory;
import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import com.businessbook.backend.domain.category.port.in.OrganizationCategoryUseCase;
import com.businessbook.backend.domain.category.port.out.CategoryRepository;
import com.businessbook.backend.domain.category.port.out.OrganizationCategoryRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service implementation for category operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService implements CategoryUseCase, OrganizationCategoryUseCase {

    private final CategoryRepository categoryRepository;
    private final OrganizationCategoryRepository organizationCategoryRepository;

    // ============ CategoryUseCase Implementation ============

    @Override
    public Flux<BusinessCategory> getAllCategories() {
        log.debug("Fetching all categories");
        return categoryRepository.findActive();
    }

    @Override
    public Flux<BusinessCategory> getRootCategories() {
        log.debug("Fetching root categories");
        return categoryRepository.findRootCategories();
    }

    @Override
    public Flux<BusinessCategory> getChildren(UUID parentId) {
        log.debug("Fetching children for category: {}", parentId);
        return categoryRepository.findByParentId(parentId);
    }

    @Override
    public Mono<BusinessCategory> getCategoryById(UUID id) {
        log.debug("Fetching category by ID: {}", id);
        return categoryRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Category not found: " + id)));
    }

    @Override
    public Mono<BusinessCategory> getCategoryBySlug(String slug) {
        log.debug("Fetching category by slug: {}", slug);
        return categoryRepository.findBySlug(slug)
                .switchIfEmpty(Mono.error(new NotFoundException("Category not found: " + slug)));
    }

    @Override
    public Flux<BusinessCategory> getFeaturedCategories() {
        log.debug("Fetching featured categories");
        return categoryRepository.findFeatured();
    }

    @Override
    @Transactional
    public Mono<BusinessCategory> createCategory(BusinessCategory category) {
        log.info("Creating category: {}", category.getName());
        if (category.getId() == null) {
            category.setId(UUID.randomUUID());
        }
        if (category.getCreatedAt() == null) {
            category.setCreatedAt(Instant.now());
        }
        category.setUpdatedAt(Instant.now());

        // Ensure slug is unique? Repository implementation usually handles unique
        // constraint exception
        return categoryRepository.save(category);
    }

    @Override
    @Transactional
    public Mono<BusinessCategory> updateCategory(BusinessCategory category) {
        log.info("Updating category: {}", category.getId());
        return categoryRepository.findById(category.getId())
                .switchIfEmpty(Mono.error(new NotFoundException("Category not found: " + category.getId())))
                .flatMap(existing -> {
                    // Map fields that can be updated
                    // Assuming 'category' object passed in has the updated values
                    // We might want to selectively update, but for now replace is okay
                    // if the caller ensures creation of full object or we merge here.
                    // Given the use case, I'll update key fields.
                    existing.setName(category.getName());
                    existing.setSlug(category.getSlug());
                    existing.setDescription(category.getDescription());
                    existing.setIcon(category.getIcon());
                    existing.setColor(category.getColor());
                    existing.setImageUrl(category.getImageUrl());
                    existing.setDisplayOrder(category.getDisplayOrder());
                    existing.setIsActive(category.getIsActive());
                    existing.setParentId(category.getParentId());
                    existing.setUpdatedAt(Instant.now());

                    return categoryRepository.save(existing);
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteCategory(UUID id) {
        log.info("Deleting category: {}", id);
        return categoryRepository.delete(id);
    }

    @Override
    @Transactional
    public Mono<Void> syncCategoryCounts() {
        log.info("Syncing category organization counts");
        return categoryRepository.findAll()
                .flatMap(category -> organizationCategoryRepository.countByCategoryId(category.getId())
                        .flatMap(count -> {
                            if (category.getOrganizationCount() != count.intValue()) {
                                log.info("Updating count for category {}: {} -> {}",
                                        category.getName(), category.getOrganizationCount(), count);
                                category.setOrganizationCount(count.intValue());
                                category.setUpdatedAt(Instant.now());
                                return categoryRepository.save(category);
                            }
                            return Mono.just(category);
                        }))
                .then();
    }

    // ============ OrganizationCategoryUseCase Implementation ============

    @Override
    public Flux<OrganizationCategory> getCategoriesForOrganization(UUID organizationId) {
        log.debug("Fetching categories for organization: {}", organizationId);
        return organizationCategoryRepository.findByOrganizationId(organizationId);
    }

    @Override
    @Transactional
    public Flux<OrganizationCategory> setCategories(UUID organizationId, List<UUID> categoryIds,
            UUID primaryCategoryId) {
        log.info("Setting categories for organization: {}", organizationId);

        return organizationCategoryRepository.deleteByOrganizationId(organizationId)
                .thenMany(Flux.fromIterable(categoryIds)
                        .index()
                        .flatMap(tuple -> {
                            int index = tuple.getT1().intValue();
                            UUID categoryId = tuple.getT2();
                            boolean isPrimary = categoryId.equals(primaryCategoryId);

                            OrganizationCategory orgCategory = OrganizationCategory.builder()
                                    .id(UUID.randomUUID())
                                    .organizationId(organizationId)
                                    .categoryId(categoryId)
                                    .isPrimary(isPrimary)
                                    .displayOrder(index)
                                    .createdAt(Instant.now())
                                    .build();

                            return organizationCategoryRepository.save(orgCategory)
                                    .doOnSuccess(saved -> categoryRepository.incrementOrganizationCount(categoryId)
                                            .subscribe());
                        }));
    }

    @Override
    @Transactional
    public Mono<OrganizationCategory> addCategory(UUID organizationId, UUID categoryId, boolean isPrimary) {
        log.info("Adding category {} to organization {} (primary: {})", categoryId, organizationId, isPrimary);

        return organizationCategoryRepository.findByOrganizationIdAndCategoryId(organizationId, categoryId)
                .flatMap(existing -> Mono.error(new IllegalStateException("Category already assigned to organization")))
                .switchIfEmpty(Mono.defer(() -> {
                    Mono<Void> clearPrimary = isPrimary
                            ? organizationCategoryRepository.clearPrimaryForOrganization(organizationId)
                            : Mono.empty();

                    return clearPrimary.then(organizationCategoryRepository.countByOrganizationId(organizationId))
                            .flatMap(count -> {
                                OrganizationCategory orgCategory = OrganizationCategory.builder()
                                        .id(UUID.randomUUID())
                                        .organizationId(organizationId)
                                        .categoryId(categoryId)
                                        .isPrimary(isPrimary)
                                        .displayOrder(count.intValue())
                                        .createdAt(Instant.now())
                                        .build();

                                return organizationCategoryRepository.save(orgCategory)
                                        .doOnSuccess(saved -> categoryRepository.incrementOrganizationCount(categoryId)
                                                .subscribe());
                            });
                }))
                .cast(OrganizationCategory.class);
    }

    @Override
    @Transactional
    public Mono<Void> removeCategory(UUID organizationId, UUID categoryId) {
        log.info("Removing category {} from organization {}", categoryId, organizationId);

        return organizationCategoryRepository.deleteByOrganizationIdAndCategoryId(organizationId, categoryId)
                .then(categoryRepository.decrementOrganizationCount(categoryId));
    }

    @Override
    @Transactional
    public Mono<Void> setPrimaryCategory(UUID organizationId, UUID categoryId) {
        log.info("Setting primary category {} for organization {}", categoryId, organizationId);

        return organizationCategoryRepository.clearPrimaryForOrganization(organizationId)
                .then(organizationCategoryRepository.findByOrganizationIdAndCategoryId(organizationId, categoryId))
                .switchIfEmpty(Mono.error(new NotFoundException("Category not assigned to organization")))
                .flatMap(orgCategory -> {
                    orgCategory.setIsPrimary(true);
                    return organizationCategoryRepository.save(orgCategory);
                })
                .then();
    }
}
