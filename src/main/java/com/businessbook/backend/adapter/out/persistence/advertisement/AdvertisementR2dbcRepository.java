package com.businessbook.backend.adapter.out.persistence.advertisement;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface AdvertisementR2dbcRepository extends R2dbcRepository<AdvertisementEntity, UUID> {

    /** Campagne en cours d'une entreprise visible. */
    String DIFFUSEE = " a.is_active = true AND (a.start_date IS NULL OR a.start_date <= NOW())"
            + " AND (a.end_date IS NULL OR a.end_date > NOW())"
            + " AND (a.organization_id IS NULL OR EXISTS (SELECT 1 FROM organization o WHERE o.id = a.organization_id"
            + " AND o.deleted_at IS NULL AND COALESCE(o.status, 'pending') <> 'suspended'))";

    @Query("SELECT * FROM advertisement WHERE organization_id = :organizationId ORDER BY created_at DESC")
    Flux<AdvertisementEntity> findByOrganizationId(UUID organizationId);

    Mono<AdvertisementEntity> findFirstByPaymentOrderId(UUID paymentOrderId);

    // Find active ads for a specific slot within date range
    @Query("SELECT a.* FROM advertisement a WHERE a.slot = :slot AND" + DIFFUSEE + " ORDER BY RANDOM()")
    Flux<AdvertisementEntity> findActiveAdsBySlot(String slot);

    @Query("SELECT a.* FROM advertisement a WHERE" + DIFFUSEE + " ORDER BY RANDOM() LIMIT 1")
    Mono<AdvertisementEntity> findRandomActiveAd();

    @Modifying
    @Query("UPDATE advertisement SET impressions = impressions + 1 WHERE id = :id")
    Mono<Integer> incrementImpressions(UUID id);

    @Modifying
    @Query("UPDATE advertisement SET clicks = clicks + 1 WHERE id = :id")
    Mono<Integer> incrementClicks(UUID id);
}
