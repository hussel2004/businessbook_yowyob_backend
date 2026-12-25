package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.OrganizationMember;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for organization member management.
 */
public interface OrganizationMemberUseCase {

    /**
     * Invite an existing user. They become a member only once they accept.
     *
     * @param role ADMIN (tout, sauf supprimer l'entreprise), MANAGER (fiche, commandes et messages)
     *             ou STAFF (commandes et messages)
     */
    Mono<OrganizationMember> inviteMember(UUID organizationId, String email, String role);

    Mono<OrganizationMember> updateMember(UUID organizationId, UUID memberId, String role);

    /**
     * Remove a member from the organization, or cancel a pending invitation.
     */
    Mono<Void> removeMember(UUID organizationId, UUID memberId);

    /** Only the invited person can accept. */
    Mono<OrganizationMember> acceptInvitation(UUID memberId, UUID actorId);

    Mono<Void> declineInvitation(UUID memberId, UUID actorId);
}
