package com.businessbook.backend.adapter.out.persistence.verification;

import com.businessbook.backend.domain.verification.model.VerificationDocument;
import com.businessbook.backend.domain.verification.port.out.VerificationDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing VerificationDocumentRepository port.
 */
@Component
@RequiredArgsConstructor
public class VerificationDocumentPersistenceAdapter implements VerificationDocumentRepository {

    private final VerificationDocumentR2dbcRepository verificationDocumentR2dbcRepository;
    private final VerificationDocumentMapper verificationDocumentMapper;

    @Override
    public Mono<VerificationDocument> save(VerificationDocument document) {
        return verificationDocumentR2dbcRepository.save(verificationDocumentMapper.toEntity(document))
                .map(verificationDocumentMapper::toDomain);
    }

    @Override
    public Mono<VerificationDocument> findById(UUID id) {
        return verificationDocumentR2dbcRepository.findById(id)
                .map(verificationDocumentMapper::toDomain);
    }

    @Override
    public Flux<VerificationDocument> findByOrganizationId(UUID organizationId) {
        return verificationDocumentR2dbcRepository.findByOrganizationId(organizationId)
                .map(verificationDocumentMapper::toDomain);
    }

    @Override
    public Flux<VerificationDocument> findByStatus(String status, int offset, int limit) {
        return verificationDocumentR2dbcRepository.findByStatus(status, offset, limit)
                .map(verificationDocumentMapper::toDomain);
    }

    @Override
    public Mono<Long> countByStatus(String status) {
        return verificationDocumentR2dbcRepository.countByStatus(status);
    }

    @Override
    public Mono<Boolean> existsApprovedByOrganizationId(UUID organizationId) {
        return verificationDocumentR2dbcRepository.existsApprovedByOrganizationId(organizationId);
    }

    @Override
    public Mono<UUID> findOrganizationByFile(String fileUrl) {
        return verificationDocumentR2dbcRepository.findOrganizationByFile(fileUrl);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return verificationDocumentR2dbcRepository.deleteById(id);
    }
}
