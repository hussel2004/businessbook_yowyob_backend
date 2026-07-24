package com.businessbook.backend.domain.service.port.out;

import com.businessbook.backend.domain.service.model.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for service persistence.
 */
public interface ServiceRepository {

    Mono<Service> findById(UUID id);

    Flux<Service> findByOrganizationId(UUID organizationId);

    Flux<Service> findByAgencyId(UUID agencyId);

    Flux<Service> findByOrganizationIdAndIsActiveTrue(UUID organizationId);

    Flux<Service> findByOrganizationIdAndIsFeaturedTrue(UUID organizationId);

    Flux<Service> findByCategoryId(UUID categoryId);

    Mono<Service> save(Service service);

    Mono<Void> deleteById(UUID id);

    Mono<Void> deleteByOrganizationId(UUID organizationId);

    Mono<Long> countByOrganizationId(UUID organizationId);
}
