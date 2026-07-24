package com.businessbook.backend.domain.suggestion.port.out;

import com.businessbook.backend.domain.suggestion.model.Suggestion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Output port defining the suggestion persistence contract.
 */
public interface SuggestionRepository {

    Mono<Suggestion> create(Suggestion suggestion);

    Mono<Suggestion> update(Suggestion suggestion);

    Mono<Suggestion> findById(UUID id);

    Flux<Suggestion> findByOrganizationId(UUID organizationId, String status, int offset, int limit);

    Mono<Long> countByOrganizationId(UUID organizationId, String status);

    Mono<Void> deleteById(UUID id);
}
