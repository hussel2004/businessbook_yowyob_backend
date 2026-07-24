package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.Organization;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for creating an organization.
 */
public interface CreateOrganizationUseCase {

    Mono<Organization> createOrganization(UUID ownerId, Organization organization);

    /**
     * Back-fills kernel_org_id for any org owned by ownerId that was created
     * before the kernel sync feature. Called on login so existing orgs catch up.
     */
    Mono<Void> syncPendingOrganizations(UUID ownerId);

    /**
     * Imports organizations that exist in the kernel but not yet in BusinessBook.
     * Called on login after syncPendingOrganizations.
     */
    Mono<Void> importFromKernel(UUID actorId);
}
