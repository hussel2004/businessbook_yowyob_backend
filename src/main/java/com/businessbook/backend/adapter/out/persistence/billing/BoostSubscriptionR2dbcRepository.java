package com.businessbook.backend.adapter.out.persistence.billing;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface BoostSubscriptionR2dbcRepository extends R2dbcRepository<BoostSubscriptionEntity, UUID> {

    /** Abonnement le plus récent d'une organisation, quel que soit son état. */
    @Query("SELECT * FROM boost_subscription WHERE organization_id = :organizationId "
            + "ORDER BY created_at DESC LIMIT 1")
    Mono<BoostSubscriptionEntity> findLatestByOrganizationId(UUID organizationId);

    /** Abonnement actif et non expiré, s'il existe. */
    @Query("SELECT * FROM boost_subscription WHERE organization_id = :organizationId "
            + "AND status = 'ACTIVE' AND (expires_at IS NULL OR expires_at > NOW()) "
            + "ORDER BY expires_at DESC LIMIT 1")
    Mono<BoostSubscriptionEntity> findActiveByOrganizationId(UUID organizationId);

    /** Organisations actuellement boostées — sert à prioriser les résultats de recherche. */
    @Query("SELECT * FROM boost_subscription WHERE status = 'ACTIVE' "
            + "AND (expires_at IS NULL OR expires_at > NOW())")
    Flux<BoostSubscriptionEntity> findAllActive();

    Mono<BoostSubscriptionEntity> findFirstByPaymentOrderId(UUID paymentOrderId);
}
