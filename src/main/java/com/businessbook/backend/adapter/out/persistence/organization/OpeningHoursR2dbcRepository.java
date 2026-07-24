package com.businessbook.backend.adapter.out.persistence.organization;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for opening hours persistence.
 */
@Repository
public interface OpeningHoursR2dbcRepository extends ReactiveCrudRepository<OpeningHoursEntity, UUID> {

    Flux<OpeningHoursEntity> findByAgencyId(UUID agencyId);

    Mono<OpeningHoursEntity> findByAgencyIdAndDayOfWeek(UUID agencyId, Integer dayOfWeek);

    @Modifying
    @Query("DELETE FROM opening_hours WHERE agency_id = :agencyId")
    Mono<Void> deleteByAgencyId(UUID agencyId);
}
