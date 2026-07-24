package com.businessbook.backend.adapter.out.persistence.organization;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC repository for organization persistence.
 */
@Repository
public interface OrganizationR2dbcRepository extends ReactiveCrudRepository<OrganizationEntity, UUID>,
        com.businessbook.backend.domain.organization.port.out.OrganizationRepositoryCustom {

    Mono<OrganizationEntity> findBySlug(String slug);

    Mono<Boolean> existsBySlug(String slug);

    @Query("SELECT * FROM organization WHERE kernel_org_id = :kernelOrgId AND deleted_at IS NULL LIMIT 1")
    Mono<OrganizationEntity> findByKernelOrgId(UUID kernelOrgId);

    @Query("SELECT * FROM organization WHERE owner_id = :ownerId AND deleted_at IS NULL")
    Flux<OrganizationEntity> findByOwnerId(UUID ownerId);

    @Query("SELECT COUNT(*) FROM organization WHERE owner_id = :ownerId AND deleted_at IS NULL")
    Mono<Long> countByOwnerId(UUID ownerId);

    @Modifying
    @Query("UPDATE organization SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    Mono<Void> softDelete(UUID id, Instant deletedAt, Instant updatedAt);
}
