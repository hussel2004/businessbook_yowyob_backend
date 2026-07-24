package com.businessbook.backend.domain.service.service;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.in.ServiceUseCase;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for organization service operations.
 */
@Slf4j
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class ServiceService implements ServiceUseCase {

    private final ServiceRepository serviceRepository;

    @Override
    public Flux<Service> getServicesByOrganization(UUID organizationId) {
        log.debug("Fetching services for organization: {}", organizationId);
        return serviceRepository.findByOrganizationId(organizationId);
    }

    @Override
    public Flux<Service> getServicesByAgency(UUID agencyId) {
        log.debug("Fetching services for agency: {}", agencyId);
        return serviceRepository.findByAgencyId(agencyId);
    }

    @Override
    public Mono<Service> getServiceById(UUID id) {
        log.debug("Fetching service by ID: {}", id);
        return serviceRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Service not found: " + id)));
    }

    @Override
    @Transactional
    public Mono<Service> createService(UUID organizationId, CreateServiceCommand command) {
        log.info("Creating service for organization: {}", organizationId);

        return serviceRepository.countByOrganizationId(organizationId)
                .flatMap(count -> {
                    Service service = Service.builder()
                            .id(UUID.randomUUID())
                            .organizationId(organizationId)
                            .agencyId(command.agencyId())
                            .categoryId(command.categoryId())
                            .name(command.name())
                            .description(command.description())
                            .priceType(command.priceType() != null ? command.priceType() : "fixed")
                            .priceMin(command.priceMin())
                            .priceMax(command.priceMax())
                            .currency(command.currency() != null ? command.currency() : "XAF")
                            .priceUnit(command.priceUnit())
                            .durationMinutes(command.durationMinutes())
                            .isActive(command.isActive() != null ? command.isActive() : true)
                            .isFeatured(false)
                            .imageUrl(command.imageUrl())
                            .displayOrder(count.intValue())
                            .createdAt(Instant.now())
                            .build();

                    return serviceRepository.save(service);
                });
    }

    @Override
    @Transactional
    public Mono<Service> updateService(UUID serviceId, UpdateServiceCommand command) {
        log.info("Updating service: {}", serviceId);

        return serviceRepository.findById(serviceId)
                .switchIfEmpty(Mono.error(new NotFoundException("Service not found: " + serviceId)))
                .flatMap(existing -> {
                    if (command.agencyId() != null)
                        existing.setAgencyId(command.agencyId());
                    if (command.categoryId() != null)
                        existing.setCategoryId(command.categoryId());
                    if (command.name() != null)
                        existing.setName(command.name());
                    if (command.description() != null)
                        existing.setDescription(command.description());
                    if (command.priceType() != null)
                        existing.setPriceType(command.priceType());
                    if (command.priceMin() != null)
                        existing.setPriceMin(command.priceMin());
                    if (command.priceMax() != null)
                        existing.setPriceMax(command.priceMax());
                    if (command.currency() != null)
                        existing.setCurrency(command.currency());
                    if (command.priceUnit() != null)
                        existing.setPriceUnit(command.priceUnit());
                    if (command.durationMinutes() != null)
                        existing.setDurationMinutes(command.durationMinutes());
                    if (command.isActive() != null)
                        existing.setIsActive(command.isActive());
                    if (command.isFeatured() != null)
                        existing.setIsFeatured(command.isFeatured());
                    if (command.imageUrl() != null)
                        existing.setImageUrl(command.imageUrl());
                    if (command.displayOrder() != null)
                        existing.setDisplayOrder(command.displayOrder());
                    existing.setUpdatedAt(Instant.now());

                    return serviceRepository.save(existing);
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteService(UUID serviceId) {
        log.info("Deleting service: {}", serviceId);
        return serviceRepository.deleteById(serviceId);
    }

    @Override
    public Flux<Service> getFeaturedServices(UUID organizationId) {
        log.debug("Fetching featured services for organization: {}", organizationId);
        return serviceRepository.findByOrganizationIdAndIsFeaturedTrue(organizationId);
    }
}
