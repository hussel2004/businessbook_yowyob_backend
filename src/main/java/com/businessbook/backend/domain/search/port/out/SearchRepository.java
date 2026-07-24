package com.businessbook.backend.domain.search.port.out;

import reactor.core.publisher.Mono;
import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;

/**
 * Port for indexing operations.
 * Using OrganizationDocument directly here facilitates separation,
 * usually we'd pass a Domain model and map it, but for Search specifically,
 * the Document IS the model we care about.
 * Alternatively, we can pass Organization domain model and let adapter map it.
 */
public interface SearchRepository {
    Mono<Void> indexOrganization(OrganizationDocument document);

    Mono<Void> deleteOrganization(String id);
}
