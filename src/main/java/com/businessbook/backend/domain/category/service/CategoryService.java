package com.businessbook.backend.domain.category.service;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.model.OrganizationCategory;
import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import com.businessbook.backend.domain.category.port.in.OrganizationCategoryUseCase;
import com.businessbook.backend.domain.category.port.out.CategoryRepository;
import com.businessbook.backend.domain.category.port.out.OrganizationCategoryRepository;
import com.businessbook.backend.infrastructure.exception.ConflictException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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
    public Flux<BusinessCategory> getAllCategoriesForAdmin() {
        return categoryRepository.findAll()
                .sort(Comparator.comparing(BusinessCategory::getDisplayOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(BusinessCategory::getName));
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
        if (category.getName() == null || category.getName().isBlank()) {
            return Mono.error(new ValidationException("Le nom de la catégorie est obligatoire"));
        }
        if (category.getId() == null) {
            category.setId(UUID.randomUUID());
        }
        category.setSlug(slug(estVide(category.getSlug()) ? category.getName() : category.getSlug()));
        if (estVide(category.getCode())) {
            String code = category.getSlug().toUpperCase(Locale.ROOT).replace('-', '_');
            category.setCode(code.substring(0, Math.min(code.length(), 50)));
        }
        if (category.getIsActive() == null) {
            category.setIsActive(true);
        }
        if (category.getDisplayOrder() == null) {
            category.setDisplayOrder(0);
        }
        category.setCreatedAt(Instant.now());
        category.setUpdatedAt(Instant.now());

        return level(category.getParentId()).flatMap(level -> {
            category.setLevel(level);
            return categoryRepository.save(category);
        });
    }

    private Mono<Integer> level(UUID parentId) {
        return parentId == null ? Mono.just(0)
                : categoryRepository.findById(parentId)
                        .switchIfEmpty(Mono.error(new NotFoundException("Category not found: " + parentId)))
                        .map(parent -> (parent.getLevel() == null ? 0 : parent.getLevel()) + 1);
    }

    private static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }

    private static String slug(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    @Override
    @Transactional
    public Mono<BusinessCategory> updateCategory(BusinessCategory category) {
        log.info("Updating category: {}", category.getId());
        return categoryRepository.findById(category.getId())
                .switchIfEmpty(Mono.error(new NotFoundException("Category not found: " + category.getId())))
                .flatMap(existing -> {
                    // Un champ absent de la demande garde sa valeur
                    if (!estVide(category.getName())) existing.setName(category.getName());
                    if (!estVide(category.getSlug())) existing.setSlug(slug(category.getSlug()));
                    if (category.getDescription() != null) existing.setDescription(category.getDescription());
                    if (category.getIcon() != null) existing.setIcon(category.getIcon());
                    if (category.getColor() != null) existing.setColor(category.getColor());
                    if (category.getImageUrl() != null) existing.setImageUrl(category.getImageUrl());
                    if (category.getDisplayOrder() != null) existing.setDisplayOrder(category.getDisplayOrder());
                    if (category.getIsActive() != null) existing.setIsActive(category.getIsActive());
                    if (category.getParentId() != null) existing.setParentId(category.getParentId());
                    existing.setUpdatedAt(Instant.now());

                    return categoryRepository.save(existing);
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteCategory(UUID id) {
        log.info("Deleting category: {}", id);
        return organizationCategoryRepository.countByCategoryId(id)
                .flatMap(nombre -> nombre > 0
                        ? Mono.<Void>error(new ConflictException("Cette catégorie est utilisée par " + nombre
                                + " entreprise(s). Désactivez-la plutôt que de la supprimer."))
                        : categoryRepository.delete(id));
    }

    @Override
    @Transactional
    public Mono<Void> syncCategoryCounts() {
        return categoryRepository.refreshOrganizationCounts();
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

                            return organizationCategoryRepository.save(orgCategory);
                        })
                        .collectList()
                        .flatMap(saved -> categoryRepository.refreshOrganizationCounts().thenReturn(saved))
                        .flatMapIterable(saved -> saved));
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
                                        .flatMap(saved -> categoryRepository.refreshOrganizationCounts()
                                                .thenReturn(saved));
                            });
                }))
                .cast(OrganizationCategory.class);
    }

    @Override
    @Transactional
    public Mono<Void> removeCategory(UUID organizationId, UUID categoryId) {
        log.info("Removing category {} from organization {}", categoryId, organizationId);

        return organizationCategoryRepository.deleteByOrganizationIdAndCategoryId(organizationId, categoryId)
                .then(categoryRepository.refreshOrganizationCounts());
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
