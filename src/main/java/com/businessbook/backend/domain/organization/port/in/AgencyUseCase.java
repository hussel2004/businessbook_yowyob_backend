package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.Agency;
import com.businessbook.backend.domain.organization.model.OpeningHours;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Port interface for managing branches.
 */
public interface AgencyUseCase {

    /**
     * Get an agency by ID.
     */
    Mono<Agency> getAgencyById(UUID agencyId);

    /**
     * Get all agencies for an organization.
     */
    Flux<Agency> getAgenciesByOrganizationId(UUID organizationId);

    /**
     * Create a new agency for an organization.
     *
     * @param organizationId The organization ID
     * @param requesterId    The actor ID making the request (for authorization)
     * @param agency         The agency data
     */
    Mono<Agency> createAgency(UUID organizationId, UUID requesterId, Agency agency);

    /**
     * Update an agency.
     *
     * @param agencyId    The agency ID
     * @param requesterId The actor ID making the request (for authorization)
     * @param agency      The updated agency data
     */
    Mono<Agency> updateAgency(UUID agencyId, UUID requesterId, Agency agency);

    /**
     * Delete an agency.
     *
     * @param agencyId    The agency ID
     * @param requesterId The actor ID making the request (for authorization)
     */
    Mono<Void> deleteAgency(UUID agencyId, UUID requesterId);

    /**
     * Get opening hours for an agency.
     */
    Flux<OpeningHours> getOpeningHours(UUID agencyId);

    /**
     * Set opening hours for an agency (replaces all existing hours).
     *
     * @param agencyId     The agency ID
     * @param requesterId  The actor ID making the request (for authorization)
     * @param openingHours The list of opening hours
     */
    Flux<OpeningHours> setOpeningHours(UUID agencyId, UUID requesterId, List<OpeningHours> openingHours);
}
