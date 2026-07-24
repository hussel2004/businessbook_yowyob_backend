package com.businessbook.backend.adapter.out.persistence.service;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for Service.
 */
@Component
@RequiredArgsConstructor
public class ServicePersistenceAdapter implements ServiceRepository {

    private final ServiceR2dbcRepository repository;
    private final ServiceMapper mapper;

    @Override
    public Mono<Service> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Flux<Service> findByOrganizationId(UUID organizationId) {
        return repository.findByOrganizationIdOrderByDisplayOrderAsc(organizationId).map(mapper::toDomain);
    }

    @Override
    public Flux<Service> findByAgencyId(UUID agencyId) {
        return repository.findByAgencyIdOrderByDisplayOrderAsc(agencyId).map(mapper::toDomain);
    }

    @Override
    public Flux<Service> findByOrganizationIdAndIsActiveTrue(UUID organizationId) {
        return repository.findByOrganizationIdAndIsActiveTrue(organizationId).map(mapper::toDomain);
    }

    @Override
    public Flux<Service> findByOrganizationIdAndIsFeaturedTrue(UUID organizationId) {
        return repository.findByOrganizationIdAndIsFeaturedTrue(organizationId).map(mapper::toDomain);
    }

    @Override
    public Flux<Service> findByCategoryId(UUID categoryId) {
        return repository.findByCategoryId(categoryId).map(mapper::toDomain);
    }

    @Override
    public Mono<Service> save(Service service) {
        ServiceEntity entity = mapper.toEntity(service);

        // If ID is null, this is definitively a new entity
        if (service.getId() == null) {
            entity.setNewEntity(true);
            return repository.save(entity).map(mapper::toDomain);
        }

        // Check if entity exists to determine if this is an insert or update
        return repository.existsById(service.getId())
                .flatMap(exists -> {
                    entity.setNewEntity(!exists);
                    return repository.save(entity);
                })
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> deleteByOrganizationId(UUID organizationId) {
        return repository.deleteByOrganizationId(organizationId);
    }

    @Override
    public Mono<Long> countByOrganizationId(UUID organizationId) {
        return repository.countByOrganizationId(organizationId);
    }
}
