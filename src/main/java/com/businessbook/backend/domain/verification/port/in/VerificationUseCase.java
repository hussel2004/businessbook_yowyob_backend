package com.businessbook.backend.domain.verification.port.in;

import com.businessbook.backend.domain.verification.model.VerificationDocument;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for Verification Document operations.
 */
public interface VerificationUseCase {

    Mono<VerificationDocument> submitDocument(VerificationDocument document);

    Mono<VerificationDocument> getDocumentById(UUID id);

    Flux<VerificationDocument> getDocumentsByOrganization(UUID organizationId);

    Mono<VerificationDocument> approveDocument(UUID id, String notes);

    Mono<VerificationDocument> rejectDocument(UUID id, String reason);

    Flux<VerificationDocument> getPendingDocuments(int page, int size);

    Mono<Long> countPendingDocuments();

    /** @param status pending, approved ou rejected ; vide = tous */
    Flux<VerificationDocument> getDocuments(String status, int page, int size);

    Mono<Long> countDocuments(String status);

    Mono<Void> deleteDocument(UUID id);

    /**
     * Check if an organization is verified (has at least one approved document).
     */
    Mono<Boolean> isOrganizationVerified(UUID organizationId);
}
