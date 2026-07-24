package com.businessbook.backend.adapter.out.persistence.suggestion;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Suggestion entities.
 */
@Repository
public interface SuggestionR2dbcRepository extends R2dbcRepository<SuggestionEntity, UUID> {

    @Query("SELECT * FROM suggestion WHERE organization_id = :organizationId " +
            "AND (:status IS NULL OR status = :status) " +
            "ORDER BY created_at DESC")
    Flux<SuggestionEntity> findByOrganizationId(UUID organizationId, String status);

    @Query("SELECT COUNT(*) FROM suggestion WHERE organization_id = :organizationId " +
            "AND (:status IS NULL OR status = :status)")
    Mono<Long> countByOrganizationId(UUID organizationId, String status);
}
