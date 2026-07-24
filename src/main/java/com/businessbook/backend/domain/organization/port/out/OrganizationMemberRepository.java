package com.businessbook.backend.domain.organization.port.out;

import com.businessbook.backend.domain.organization.model.OrganizationMember;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for organization member persistence operations.
 */
public interface OrganizationMemberRepository {

    Mono<OrganizationMember> findById(UUID id);

    Flux<OrganizationMember> findByOrganizationId(UUID organizationId);

    Mono<OrganizationMember> findByOrganizationIdAndActorId(UUID organizationId, UUID actorId);

    Mono<Boolean> existsByOrganizationIdAndActorId(UUID organizationId, UUID actorId);

    Mono<OrganizationMember> save(OrganizationMember member);

    Mono<Void> delete(UUID id);
}
