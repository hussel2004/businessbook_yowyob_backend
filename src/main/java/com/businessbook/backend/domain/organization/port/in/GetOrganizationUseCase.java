package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.Organization;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for getting organization data.
 */
public interface GetOrganizationUseCase {

    /**
     * Get an organization by ID.
     */
    Mono<Organization> getById(UUID id);

    /**
     * Get an organization by slug.
     */
    Mono<Organization> getBySlug(String slug);

    /**
     * Get all organizations owned by a specific actor.
     */
    Flux<Organization> getByOwnerId(UUID ownerId);

    /**
     * Get all organizations (admin).
     */
    Flux<Organization> getAll();

    Mono<Long> countByOwnerId(java.util.UUID ownerId);
}
