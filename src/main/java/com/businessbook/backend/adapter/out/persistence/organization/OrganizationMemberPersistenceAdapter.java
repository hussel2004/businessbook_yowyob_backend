package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.OrganizationMember;
import com.businessbook.backend.domain.organization.port.out.OrganizationMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter implementing the OrganizationMemberRepository port.
 */
@Component
@RequiredArgsConstructor
public class OrganizationMemberPersistenceAdapter implements OrganizationMemberRepository {

    private final OrganizationMemberR2dbcRepository repository;
    private final OrganizationMemberMapper mapper;

    @Override
    public Mono<OrganizationMember> findById(UUID id) {
        return repository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<OrganizationMember> findByOrganizationId(UUID organizationId) {
        return repository.findByOrganizationId(organizationId)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<OrganizationMember> findByOrganizationIdAndActorId(UUID organizationId, UUID actorId) {
        return repository.findByOrganizationIdAndActorId(organizationId, actorId)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByOrganizationIdAndActorId(UUID organizationId, UUID actorId) {
        return repository.existsByOrganizationIdAndActorId(organizationId, actorId);
    }

    @Override
    public Mono<OrganizationMember> save(OrganizationMember member) {
        OrganizationMemberEntity entity = mapper.toEntity(member);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        entity.setUpdatedAt(Instant.now());
        return repository.save(entity)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Void> delete(UUID id) {
        return repository.deleteById(id);
    }
}
