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
 * R2DBC repository for agency persistence.
 */
@Repository
public interface AgencyR2dbcRepository extends ReactiveCrudRepository<AgencyEntity, UUID> {

    Flux<AgencyEntity> findByOrganizationId(UUID organizationId);

    Mono<AgencyEntity> findByOrganizationIdAndSlug(UUID organizationId, String slug);

    Mono<Boolean> existsByOrganizationIdAndSlug(UUID organizationId, String slug);

    @Modifying
    @Query("UPDATE agency SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    Mono<Void> softDelete(UUID id, Instant deletedAt, Instant updatedAt);

    Mono<AgencyEntity> findByOrganizationIdAndIsHeadquartersTrue(UUID organizationId);
}
