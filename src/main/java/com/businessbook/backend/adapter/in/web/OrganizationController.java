package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.adapter.in.web.support.OrganizationPresenter;
import com.businessbook.backend.adapter.in.web.support.WebLinks;
import com.businessbook.backend.application.activity.ActivityService;
import com.businessbook.backend.application.team.TeamQueries;
import com.businessbook.backend.domain.category.service.CategoryService;
import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.organization.model.Agency;
import com.businessbook.backend.domain.organization.model.OpeningHours;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.service.OrganizationService;
import com.businessbook.backend.infrastructure.engine.EngineUnavailable;
import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import com.businessbook.backend.infrastructure.security.OrganizationAccess.Droit;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for organization endpoints.
 */
@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
@Tag(name = "Organizations", description = "Organization management endpoints")
@Slf4j
public class OrganizationController {

        private final OrganizationService organizationService;
        private final OrganizationPresenter presenter;
        private final OrganizationAccess organizationAccess;
        private final CategoryService categoryService;
        private final CurrentActor currentActor;
        private final TeamQueries teamQueries;
        private final ActivityService activityService;

        // ==================== Organization CRUD ====================

        /**
         * Create a new organization.
         * POST /api/organizations
         */
        @PostMapping
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Create organization", description = "Create a new organization")
        public Mono<OrganizationResponse> createOrganization(
                        @Valid @RequestBody CreateOrganizationRequest request) {

                return currentActor.require()
                                .flatMap(actor -> {
                                        // hasBusinessKernelRole() volontairement exclu : le kernel accorde
                                        // organizations:write à TOUT propriétaire de tenant dès l'inscription
                                        // (rôle OWNER auto-provisionné), donc ce n'est pas un signal fiable
                                        // pour distinguer un visiteur d'un business owner BusinessBook.
                                        if (!actor.isBusinessOwner()) {
                                                return Mono.<Organization>error(new ForbiddenException(
                                                                "Devenez business owner avant de créer une entreprise"));
                                        }
                                        Organization org = mapFromCreateRequest(request);
                                        return organizationService.createOrganization(actor.getId(), org);
                                })
                                .flatMap(createdOrg -> {
                                        // If categoryId is provided, set it for the organization
                                        if (request.categoryId() != null) {
                                                return categoryService
                                                                .setCategories(createdOrg.getId(),
                                                                                java.util.List.of(request.categoryId()),
                                                                                request.categoryId())
                                                                .collectList() // Ensure all items in Flux are saved
                                                                .doOnSuccess(list -> log.info(
                                                                                "Saved {} categories for org {}",
                                                                                list != null ? list.size() : 0,
                                                                                createdOrg.getId()))
                                                                .doOnError(e -> log.error(
                                                                                "Error saving categories for org {}: {}",
                                                                                createdOrg.getId(), e.getMessage()))
                                                                .map(list -> {
                                                                        // Update the organization object with the new
                                                                        // category
                                                                        createdOrg.setCategoryIds(java.util.List
                                                                                        .of(request.categoryId()));
                                                                        // We can also try to set the categories list
                                                                        // (slugs) if we had them,
                                                                        // but for now ID is critical for the response
                                                                        // mapping.
                                                                        return createdOrg;
                                                                });
                                        }
                                        return Mono.just(createdOrg);
                                })
                                .flatMap(presenter::present);
        }

        /**
         * Get organization by ID.
         * GET /api/organizations/{id}
         */
        @GetMapping("/{id}")
        @Operation(summary = "Get organization by ID", description = "Get an organization by its ID")
        public Mono<OrganizationResponse> getOrganizationById(@PathVariable UUID id) {
                return organizationService.getById(id)
                                .flatMap(this::masquerSiSuspendue)
                                .flatMap(presenter::present);
        }

        /**
         * Get organization by slug.
         * GET /api/organizations/slug/{slug}
         */
        @GetMapping("/slug/{slug}")
        @Operation(summary = "Get organization by slug", description = "Get an organization by its slug")
        public Mono<OrganizationResponse> getOrganizationBySlug(@PathVariable String slug) {
                return organizationService.getBySlug(slug)
                                .flatMap(this::masquerSiSuspendue)
                                .flatMap(presenter::present);
        }

        /**
         * Get similar organizations.
         * GET /api/organizations/{id}/similar
         */
        @GetMapping("/{id}/similar")
        @Operation(summary = "Get similar organizations", description = "Get a list of similar organizations based on keywords and content")
        public Flux<OrganizationResponse> getSimilarOrganizations(
                        @PathVariable UUID id,
                        @RequestParam(defaultValue = "3") int limit) {
                return presenter.present(organizationService.findSimilar(id, Math.min(Math.max(limit, 1), 12)));
        }

        /**
         * Entreprises que je possède, puis celles dont j'ai rejoint l'équipe.
         * GET /api/organizations/my
         */
        @GetMapping("/my")
        @Operation(summary = "Get my organizations", description = "Owned first, then those whose team I joined")
        public Flux<OrganizationResponse> getMyOrganizations() {
                return currentActor.require()
                                .flatMapMany(actor -> teamQueries.appartenances(actor.getId()))
                                .collectList()
                                .flatMapMany(mes -> presenter.present(Flux.fromIterable(mes)
                                                .concatMap(m -> organizationService.getById(m.organizationId())))
                                                .zipWithIterable(mes, (org, m) -> org.withViewerRole(m.role())));
        }

        /**
         * Update an organization.
         * PUT /api/organizations/{id}
         */
        @PutMapping("/{id}")
        @Operation(summary = "Update organization", description = "Update an existing organization")
        public Mono<OrganizationResponse> updateOrganization(
                        @PathVariable UUID id,
                        @Valid @RequestBody UpdateOrganizationRequest request) {

                return currentActor.require()
                                .flatMap(actor -> {
                                        Organization update = mapFromUpdateRequest(request);
                                        return organizationService.updateOrganization(id, actor.getId(), update);
                                })
                                .flatMap(updatedOrg -> {
                                        // If categoryId is provided, update the category
                                        if (request.categoryId() != null) {
                                                return categoryService
                                                                .setCategories(updatedOrg.getId(),
                                                                                java.util.List.of(request.categoryId()),
                                                                                request.categoryId())
                                                                .collectList()
                                                                .doOnSuccess(list -> log.info(
                                                                                "Updated categories for org {}: {} categories saved",
                                                                                updatedOrg.getId(),
                                                                                list != null ? list.size() : 0))
                                                                .doOnError(e -> log.error(
                                                                                "Error updating categories for org {}: {}",
                                                                                updatedOrg.getId(), e.getMessage()))
                                                                .map(list -> {
                                                                        updatedOrg.setCategoryIds(java.util.List
                                                                                        .of(request.categoryId()));
                                                                        return updatedOrg;
                                                                });
                                        }
                                        return Mono.just(updatedOrg);
                                })
                                .flatMap(presenter::present);
        }

        /**
         * Delete an organization (soft delete).
         * DELETE /api/organizations/{id}
         */
        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete organization", description = "Soft delete an organization. Refused while customers are waiting.")
        public Mono<Void> deleteOrganization(
                        @PathVariable UUID id) {

                return organizationAccess.exiger(id, Droit.PROPRIETAIRE)
                                // Ses commandes en ligne s'arrêtent avec elle, même si le moteur ne répond pas
                                .then(activityService.close(id).onErrorResume(EngineUnavailable.class, e -> Mono.empty()))
                                .then(currentActor.require())
                                .flatMap(actor -> organizationService.deleteOrganization(id, actor.getId()))
                                .then(categoryService.syncCategoryCounts());
        }

        /**
         * Set primary category for an organization.
         * PUT /api/organizations/{id}/category
         */
        @PutMapping("/{id}/category")
        @Operation(summary = "Set organization category", description = "Set the primary category for an organization")
        public Mono<Void> setOrganizationCategory(
                        @PathVariable UUID id,
                        @RequestBody SetCategoryRequest request) {

                return currentActor.require()
                                .flatMap(actor -> organizationService.getById(id))
                                .flatMap(org -> categoryService
                                                .setCategories(id, java.util.List.of(request.categoryId()),
                                                                request.categoryId())
                                                .then());
        }

        // ==================== Agency CRUD ====================

        /**
         * Get agencies for an organization.
         * GET /api/organizations/{id}/agencies
         */
        @GetMapping("/{id}/agencies")
        @Operation(summary = "Get agencies", description = "Get all agencies for an organization")
        public Flux<AgencyResponse> getAgencies(@PathVariable UUID id) {
                return organizationService.getAgenciesByOrganizationId(id)
                                .map(this::toAgencyResponse);
        }

        /**
         * Create a new agency for an organization.
         * POST /api/organizations/{id}/agencies
         */
        @PostMapping("/{id}/agencies")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Create agency", description = "Create a new agency for an organization")
        public Mono<AgencyResponse> createAgency(
                        @PathVariable UUID id,
                        @Valid @RequestBody CreateAgencyRequest request) {

                return currentActor.require()
                                .flatMap(actor -> {
                                        Agency agency = mapFromCreateAgencyRequest(request);
                                        return organizationService.createAgency(id, actor.getId(), agency);
                                })
                                .map(this::toAgencyResponse);
        }

        /**
         * Get an agency by ID.
         * GET /api/agencies/{agencyId}
         */
        @GetMapping("/agencies/{agencyId}")
        @Operation(summary = "Get agency", description = "Get an agency by its ID")
        public Mono<AgencyResponse> getAgency(@PathVariable UUID agencyId) {
                return organizationService.getAgencyById(agencyId)
                                .map(this::toAgencyResponse);
        }

        /**
         * Update an agency.
         * PUT /api/agencies/{agencyId}
         */
        @PutMapping("/agencies/{agencyId}")
        @Operation(summary = "Update agency", description = "Update an existing agency")
        public Mono<AgencyResponse> updateAgency(
                        @PathVariable UUID agencyId,
                        @Valid @RequestBody UpdateAgencyRequest request) {

                return currentActor.require()
                                .flatMap(actor -> {
                                        Agency update = mapFromUpdateAgencyRequest(request);
                                        return organizationService.updateAgency(agencyId, actor.getId(), update);
                                })
                                .map(this::toAgencyResponse);
        }

        /**
         * Delete an agency.
         * DELETE /api/agencies/{agencyId}
         */
        @DeleteMapping("/agencies/{agencyId}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete agency", description = "Soft delete an agency")
        public Mono<Void> deleteAgency(
                        @PathVariable UUID agencyId) {

                return currentActor.require()
                                .flatMap(actor -> organizationService.deleteAgency(agencyId, actor.getId()));
        }

        // ==================== Opening Hours ====================

        /**
         * Get opening hours for an agency.
         * GET /api/agencies/{agencyId}/hours
         */
        @GetMapping("/agencies/{agencyId}/hours")
        @Operation(summary = "Get opening hours", description = "Get all opening hours for an agency")
        public Flux<OpeningHoursResponse> getOpeningHours(@PathVariable UUID agencyId) {
                return organizationService.getOpeningHours(agencyId)
                                .map(this::toOpeningHoursResponse);
        }

        /**
         * Set opening hours for an agency (replaces all existing).
         * PUT /api/agencies/{agencyId}/hours
         */
        @PutMapping("/agencies/{agencyId}/hours")
        @Operation(summary = "Set opening hours", description = "Set all opening hours for an agency (replaces existing)")
        public Flux<OpeningHoursResponse> setOpeningHours(
                        @PathVariable UUID agencyId,
                        @Valid @RequestBody List<OpeningHoursRequest> requests) {

                return currentActor.require()
                                .flatMapMany(actor -> {
                                        List<OpeningHours> hours = requests.stream()
                                                        .map(this::mapFromOpeningHoursRequest)
                                                        .toList();
                                        return organizationService.setOpeningHours(agencyId, actor.getId(), hours);
                                })
                                .map(this::toOpeningHoursResponse);
        }

        // ==================== Helper Methods ====================

        /** Une entreprise suspendue n'existe plus pour le public ; son équipe et l'administration la voient encore. */
        private Mono<Organization> masquerSiSuspendue(Organization org) {
                if (!"suspended".equals(org.getStatus())) {
                        return Mono.just(org);
                }
                return organizationAccess.peutGerer(org.getId())
                                .filter(Boolean::booleanValue)
                                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + org.getSlug())))
                                .thenReturn(org);
        }

        private Organization mapFromCreateRequest(CreateOrganizationRequest request) {
                // Address is no longer handled at Organization level, only at Branch level
                List<ContactInfo> contacts = request.contacts() != null
                                ? request.contacts().stream().map(this::mapContact).toList()
                                : null;

                return Organization.builder()
                                .longName(request.longName())
                                .shortName(request.shortName())
                                .tagline(request.tagline())
                                .description(request.description())
                                .logoUrl(request.logoUrl())
                                .logoThumbnailUrl(request.logoThumbnailUrl())
                                .coverImageUrl(request.coverImageUrl())
                                .legalForm(request.legalForm())
                                .registrationNumber(request.registrationNumber())
                                .taxNumber(request.taxNumber())
                                .yearFounded(request.yearFounded())
                                .employeeCountRange(request.employeeCountRange())
                                .annualRevenueRange(request.annualRevenueRange())
                                .capital(request.capital())
                                .websiteUrl(WebLinks.site(request.websiteUrl()))
                                .spokenLanguages(request.spokenLanguages())
                                .acceptedPaymentMethods(request.acceptedPaymentMethods())
                                .keywords(request.keywords())
                                .keywords(request.keywords())
                                .contacts(contacts)
                                .build();
        }

        private Organization mapFromUpdateRequest(UpdateOrganizationRequest request) {
                // Address is no longer handled at Organization level
                List<ContactInfo> contacts = request.contacts() != null
                                ? request.contacts().stream().map(this::mapContact).toList()
                                : null;

                return Organization.builder()
                                .longName(request.longName())
                                .shortName(request.shortName())
                                .tagline(request.tagline())
                                .description(request.description())
                                .logoUrl(request.logoUrl())
                                .logoThumbnailUrl(request.logoThumbnailUrl())
                                .coverImageUrl(request.coverImageUrl())
                                .legalForm(request.legalForm())
                                .registrationNumber(request.registrationNumber())
                                .taxNumber(request.taxNumber())
                                .yearFounded(request.yearFounded())
                                .employeeCountRange(request.employeeCountRange())
                                .annualRevenueRange(request.annualRevenueRange())
                                .capital(request.capital())
                                .websiteUrl(WebLinks.site(request.websiteUrl()))
                                .spokenLanguages(request.spokenLanguages())
                                .acceptedPaymentMethods(request.acceptedPaymentMethods())
                                .keywords(request.keywords())
                                .keywords(request.keywords())
                                .contacts(contacts)
                                .build();
        }

        private Agency mapFromCreateAgencyRequest(CreateAgencyRequest request) {
                Address address = request.address() != null ? mapAddress(request.address()) : null;
                List<ContactInfo> contacts = request.contacts() != null
                                ? request.contacts().stream().map(this::mapContact).toList()
                                : null;

                return Agency.builder()
                                .name(request.name())
                                .description(request.description())
                                .agencyType(request.agencyType() != null ? request.agencyType() : "office")
                                .isHeadquarters(request.isHeadquarters() != null ? request.isHeadquarters() : false)
                                .logoUrl(request.logoUrl())
                                .coverImageUrl(request.coverImageUrl())
                                .address(address)
                                .contacts(contacts)
                                .build();
        }

        private Agency mapFromUpdateAgencyRequest(UpdateAgencyRequest request) {
                Address address = request.address() != null ? mapAddress(request.address()) : null;
                List<ContactInfo> contacts = request.contacts() != null
                                ? request.contacts().stream().map(this::mapContact).toList()
                                : null;

                return Agency.builder()
                                .name(request.name())
                                .description(request.description())
                                .agencyType(request.agencyType())
                                .isHeadquarters(request.isHeadquarters())
                                .logoUrl(request.logoUrl())
                                .coverImageUrl(request.coverImageUrl())
                                .isActive(request.isActive())
                                .isPublic(request.isPublic())
                                .address(address)
                                .contacts(contacts)
                                .build();
        }

        private AgencyResponse toAgencyResponse(Agency agency) {
                java.util.List<OpeningHoursResponse> hours = agency.getOpeningHours() != null
                                ? agency.getOpeningHours().stream().map(this::toOpeningHoursResponse).toList()
                                : java.util.Collections.emptyList();

                AddressResponse addressResponse = agency.getAddress() != null ? toAddressResponse(agency.getAddress())
                                : null;
                List<ContactInfoResponse> contactResponses = agency.getContacts() != null
                                ? agency.getContacts().stream().map(this::toContactResponse).toList()
                                : java.util.Collections.emptyList();

                return new AgencyResponse(
                                agency.getId(),
                                agency.getOrganizationId(),
                                agency.getName(),
                                agency.getSlug(),
                                agency.getDescription(),
                                agency.getAgencyType(),
                                agency.getIsHeadquarters(),
                                agency.getLogoUrl(),
                                agency.getCoverImageUrl(),
                                agency.getIsActive(),
                                agency.getIsPublic(),
                                agency.getCreatedAt(),
                                agency.getUpdatedAt(),
                                addressResponse,
                                contactResponses,
                                hours);
        }

        private OpeningHours mapFromOpeningHoursRequest(OpeningHoursRequest request) {
                return OpeningHours.builder()
                                .dayOfWeek(request.dayOfWeek())
                                .opensAt(request.opensAt())
                                .closesAt(request.closesAt())
                                .isClosed(request.isClosed())
                                .is24h(request.is24h())
                                .opensAt2(request.opensAt2())
                                .closesAt2(request.closesAt2())
                                .notes(request.notes())
                                .build();
        }

        private OpeningHoursResponse toOpeningHoursResponse(OpeningHours hours) {
                return new OpeningHoursResponse(
                                hours.getId(),
                                hours.getAgencyId(),
                                hours.getDayOfWeek(),
                                hours.getOpensAt(),
                                hours.getClosesAt(),
                                hours.getIsClosed(),
                                hours.getIs24h(),
                                hours.getOpensAt2(),
                                hours.getClosesAt2(),
                                hours.getNotes());
        }

        // Helpers for Address and Contact mapping

        // Helpers for Address and Contact mapping
        private Address mapAddress(CreateAddressRequest req) {
                return Address.builder()
                                .addressType(req.addressType())
                                .label(req.label())
                                .streetLine1(req.streetLine1())
                                .streetLine2(req.streetLine2())
                                .neighborhood(req.neighborhood())
                                .city(req.city())
                                .stateProvince(req.stateProvince())
                                .postalCode(req.postalCode())
                                .poBox(req.poBox())
                                .countryCode(req.countryCode())
                                .latitude(req.latitude())
                                .longitude(req.longitude())
                                .landmark(req.landmark())
                                .directions(req.directions())
                                .isDefault(req.isDefault())
                                .isPublic(req.isPublic())
                                .build();
        }

        private Address mapAddress(UpdateAddressRequest req) {
                return Address.builder()
                                .addressType(req.addressType())
                                .label(req.label())
                                .streetLine1(req.streetLine1())
                                .streetLine2(req.streetLine2())
                                .neighborhood(req.neighborhood())
                                .city(req.city())
                                .stateProvince(req.stateProvince())
                                .postalCode(req.postalCode())
                                .poBox(req.poBox())
                                .countryCode(req.countryCode())
                                .latitude(req.latitude())
                                .longitude(req.longitude())
                                .landmark(req.landmark())
                                .directions(req.directions())
                                .isDefault(req.isDefault())
                                .isPublic(req.isPublic())
                                .build();
        }

        private ContactInfo mapContact(CreateContactInfoRequest req) {
                return ContactInfo.builder()
                                .contactType(req.contactType())
                                .label(req.label())
                                .value(req.value())
                                .isPrimary(req.isPrimary())
                                .isPublic(req.isPublic())
                                .build();
        }

        private ContactInfo mapContact(UpdateContactInfoRequest req) {
                return ContactInfo.builder()
                                .contactType(req.contactType())
                                .label(req.label())
                                .value(req.value())
                                .isPrimary(req.isPrimary())
                                .isPublic(req.isPublic())
                                .displayOrder(req.displayOrder())
                                .build();
        }

        private AddressResponse toAddressResponse(Address address) {
                return new AddressResponse(
                                address.getId(),
                                address.getAddressableType(),
                                address.getAddressableId(),
                                address.getAddressType(),
                                address.getLabel(),
                                address.getStreetLine1(),
                                address.getStreetLine2(),
                                address.getNeighborhood(),
                                address.getCity(),
                                address.getStateProvince(),
                                address.getPostalCode(),
                                address.getPoBox(),
                                address.getCountryCode(),
                                address.getLatitude(),
                                address.getLongitude(),
                                address.getLandmark(),
                                address.getDirections(),
                                address.getIsDefault(),
                                address.getIsPublic(),
                                address.getFormattedAddress());
        }

        private ContactInfoResponse toContactResponse(ContactInfo contact) {
                return new ContactInfoResponse(
                                contact.getId(),
                                contact.getContactableType(),
                                contact.getContactableId(),
                                contact.getContactType(),
                                contact.getLabel(),
                                contact.getValue(),
                                contact.getIsPrimary(),
                                contact.getIsPublic(),
                                contact.getIsVerified(),
                                contact.getDisplayOrder());
        }
}
