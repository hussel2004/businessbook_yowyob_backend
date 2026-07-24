package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.AddressResponse;
import com.businessbook.backend.adapter.in.web.dto.AgencySearchResponse;
import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.organization.model.Agency;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.in.AgencyUseCase;
import com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Controller for searching agencies (branches) for map display.
 */
@RestController
@RequestMapping("/api/agencies")
@RequiredArgsConstructor
@Tag(name = "Agency Search", description = "Search agencies for map display")
public class AgencySearchController {

    private final AgencyUseCase agencyUseCase;
    private final GetOrganizationUseCase getOrganizationUseCase;

    @GetMapping("/search")
    @Operation(summary = "Search agencies", description = "Search agencies with location data for map display")
    public Flux<AgencySearchResponse> searchAgencies(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal lat,
            @RequestParam(required = false) BigDecimal lon,
            @RequestParam(required = false, defaultValue = "10.0") Double radius,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        // Get all organizations first, then fetch their agencies
        // In a production system, you'd have a dedicated searchAgencies method in the
        // use case
        return getOrganizationUseCase.getAll()
                .flatMap(org -> agencyUseCase.getAgenciesByOrganizationId(org.getId())
                        .map(agency -> toSearchResponse(agency, org)))
                .filter(response -> {
                    // Filter by city if specified
                    if (city != null && !city.isEmpty()) {
                        return response.city() != null &&
                                response.city().toLowerCase().contains(city.toLowerCase());
                    }
                    return true;
                })
                .filter(response -> {
                    // Filter by query if specified
                    if (q != null && !q.isEmpty()) {
                        String query = q.toLowerCase();
                        return (response.name() != null && response.name().toLowerCase().contains(query)) ||
                                (response.organizationName() != null
                                        && response.organizationName().toLowerCase().contains(query));
                    }
                    return true;
                })
                .skip((long) page * size)
                .take(size);
    }

    private AgencySearchResponse toSearchResponse(Agency agency, Organization org) {
        Address addr = agency.getAddress();

        return new AgencySearchResponse(
                agency.getId(),
                org.getId(),
                org.getShortName() != null ? org.getShortName() : org.getLongName(),
                org.getSlug(),
                agency.getName(),
                agency.getSlug(),
                agency.getAgencyType(),
                agency.getIsHeadquarters(),
                agency.getLogoUrl() != null ? agency.getLogoUrl() : org.getLogoUrl(),
                agency.getCoverImageUrl(),
                addr != null ? new AddressResponse(
                        addr.getId(),
                        addr.getAddressableType(),
                        addr.getAddressableId(),
                        addr.getAddressType(),
                        addr.getLabel(),
                        addr.getStreetLine1(),
                        addr.getStreetLine2(),
                        addr.getNeighborhood(),
                        addr.getCity(),
                        addr.getStateProvince(),
                        addr.getPostalCode(),
                        addr.getPoBox(),
                        addr.getCountryCode(),
                        addr.getLatitude(),
                        addr.getLongitude(),
                        addr.getLandmark(),
                        addr.getDirections(),
                        addr.getIsDefault(),
                        addr.getIsPublic(),
                        addr.getFormattedAddress()) : null,
                addr != null ? addr.getCity() : null,
                addr != null ? addr.getLatitude() : null,
                addr != null ? addr.getLongitude() : null,
                null, // categoryName - would need to fetch category
                null, // averageRating - would need to calculate
                0 // reviewCount - would need to calculate
        );
    }
}
