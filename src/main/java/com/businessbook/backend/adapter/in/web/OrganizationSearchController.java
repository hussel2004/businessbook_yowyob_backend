package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.OrganizationResponse;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.in.SearchOrganizationsUseCase;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
@Tag(name = "Search", description = "Advanced search endpoints")
public class OrganizationSearchController {

        private final SearchOrganizationsUseCase searchUseCase;
        // Reusing OrganizationController's mapping logic would be ideal, but for now
        // duplicating or using a mapper bean.
        // For simplicity, I'll assume OrganizationController logic or simple mapping
        // here.
        // To avoid duplication, I'll rely on a simple mapping here or inject a shared
        // mapper if extracted.
        // Given the previous files, toResponse was private in OrganizationController.
        // I will duplicate `toResponse` logic for independence or keep it minimal.
        // Or I can add this method TO OrganizationController.
        // Decided: Create separate controller to keep code clean, but I'll need to copy
        // `toResponse` or make a simplified version.

        @GetMapping("/search")
        @Operation(summary = "Search organizations", description = "Search organizations by name, category, location, and proximity.")
        public Flux<OrganizationResponse> search(
                        @RequestParam(required = false) String q,
                        @RequestParam(required = false) String category,
                        @RequestParam(required = false) String city,
                        @RequestParam(required = false) BigDecimal lat,
                        @RequestParam(required = false) BigDecimal lon,
                        @RequestParam(required = false) BigDecimal lng,
                        @RequestParam(required = false, defaultValue = "10.0") Double radius,
                        @RequestParam(required = false) Boolean verified,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {

                BigDecimal longitude = lon != null ? lon : lng;

                SearchOrganizationCriteria criteria = SearchOrganizationCriteria.builder()
                                .query(q)
                                .categoryId(category)
                                .city(city)
                                .latitude(lat)
                                .longitude(longitude)
                                .radiusKm(radius)
                                .isVerified(verified)
                                .page(page)
                                .size(size)
                                .build();

                return searchUseCase.searchOrganizations(criteria)
                                .map(this::toResponse);
        }

        private OrganizationResponse toResponse(Organization org) {
                // Simplified mapping for search results
                return new OrganizationResponse(
                                org.getId(),
                                org.getOwnerId(),
                                org.getCode(),
                                org.getLongName(),
                                org.getShortName(),
                                org.getSlug(),
                                org.getTagline(),
                                org.getDescription(),
                                org.getLogoUrl(),
                                org.getLogoThumbnailUrl(),
                                org.getCoverImageUrl(),
                                org.getLegalForm(),
                                org.getRegistrationNumber(),
                                org.getTaxNumber(),
                                org.getYearFounded(),
                                org.getEmployeeCountRange(),
                                org.getAnnualRevenueRange(),
                                org.getCapital(),
                                org.getWebsiteUrl(),
                                org.getSpokenLanguages(),
                                org.getAcceptedPaymentMethods(),
                                org.getStatus(),
                                org.getIsVerified(),
                                org.getVerifiedAt(),
                                org.getIsFeatured(),
                                org.getFeaturedUntil(),
                                org.getKeywords(),
                                org.getCategoryIds() != null && !org.getCategoryIds().isEmpty()
                                                ? org.getCategoryIds().get(0)
                                                : null,
                                org.getProfileCompletionPct(),
                                org.getCreatedAt(),
                                org.getUpdatedAt(),
                                java.util.Collections.emptyList() // Contacts not needed for list view usually
                );
        }
}
