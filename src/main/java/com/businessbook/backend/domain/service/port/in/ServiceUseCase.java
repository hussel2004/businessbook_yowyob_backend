package com.businessbook.backend.domain.service.port.in;

import com.businessbook.backend.domain.service.model.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Use case interface for service operations.
 */
public interface ServiceUseCase {

        /**
         * Get all services for an organization.
         */
        Flux<Service> getServicesByOrganization(UUID organizationId);

        /**
         * Get all services for an agency.
         */
        Flux<Service> getServicesByAgency(UUID agencyId);

        /**
         * Get a service by ID.
         */
        Mono<Service> getServiceById(UUID id);

        /**
         * Create a new service for an organization.
         */
        Mono<Service> createService(UUID organizationId, CreateServiceCommand command);

        /**
         * Update a service.
         */
        Mono<Service> updateService(UUID serviceId, UpdateServiceCommand command);

        /**
         * Delete a service.
         */
        Mono<Void> deleteService(UUID serviceId);

        /**
         * Get featured services for an organization.
         */
        Flux<Service> getFeaturedServices(UUID organizationId);

        /**
         * Command for creating a service.
         */
        record CreateServiceCommand(
                        UUID agencyId,
                        UUID categoryId,
                        String name,
                        String description,
                        String priceType,
                        BigDecimal priceMin,
                        BigDecimal priceMax,
                        String currency,
                        String priceUnit,
                        Integer durationMinutes,
                        String imageUrl,
                        Boolean isActive,
                        String orderMode) {
        }

        /**
         * Command for updating a service. Null leaves a field unchanged; a duration of 0 or the order mode
         * "AUTO" clears it.
         */
        record UpdateServiceCommand(
                        UUID agencyId,
                        UUID categoryId,
                        String name,
                        String description,
                        String priceType,
                        BigDecimal priceMin,
                        BigDecimal priceMax,
                        String currency,
                        String priceUnit,
                        Integer durationMinutes,
                        Boolean isActive,
                        Boolean isFeatured,
                        String imageUrl,
                        Integer displayOrder,
                        String orderMode) {
        }
}
