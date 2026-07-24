package com.businessbook.backend.domain.suggestion.port.in;

import com.businessbook.backend.domain.suggestion.model.Suggestion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Input port defining suggestion use cases.
 */
public interface SuggestionUseCase {

    Mono<Suggestion> createSuggestion(Suggestion suggestion);

    Flux<Suggestion> getSuggestionsByOrganization(UUID organizationId, String status, int page, int size);

    Mono<Long> countByOrganization(UUID organizationId, String status);

    Mono<Suggestion> markAsRead(UUID id);

    Mono<Suggestion> markAsNoted(UUID id);

    Mono<Suggestion> markAsDone(UUID id);

    Mono<Void> deleteSuggestion(UUID id);
}
