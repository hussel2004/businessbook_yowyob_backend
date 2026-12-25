package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.OrganizationSearchResponse;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.domain.search.port.in.SearchUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Tag(name = "Search", description = "Search organizations and services")
public class SearchController {

    private final SearchUseCase searchUseCase;
    private final OrganizationRepository organizationRepository;

    @GetMapping
    @Operation(summary = "Search organizations", description = "Full-text search with filters")
    public Flux<OrganizationSearchResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Float minRating,
            @RequestParam(value = "verified", required = false) Boolean verifiedOnly,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) java.util.List<String> keywords,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var query = new SearchUseCase.SearchQuery(q, name, city, category, minRating, verifiedOnly, featured, page, size,
                keywords);
        return searchUseCase.searchOrganizations(query)
                .map(OrganizationSearchResponse::from);
    }

    @GetMapping("/nearby")
    @Operation(summary = "Search nearby", description = "Geo-spatial search")
    public Flux<OrganizationSearchResponse> searchNearby(
            @RequestParam Double lat,
            @RequestParam Double lon,
            @RequestParam(defaultValue = "10.0") Double distanceKm) {
        return searchUseCase.searchNearby(lat, lon, distanceKm)
                .map(OrganizationSearchResponse::from);
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Get suggestions", description = "Autocomplete suggestions")
    public Flux<String> getSuggestions(@RequestParam String text) {
        return StringUtils.hasText(text) ? organizationRepository.suggestNames(text, 5) : Flux.empty();
    }

    @PostMapping("/reindex")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Reindex all organizations", description = "Admin endpoint to rebuild the search index from database")
    public Mono<ReindexResponse> reindexAll() {
        return searchUseCase.reindexAllOrganizations()
                .map(count -> new ReindexResponse(count, "Reindexing completed successfully"));
    }

    public record ReindexResponse(Long indexedCount, String message) {
    }
}
