package com.businessbook.backend.domain.organization.port.out;

import com.businessbook.backend.domain.organization.model.Organization;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for organization persistence operations.
 */
public interface OrganizationRepository {

    Flux<Organization> search(com.businessbook.backend.domain.search.model.SearchOrganizationCriteria criteria);

    Mono<Long> countSearch(com.businessbook.backend.domain.search.model.SearchOrganizationCriteria criteria);

    Mono<Organization> findById(UUID id);

    Mono<Organization> findBySlug(String slug);

    Mono<Organization> findByKernelOrgId(UUID kernelOrgId);

    Mono<Boolean> existsBySlug(String slug);

    Flux<Organization> findByOwnerId(UUID ownerId);

    Mono<Long> countByOwnerId(UUID ownerId);

    Mono<Organization> save(Organization organization);

    Mono<Void> softDelete(UUID id);

    Flux<Organization> findByIds(Iterable<UUID> ids);

    Flux<Organization> findAll();

    /** Entreprises visibles qui partagent une catégorie avec celle-ci. */
    Flux<Organization> findSimilar(UUID organizationId, int limit);

    /** Noms d'entreprises visibles contenant le texte saisi. */
    Flux<String> suggestNames(String debut, int limit);
}
