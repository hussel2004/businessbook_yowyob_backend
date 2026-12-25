package com.businessbook.backend.domain.verification.port.out;

import com.businessbook.backend.domain.verification.model.VerificationDocument;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for Verification Document persistence.
 */
public interface VerificationDocumentRepository {

    Mono<VerificationDocument> save(VerificationDocument document);

    Mono<VerificationDocument> findById(UUID id);

    Flux<VerificationDocument> findByOrganizationId(UUID organizationId);

    Flux<VerificationDocument> findByStatus(String status, int offset, int limit);

    Mono<Long> countByStatus(String status);

    Mono<Boolean> existsApprovedByOrganizationId(UUID organizationId);

    /** Entreprise dont ce fichier est une pièce de vérification ; vide pour tout autre fichier. */
    Mono<UUID> findOrganizationByFile(String fileUrl);

    Mono<Void> deleteById(UUID id);
}
