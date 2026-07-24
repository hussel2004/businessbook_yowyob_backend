package com.businessbook.backend.domain.search.port.in;

import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import reactor.core.publisher.Flux;

public interface SearchUseCase {

    /**
     * Search organizations with filters.
     */
    Flux<OrganizationDocument> searchOrganizations(SearchQuery query);

    /**
     * Search nearby organizations.
     */
    Flux<OrganizationDocument> searchNearby(Double lat, Double lon, Double distanceKm);

    /**
     * Auto-complete suggestions.
     */
    Flux<String> getSuggestions(String text);

    /**
     * Reindex all organizations from the database.
     */
    reactor.core.publisher.Mono<Long> reindexAllOrganizations();

    record SearchQuery(
            String text,
            String name,
            String city,
            String category,
            Float minRating,
            Boolean verifiedOnly,
            Boolean featured,
            int page,
            int size,
            java.util.List<String> keywords) {
    }

    /**
     * Find similar organizations based on keywords and content.
     */
    Flux<OrganizationDocument> findSimilarOrganizations(java.util.UUID organizationId, int limit);
}
