package com.businessbook.backend.domain.service.service;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.in.ServiceUseCase;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for organization service operations.
 */
@Slf4j
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class ServiceService implements ServiceUseCase {

    private static final Set<String> ORDER_MODES = Set.of("ORDER", "BOOKING", "QUOTE", "NONE");
    private static final String AUTO = "AUTO";
    private static final int MAX_DURATION_MINUTES = 12 * 60;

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
                            .orderMode(command.orderMode())
                            .isActive(command.isActive() != null ? command.isActive() : true)
                            .isFeatured(false)
                            .imageUrl(command.imageUrl())
                            .displayOrder(count.intValue())
                            .createdAt(Instant.now())
                            .build();

                    return serviceRepository.save(checked(service));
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
                    if (command.orderMode() != null)
                        existing.setOrderMode(command.orderMode());
                    existing.setUpdatedAt(Instant.now());

                    return serviceRepository.save(checked(existing));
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

    /** Un service part aussi dans le catalogue du moteur : un prix ou un nom absurde bloquerait tous les autres. */
    private static Service checked(Service service) {
        if (service.getName() == null || service.getName().isBlank() || service.getName().trim().length() > 255) {
            throw new ValidationException("Le nom du service est obligatoire, 255 caractères au plus.");
        }
        service.setName(service.getName().trim());

        // Passer d'une fourchette à un prix fixe ne doit pas laisser l'ancien maximum derrière soi
        if ("free".equals(service.getPriceType())) {
            service.setPriceMin(null);
            service.setPriceMax(null);
        } else if ("fixed".equals(service.getPriceType())) {
            service.setPriceMax(null);
        }
        if (service.getPriceMin() != null && service.getPriceMin().signum() < 0
                || service.getPriceMax() != null && service.getPriceMax().signum() < 0) {
            throw new ValidationException("Un prix ne peut pas être négatif.");
        }
        if (service.getPriceMin() != null && service.getPriceMax() != null
                && service.getPriceMax().compareTo(service.getPriceMin()) < 0) {
            throw new ValidationException("Le prix maximum doit être supérieur au prix minimum.");
        }

        Integer duration = service.getDurationMinutes();
        if (duration != null && duration == 0) {
            service.setDurationMinutes(null);
        } else if (duration != null && (duration < 0 || duration > MAX_DURATION_MINUTES)) {
            throw new ValidationException("La durée doit être comprise entre 1 minute et 12 heures.");
        }

        if (AUTO.equals(service.getOrderMode())) {
            service.setOrderMode(null);
        } else if (service.getOrderMode() != null && !ORDER_MODES.contains(service.getOrderMode())) {
            throw new ValidationException("Façon de commander inconnue : " + service.getOrderMode());
        }
        return service;
    }
}
