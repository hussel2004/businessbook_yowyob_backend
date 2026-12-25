package com.businessbook.backend.adapter.out.persistence.verification;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for VerificationDocument entities.
 */
@Repository
public interface VerificationDocumentR2dbcRepository extends R2dbcRepository<VerificationDocumentEntity, UUID> {

    Flux<VerificationDocumentEntity> findByOrganizationId(UUID organizationId);

    @Query("SELECT * FROM verification_document WHERE (:status = '' OR status = :status) " +
            "ORDER BY (status = 'pending') DESC, created_at LIMIT :limit OFFSET :offset")
    Flux<VerificationDocumentEntity> findByStatus(String status, int offset, int limit);

    @Query("SELECT COUNT(*) FROM verification_document WHERE (:status = '' OR status = :status)")
    Mono<Long> countByStatus(String status);

    @Query("SELECT EXISTS(SELECT 1 FROM verification_document WHERE organization_id = :organizationId AND status = 'approved')")
    Mono<Boolean> existsApprovedByOrganizationId(UUID organizationId);

    // L'adresse enregistrée peut être complète (https://…) ou réduite au chemin
    @Query("SELECT organization_id FROM verification_document WHERE file_url LIKE '%' || :fileUrl LIMIT 1")
    Mono<UUID> findOrganizationByFile(String fileUrl);
}
