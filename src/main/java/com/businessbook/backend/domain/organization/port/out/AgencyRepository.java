package com.businessbook.backend.domain.organization.port.out;

import com.businessbook.backend.domain.organization.model.Agency;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for branch persistence operations.
 */
public interface AgencyRepository {

    Mono<Agency> findById(UUID id);

    Mono<Agency> findByOrganizationIdAndSlug(UUID organizationId, String slug);

    Flux<Agency> findByOrganizationId(UUID organizationId);

    Mono<Boolean> existsByOrganizationIdAndSlug(UUID organizationId, String slug);

    Mono<Agency> save(Agency agency);

    Mono<Void> softDelete(UUID id);
}
