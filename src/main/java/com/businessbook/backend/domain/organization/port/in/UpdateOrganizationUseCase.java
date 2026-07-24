package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.Organization;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for updating an organization.
 */
public interface UpdateOrganizationUseCase {

    /**
     * Update an organization.
     *
     * @param id           The organization ID
     * @param requesterId  The actor ID making the request (for authorization)
     * @param organization The updated organization data
     * @return The updated organization
     */
    Mono<Organization> updateOrganization(UUID id, UUID requesterId, Organization organization);

    /**
     * Soft delete an organization.
     *
     * @param id          The organization ID
     * @param requesterId The actor ID making the request (for authorization)
     */
    Mono<Void> deleteOrganization(UUID id, UUID requesterId);

    /**
     * Update organization status (admin).
     */
    Mono<Organization> updateStatus(UUID id, String status);

    /**
     * Verify organization (admin).
     */
    Mono<Organization> verify(UUID id);

    /**
     * Unverify organization (admin).
     */
    Mono<Organization> unverify(UUID id);
}
