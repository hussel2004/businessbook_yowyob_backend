package com.businessbook.backend.adapter.out.persistence.organization;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for organization member persistence.
 */
@Repository
public interface OrganizationMemberR2dbcRepository extends ReactiveCrudRepository<OrganizationMemberEntity, UUID> {

    Flux<OrganizationMemberEntity> findByOrganizationId(UUID organizationId);

    Mono<OrganizationMemberEntity> findByOrganizationIdAndActorId(UUID organizationId, UUID actorId);

    Mono<Boolean> existsByOrganizationIdAndActorId(UUID organizationId, UUID actorId);
}
