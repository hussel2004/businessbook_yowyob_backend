package com.businessbook.backend.adapter.out.persistence.advertisement;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface AdvertisementR2dbcRepository extends R2dbcRepository<AdvertisementEntity, UUID> {

    Flux<AdvertisementEntity> findByOrganizationId(UUID organizationId);

    // Find active ads for a specific slot within date range
    @Query("SELECT * FROM advertisement WHERE slot = :slot AND is_active = true AND (start_date IS NULL OR start_date <= NOW()) AND (end_date IS NULL OR end_date > NOW()) ORDER BY RANDOM()")
    Flux<AdvertisementEntity> findActiveAdsBySlot(String slot);

    @Query("SELECT * FROM advertisement WHERE is_active = true AND (start_date IS NULL OR start_date <= NOW()) AND (end_date IS NULL OR end_date > NOW()) ORDER BY RANDOM() LIMIT 1")
    Mono<AdvertisementEntity> findRandomActiveAd();

    @Modifying
    @Query("UPDATE advertisement SET impressions = impressions + 1 WHERE id = :id")
    Mono<Integer> incrementImpressions(UUID id);

    @Modifying
    @Query("UPDATE advertisement SET clicks = clicks + 1 WHERE id = :id")
    Mono<Integer> incrementClicks(UUID id);
}
