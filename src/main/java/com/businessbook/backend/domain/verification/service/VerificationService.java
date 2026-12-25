package com.businessbook.backend.domain.verification.service;

import com.businessbook.backend.domain.verification.model.VerificationDocument;
import com.businessbook.backend.domain.verification.port.in.VerificationUseCase;
import com.businessbook.backend.domain.verification.port.out.VerificationDocumentRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for Verification Document operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationService implements VerificationUseCase {

    private final VerificationDocumentRepository verificationDocumentRepository;

    @Override
    public Mono<VerificationDocument> submitDocument(VerificationDocument document) {
        log.info("Submitting verification document for organization: {}", document.getOrganizationId());
        document.setId(UUID.randomUUID());
        document.setCreatedAt(Instant.now());
        document.setStatus(VerificationDocument.STATUS_PENDING);
        return verificationDocumentRepository.save(document);
    }

    @Override
    public Mono<VerificationDocument> getDocumentById(UUID id) {
        return verificationDocumentRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Verification document not found: " + id)));
    }

    @Override
    public Flux<VerificationDocument> getDocumentsByOrganization(UUID organizationId) {
        return verificationDocumentRepository.findByOrganizationId(organizationId);
    }

    @Override
    public Mono<VerificationDocument> approveDocument(UUID id, String notes) {
        return verificationDocumentRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Verification document not found: " + id)))
                .flatMap(doc -> {
                    doc.setStatus(VerificationDocument.STATUS_APPROVED);
                    doc.setNotes(notes);
                    doc.setUpdatedAt(Instant.now());
                    return verificationDocumentRepository.save(doc);
                });
    }

    @Override
    public Mono<VerificationDocument> rejectDocument(UUID id, String reason) {
        return verificationDocumentRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Verification document not found: " + id)))
                .flatMap(doc -> {
                    doc.setStatus(VerificationDocument.STATUS_REJECTED);
                    doc.setNotes(reason);
                    doc.setUpdatedAt(Instant.now());
                    return verificationDocumentRepository.save(doc);
                });
    }

    @Override
    public Flux<VerificationDocument> getPendingDocuments(int page, int size) {
        int offset = page * size;
        return verificationDocumentRepository.findByStatus(VerificationDocument.STATUS_PENDING, offset, size);
    }

    @Override
    public Mono<Long> countPendingDocuments() {
        return verificationDocumentRepository.countByStatus(VerificationDocument.STATUS_PENDING);
    }

    @Override
    public Mono<Void> deleteDocument(UUID id) {
        return verificationDocumentRepository.deleteById(id);
    }

    @Override
    public Mono<Boolean> isOrganizationVerified(UUID organizationId) {
        return verificationDocumentRepository.existsApprovedByOrganizationId(organizationId);
    }

    @Override
    public Flux<VerificationDocument> getDocuments(String status, int page, int size) {
        return verificationDocumentRepository.findByStatus(status, page * size, size);
    }

    @Override
    public Mono<Long> countDocuments(String status) {
        return verificationDocumentRepository.countByStatus(status);
    }
}
