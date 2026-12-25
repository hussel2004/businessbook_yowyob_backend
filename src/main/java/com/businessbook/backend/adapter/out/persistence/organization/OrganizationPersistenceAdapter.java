package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter implementing the OrganizationRepository port.
 */
@Component
@RequiredArgsConstructor
public class OrganizationPersistenceAdapter implements OrganizationRepository {

    private final OrganizationR2dbcRepository repository;
    private final OrganizationMapper mapper;
    private final DatabaseClient databaseClient;

    @Override
    public Mono<Organization> findById(UUID id) {
        return repository.findById(id)
                .flatMap(this::enrichWithCategories);
    }

    @Override
    public Mono<Organization> findBySlug(String slug) {
        return repository.findBySlug(slug)
                .flatMap(this::enrichWithCategories);
    }

    @Override
    public Mono<Boolean> existsBySlug(String slug) {
        return repository.existsBySlug(slug);
    }

    @Override
    public Flux<Organization> findByOwnerId(UUID ownerId) {
        return repository.findByOwnerId(ownerId)
                .flatMap(this::enrichWithCategories);
    }

    @Override
    public Mono<Long> countByOwnerId(UUID ownerId) {
        return repository.countByOwnerId(ownerId);
    }

    @Override
    public Mono<Organization> save(Organization organization) {
        OrganizationEntity entity = mapper.toEntity(organization);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        entity.setUpdatedAt(Instant.now());
        return repository.save(entity)
                .flatMap(this::enrichWithCategories);
    }

    @Override
    public Mono<Void> softDelete(UUID id) {
        Instant now = Instant.now();
        return repository.softDelete(id, now, now);
    }

    @Override
    public Mono<Organization> findByKernelOrgId(UUID kernelOrgId) {
        return repository.findByKernelOrgId(kernelOrgId)
                .flatMap(this::enrichWithCategories);
    }

    @Override
    public Flux<Organization> findByIds(Iterable<UUID> ids) {
        return repository.findAllById(ids)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<Organization> findAll() {
        return repository.findAll()
                .flatMap(this::enrichWithCategories);
    }

    @Override
    public Flux<Organization> search(com.businessbook.backend.domain.search.model.SearchOrganizationCriteria criteria) {
        return repository.search(criteria);
    }

    @Override
    public Mono<Long> countSearch(com.businessbook.backend.domain.search.model.SearchOrganizationCriteria criteria) {
        return repository.countSearch(criteria);
    }

    @Override
    public Flux<Organization> findSimilar(UUID organizationId, int limit) {
        return repository.findSimilar(organizationId, limit);
    }

    @Override
    public Flux<String> suggestNames(String debut, int limit) {
        return repository.suggestNames(debut, limit);
    }

    private Mono<Organization> enrichWithCategories(OrganizationEntity entity) {
        Organization domain = mapper.toDomain(entity);
        return databaseClient.sql(
                "SELECT bc.id, bc.slug FROM business_category bc JOIN organization_category oc ON bc.id = oc.category_id WHERE oc.organization_id = :orgId")
                .bind("orgId", entity.getId())
                .map((row, metadata) -> new java.util.AbstractMap.SimpleEntry<>(
                        row.get("id", java.util.UUID.class),
                        row.get("slug", String.class)))
                .all()
                .collectList()
                .map(entries -> {
                    domain.setCategoryIds(entries.stream().map(java.util.Map.Entry::getKey).toList());
                    domain.setCategories(entries.stream().map(java.util.Map.Entry::getValue).toList());
                    return domain;
                });
    }
}
