package com.businessbook.backend.adapter.out.search;

import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import org.springframework.data.elasticsearch.repository.ReactiveElasticsearchRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

/**
 * Reactive Elasticsearch repository for Organization documents.
 */
@Repository
public interface OrganizationElasticsearchRepository
        extends ReactiveElasticsearchRepository<OrganizationDocument, String> {

    Flux<OrganizationDocument> findByLongNameContaining(String name);

    Flux<OrganizationDocument> findByCity(String city);

    // Custom complex queries will be handled via template in service or custom
    // methods if needed
}
