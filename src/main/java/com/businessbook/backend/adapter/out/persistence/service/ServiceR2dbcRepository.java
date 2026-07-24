package com.businessbook.backend.adapter.out.persistence.service;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for service table.
 */
@Repository
public interface ServiceR2dbcRepository extends ReactiveCrudRepository<ServiceEntity, UUID> {

    Flux<ServiceEntity> findByOrganizationIdOrderByDisplayOrderAsc(UUID organizationId);

    Flux<ServiceEntity> findByAgencyIdOrderByDisplayOrderAsc(UUID agencyId);

    Flux<ServiceEntity> findByOrganizationIdAndIsActiveTrue(UUID organizationId);

    Flux<ServiceEntity> findByOrganizationIdAndIsFeaturedTrue(UUID organizationId);

    Flux<ServiceEntity> findByCategoryId(UUID categoryId);

    Mono<Void> deleteByOrganizationId(UUID organizationId);

    Mono<Long> countByOrganizationId(UUID organizationId);
}
