package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.OrganizationMember;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for organization member management.
 */
public interface OrganizationMemberUseCase {

        /**
         * Get all members of an organization.
         */
        Flux<OrganizationMember> getMembers(UUID organizationId);

        /**
         * Get a specific member record.
         */
        Mono<OrganizationMember> getMember(UUID organizationId, UUID memberId);

        /**
         * Invite a new member to the organization.
         */
        Mono<OrganizationMember> inviteMember(UUID organizationId, InviteMemberCommand command);

        /**
         * Update a member's role or branch assignment.
         */
        Mono<OrganizationMember> updateMember(UUID organizationId, UUID memberId, UpdateMemberCommand command);

        /**
         * Remove a member from the organization.
         */
        Mono<Void> removeMember(UUID organizationId, UUID memberId);

        /**
         * Check if a user is a member of an organization with specific permissions.
         */
        Mono<Boolean> isMember(UUID organizationId, UUID userId);

        record InviteMemberCommand(
                        String email,
                        String role, // ADMIN, MANAGER, STAFF
                        UUID agencyId,
                        UUID invitedBy) {
        }

        record UpdateMemberCommand(
                        String role,
                        UUID agencyId,
                        UUID updatedBy) {
        }
}
