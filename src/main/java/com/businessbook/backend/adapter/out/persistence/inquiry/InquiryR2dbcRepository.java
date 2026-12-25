package com.businessbook.backend.adapter.out.persistence.inquiry;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Inquiry entities.
 */
@Repository
public interface InquiryR2dbcRepository extends R2dbcRepository<InquiryEntity, UUID> {

        @Query("SELECT * FROM inquiry WHERE organization_id = :organizationId " +
                        "AND (:status IS NULL OR status = :status) " +
                        "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
        Flux<InquiryEntity> findByOrganizationId(UUID organizationId, String status, int offset, int limit);

        @Query("SELECT * FROM inquiry WHERE sender_id = :senderId ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
        Flux<InquiryEntity> findBySenderId(UUID senderId, int offset, int limit);

        @Query("SELECT COUNT(*) FROM inquiry WHERE organization_id = :organizationId " +
                        "AND (:status IS NULL OR status = :status)")
        Mono<Long> countByOrganizationId(UUID organizationId, String status);
}
