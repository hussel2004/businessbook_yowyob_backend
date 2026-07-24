package com.businessbook.backend.domain.suggestion.service;

import com.businessbook.backend.domain.suggestion.model.Suggestion;
import com.businessbook.backend.domain.suggestion.port.in.SuggestionUseCase;
import com.businessbook.backend.domain.suggestion.port.out.SuggestionRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for Suggestion operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SuggestionService implements SuggestionUseCase {

    private final SuggestionRepository suggestionRepository;

    @Override
    public Mono<Suggestion> createSuggestion(Suggestion suggestion) {
        log.info("Creating suggestion for organization: {}", suggestion.getOrganizationId());
        suggestion.setId(UUID.randomUUID());
        suggestion.setCreatedAt(Instant.now());
        suggestion.setStatus(Suggestion.STATUS_NEW);
        if (suggestion.getCategory() == null || suggestion.getCategory().isBlank()) {
            suggestion.setCategory(Suggestion.CATEGORY_AUTRE);
        }
        return suggestionRepository.create(suggestion);
    }

    @Override
    public Flux<Suggestion> getSuggestionsByOrganization(UUID organizationId, String status, int page, int size) {
        int offset = page * size;
        return suggestionRepository.findByOrganizationId(organizationId, status, offset, size);
    }

    @Override
    public Mono<Long> countByOrganization(UUID organizationId, String status) {
        return suggestionRepository.countByOrganizationId(organizationId, status);
    }

    @Override
    public Mono<Suggestion> markAsRead(UUID id) {
        return suggestionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Suggestion not found: " + id)))
                .flatMap(suggestion -> {
                    suggestion.setStatus(Suggestion.STATUS_READ);
                    return suggestionRepository.update(suggestion);
                });
    }

    @Override
    public Mono<Suggestion> markAsNoted(UUID id) {
        return suggestionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Suggestion not found: " + id)))
                .flatMap(suggestion -> {
                    suggestion.setStatus(Suggestion.STATUS_NOTED);
                    return suggestionRepository.update(suggestion);
                });
    }

    @Override
    public Mono<Suggestion> markAsDone(UUID id) {
        return suggestionRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Suggestion not found: " + id)))
                .flatMap(suggestion -> {
                    suggestion.setStatus(Suggestion.STATUS_DONE);
                    return suggestionRepository.update(suggestion);
                });
    }

    @Override
    public Mono<Void> deleteSuggestion(UUID id) {
        return suggestionRepository.deleteById(id);
    }
}
