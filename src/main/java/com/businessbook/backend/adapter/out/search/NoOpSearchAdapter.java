package com.businessbook.backend.adapter.out.search;

import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import com.businessbook.backend.domain.search.port.out.SearchRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * No-op implementation of SearchRepository when Elasticsearch is disabled.
 * Used for development without Elasticsearch running.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "elasticsearch.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpSearchAdapter implements SearchRepository {

    @Override
    public Mono<Void> indexOrganization(OrganizationDocument document) {
        log.debug("No-op: indexOrganization called for {} (Elasticsearch disabled)", document.getId());
        return Mono.empty();
    }

    @Override
    public Mono<Void> deleteOrganization(String id) {
        log.debug("No-op: deleteOrganization called for {} (Elasticsearch disabled)", id);
        return Mono.empty();
    }
}
