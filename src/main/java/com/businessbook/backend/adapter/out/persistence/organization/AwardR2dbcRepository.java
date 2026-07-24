package com.businessbook.backend.adapter.out.persistence.organization;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for awards.
 */
public interface AwardR2dbcRepository extends R2dbcRepository<AwardEntity, UUID> {

    Flux<AwardEntity> findByOrganizationIdOrderByDisplayOrderAsc(UUID organizationId);

    @Modifying
    @Query("DELETE FROM organization_award WHERE id = :id")
    Mono<Void> deleteById(UUID id);
}
