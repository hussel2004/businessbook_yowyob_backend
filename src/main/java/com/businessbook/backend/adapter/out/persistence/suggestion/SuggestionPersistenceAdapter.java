package com.businessbook.backend.adapter.out.persistence.suggestion;

import com.businessbook.backend.domain.suggestion.model.Suggestion;
import com.businessbook.backend.domain.suggestion.port.out.SuggestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing SuggestionRepository port.
 */
@Component
@RequiredArgsConstructor
public class SuggestionPersistenceAdapter implements SuggestionRepository {

    private final SuggestionR2dbcRepository suggestionR2dbcRepository;
    private final SuggestionMapper suggestionMapper;

    @Override
    public Mono<Suggestion> create(Suggestion suggestion) {
        SuggestionEntity entity = suggestionMapper.toEntity(suggestion);
        entity.setNew(true); // Force INSERT
        return suggestionR2dbcRepository.save(entity)
                .map(suggestionMapper::toDomain);
    }

    @Override
    public Mono<Suggestion> update(Suggestion suggestion) {
        SuggestionEntity entity = suggestionMapper.toEntity(suggestion);
        entity.setNew(false); // Force UPDATE
        return suggestionR2dbcRepository.save(entity)
                .map(suggestionMapper::toDomain);
    }

    @Override
    public Mono<Suggestion> findById(UUID id) {
        return suggestionR2dbcRepository.findById(id)
                .map(suggestionMapper::toDomain);
    }

    @Override
    public Flux<Suggestion> findByOrganizationId(UUID organizationId, String status, int offset, int limit) {
        return suggestionR2dbcRepository.findByOrganizationId(organizationId, status)
                .map(suggestionMapper::toDomain);
    }

    @Override
    public Mono<Long> countByOrganizationId(UUID organizationId, String status) {
        return suggestionR2dbcRepository.countByOrganizationId(organizationId, status);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return suggestionR2dbcRepository.deleteById(id);
    }
}
