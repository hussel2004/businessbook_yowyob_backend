package com.businessbook.backend.adapter.out.persistence.category;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.port.out.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for BusinessCategory.
 */
@Component
@RequiredArgsConstructor
public class CategoryPersistenceAdapter implements CategoryRepository {

    private final BusinessCategoryR2dbcRepository repository;
    private final BusinessCategoryMapper mapper;

    @Override
    public Mono<BusinessCategory> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Mono<BusinessCategory> findBySlug(String slug) {
        return repository.findBySlug(slug).map(mapper::toDomain);
    }

    @Override
    public Mono<BusinessCategory> findByCode(String code) {
        return repository.findByCode(code).map(mapper::toDomain);
    }

    @Override
    public Flux<BusinessCategory> findAll() {
        return repository.findAll().map(mapper::toDomain);
    }

    @Override
    public Flux<BusinessCategory> findByParentId(UUID parentId) {
        return repository.findByParentIdOrderByDisplayOrderAsc(parentId).map(mapper::toDomain);
    }

    @Override
    public Flux<BusinessCategory> findRootCategories() {
        return repository.findRootCategories().map(mapper::toDomain);
    }

    @Override
    public Flux<BusinessCategory> findFeatured() {
        return repository.findFeatured().map(mapper::toDomain);
    }

    @Override
    public Flux<BusinessCategory> findActive() {
        return repository.findActiveOrderByLevelAndDisplayOrder().map(mapper::toDomain);
    }

    @Override
    public Mono<BusinessCategory> save(BusinessCategory category) {
        return repository.save(mapper.toEntity(category)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> delete(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> incrementOrganizationCount(UUID categoryId) {
        return repository.incrementOrganizationCount(categoryId);
    }

    @Override
    public Mono<Void> decrementOrganizationCount(UUID categoryId) {
        return repository.decrementOrganizationCount(categoryId);
    }
}
