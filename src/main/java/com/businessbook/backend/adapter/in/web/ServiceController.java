package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CreateServiceRequest;
import com.businessbook.backend.adapter.in.web.dto.ServiceResponse;
import com.businessbook.backend.adapter.in.web.dto.UpdateServiceRequest;
import com.businessbook.backend.application.activity.CatalogSync;
import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.in.ServiceUseCase;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Services", description = "Organization services management")
public class ServiceController {

        private final ServiceUseCase serviceUseCase;
        private final OrganizationAccess organizationAccess;
        private final CatalogSync catalog;

        // --- Organization Services ---

        @GetMapping("/organizations/{organizationId}/services")
        @Operation(summary = "List organization services")
        public Flux<ServiceResponse> getOrganizationServices(@PathVariable UUID organizationId) {
                // Un service désactivé reste modifiable par l'entreprise mais n'est plus proposé au public.
                return organizationAccess.peutGerer(organizationId)
                                .flatMapMany(gere -> serviceUseCase.getServicesByOrganization(organizationId)
                                                .filter(service -> gere || !Boolean.FALSE.equals(service.getIsActive())))
                                .map(this::toResponse);
        }

        @PostMapping("/organizations/{organizationId}/services")
        @PreAuthorize("isAuthenticated()") // Further checked by service ownership
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Create service", description = "Add a new service to an organization")
        public Mono<ServiceResponse> createService(
                        @PathVariable UUID organizationId,
                        @RequestBody CreateServiceRequest request) {
                var command = new ServiceUseCase.CreateServiceCommand(
                                request.agencyId(), request.categoryId(), request.name(), request.description(),
                                request.priceType(), request.priceMin(), request.priceMax(), request.currency(),
                                request.priceUnit(), request.durationMinutes(), request.imageUrl(), request.isActive(),
                                request.orderMode());
                return serviceUseCase.createService(organizationId, command)
                                .flatMap(service -> catalog.changed(organizationId).thenReturn(service))
                                .map(this::toResponse);
        }

        // --- Direct Service Access ---

        @GetMapping("/services/{id}")
        @Operation(summary = "Get service", description = "Get service details by ID")
        public Mono<ServiceResponse> getService(@PathVariable UUID id) {
                return serviceUseCase.getServiceById(id)
                                .map(this::toResponse);
        }

        @PutMapping("/services/{id}")
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Update service")
        public Mono<ServiceResponse> updateService(
                        @PathVariable UUID id,
                        @RequestBody UpdateServiceRequest request) {
                var command = new ServiceUseCase.UpdateServiceCommand(
                                request.agencyId(), request.categoryId(), request.name(), request.description(),
                                request.priceType(), request.priceMin(), request.priceMax(), request.currency(),
                                request.priceUnit(), request.durationMinutes(), request.isActive(),
                                request.isFeatured(), request.imageUrl(), request.displayOrder(), request.orderMode());
                return serviceUseCase.updateService(id, command)
                                .flatMap(service -> catalog.changed(service.getOrganizationId()).thenReturn(service))
                                .map(this::toResponse);
        }

        @DeleteMapping("/services/{id}")
        @PreAuthorize("isAuthenticated()")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete service")
        public Mono<Void> deleteService(@PathVariable UUID id) {
                return serviceUseCase.getServiceById(id)
                                .flatMap(service -> serviceUseCase.deleteService(id)
                                                .then(catalog.removed(service.getOrganizationId(), id)));
        }

        // --- Helper ---

        private ServiceResponse toResponse(Service service) {
                return new ServiceResponse(
                                service.getId(),
                                service.getOrganizationId(),
                                service.getAgencyId(),
                                service.getCategoryId(),
                                service.getName(),
                                service.getDescription(),
                                service.getPriceType(),
                                service.getPriceMin(),
                                service.getPriceMax(),
                                service.getCurrency(),
                                service.getPriceUnit(),
                                service.getDisplayPrice(),
                                service.getDurationMinutes(),
                                service.getIsActive(),
                                service.getIsFeatured(),
                                service.getImageUrl(),
                                service.getDisplayOrder(),
                                service.getOrderMode());
        }
}
