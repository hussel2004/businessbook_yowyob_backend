package com.businessbook.backend.domain.organization.port.out;

import com.businessbook.backend.domain.organization.model.OpeningHours;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for opening hours persistence operations.
 */
public interface OpeningHoursRepository {

    Mono<OpeningHours> findById(UUID id);

    Flux<OpeningHours> findByAgencyId(UUID agencyId);

    Mono<OpeningHours> findByAgencyIdAndDayOfWeek(UUID agencyId, Integer dayOfWeek);

    Mono<OpeningHours> save(OpeningHours openingHours);

    Mono<Void> delete(UUID id);

    Mono<Void> deleteByAgencyId(UUID agencyId);

}
