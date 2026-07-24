package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.OpeningHours;
import com.businessbook.backend.domain.organization.port.out.OpeningHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing the OpeningHoursRepository port.
 */
@Component
@RequiredArgsConstructor
public class OpeningHoursPersistenceAdapter implements OpeningHoursRepository {

    private final OpeningHoursR2dbcRepository repository;
    private final OpeningHoursMapper mapper;

    @Override
    public Mono<OpeningHours> findById(UUID id) {
        return repository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<OpeningHours> findByAgencyId(UUID agencyId) {
        return repository.findByAgencyId(agencyId)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<OpeningHours> findByAgencyIdAndDayOfWeek(UUID agencyId, Integer dayOfWeek) {
        return repository.findByAgencyIdAndDayOfWeek(agencyId, dayOfWeek)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<OpeningHours> save(OpeningHours openingHours) {
        OpeningHoursEntity entity = mapper.toEntity(openingHours);

        // If ID is null, this is definitively a new entity
        if (openingHours.getId() == null) {
            entity.setId(UUID.randomUUID());
            entity.setNewEntity(true);
            return repository.save(entity)
                    .map(mapper::toDomain);
        }

        // Check if entity exists to determine if this is an insert or update
        return repository.existsById(openingHours.getId())
                .flatMap(exists -> {
                    entity.setNewEntity(!exists);
                    return repository.save(entity);
                })
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Void> delete(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> deleteByAgencyId(UUID agencyId) {
        return repository.deleteByAgencyId(agencyId);
    }
}
