package com.businessbook.backend.adapter.out.search;

import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import com.businessbook.backend.domain.search.port.out.SearchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "elasticsearch.enabled", havingValue = "true", matchIfMissing = false)
public class SearchPersistenceAdapter implements SearchRepository {

    private final OrganizationElasticsearchRepository repository;

    @Override
    public Mono<Void> indexOrganization(OrganizationDocument document) {
        return repository.save(document).then();
    }

    @Override
    public Mono<Void> deleteOrganization(String id) {
        return repository.deleteById(id);
    }
}
