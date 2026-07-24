package com.businessbook.backend.adapter.out.persistence.category;

import com.businessbook.backend.domain.category.model.OrganizationCategory;
import com.businessbook.backend.domain.category.port.out.OrganizationCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for OrganizationCategory.
 */
@Component
@RequiredArgsConstructor
public class OrganizationCategoryPersistenceAdapter implements OrganizationCategoryRepository {

    private final OrganizationCategoryR2dbcRepository repository;
    private final OrganizationCategoryMapper mapper;

    @Override
    public Flux<OrganizationCategory> findByOrganizationId(UUID organizationId) {
        return repository.findByOrganizationIdOrderByDisplayOrderAsc(organizationId).map(mapper::toDomain);
    }

    @Override
    public Flux<OrganizationCategory> findByCategoryId(UUID categoryId) {
        return repository.findByCategoryId(categoryId).map(mapper::toDomain);
    }

    @Override
    public Mono<OrganizationCategory> findByOrganizationIdAndCategoryId(UUID organizationId, UUID categoryId) {
        return repository.findByOrganizationIdAndCategoryId(organizationId, categoryId).map(mapper::toDomain);
    }

    @Override
    public Mono<OrganizationCategory> save(OrganizationCategory organizationCategory) {
        return repository.save(mapper.toEntity(organizationCategory)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteByOrganizationId(UUID organizationId) {
        return repository.deleteByOrganizationId(organizationId);
    }

    @Override
    public Mono<Void> deleteByOrganizationIdAndCategoryId(UUID organizationId, UUID categoryId) {
        return repository.deleteByOrganizationIdAndCategoryId(organizationId, categoryId);
    }

    @Override
    public Mono<Void> clearPrimaryForOrganization(UUID organizationId) {
        return repository.clearPrimaryForOrganization(organizationId);
    }

    @Override
    public Mono<Long> countByOrganizationId(UUID organizationId) {
        return repository.countByOrganizationId(organizationId);
    }

    @Override
    public Mono<Long> countByCategoryId(UUID categoryId) {
        return repository.countByCategoryId(categoryId);
    }
}
