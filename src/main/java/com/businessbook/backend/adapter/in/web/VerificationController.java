package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.dto.SubmitVerificationRequest;
import com.businessbook.backend.adapter.in.web.dto.VerificationDocumentResponse;
import com.businessbook.backend.domain.verification.model.VerificationDocument;
import com.businessbook.backend.domain.verification.port.in.VerificationUseCase;
import com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase;

import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Verification operations.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Verification", description = "Verification document operations")
public class VerificationController {

    private final VerificationUseCase verificationUseCase;
    private final GetOrganizationUseCase getOrganizationUseCase;

    @PostMapping("/organizations/{organizationId}/verification")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a verification document")
    public Mono<VerificationDocumentResponse> submitDocument(
            @PathVariable UUID organizationId,
            @Valid @RequestBody SubmitVerificationRequest request) {
        return SecurityContextUtils.getActorId()
                .flatMap(actorId -> {
                    VerificationDocument document = VerificationDocument.builder()
                            .organizationId(organizationId)
                            .documentType(request.getDocumentType())
                            .documentNumber(request.getDocumentNumber())
                            .fileUrl(request.getFileUrl())
                            .fileName(request.getFileName())
                            .issueDate(request.getIssueDate())
                            .expiryDate(request.getExpiryDate())
                            .issuingAuthority(request.getIssuingAuthority())
                            .uploadedBy(actorId)
                            .build();
                    return verificationUseCase.submitDocument(document);
                })
                .map(this::toResponse);
    }

    @GetMapping("/organizations/{organizationId}/verification")
    @Operation(summary = "Get verification documents for an organization")
    public Flux<VerificationDocumentResponse> getDocumentsByOrganization(
            @PathVariable UUID organizationId) {
        return verificationUseCase.getDocumentsByOrganization(organizationId)
                .map(this::toResponse);
    }

    @GetMapping("/organizations/{organizationId}/verified")
    @Operation(summary = "Check if organization is verified")
    public Mono<Boolean> isOrganizationVerified(@PathVariable UUID organizationId) {
        return verificationUseCase.isOrganizationVerified(organizationId);
    }

    @GetMapping("/verification/{id}")
    @Operation(summary = "Get a verification document by ID")
    public Mono<VerificationDocumentResponse> getDocumentById(@PathVariable UUID id) {
        return verificationUseCase.getDocumentById(id)
                .map(this::toResponse);
    }

    @DeleteMapping("/verification/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a verification document")
    public Mono<Void> deleteDocument(@PathVariable UUID id) {
        return verificationUseCase.deleteDocument(id);
    }

    // Admin endpoints

    @GetMapping("/admin/verifications")
    @Operation(summary = "List pending verification documents (Admin)")
    public Mono<PageResponse<VerificationDocumentResponse>> getPendingDocuments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return verificationUseCase.getPendingDocuments(page, size)
                .flatMap(doc -> {
                    // Enrich with Organization Name
                    // This is N+1 but for admin panel MVP it's seemingly unavoidable without join
                    // query in Repo
                    // Ideally UseCase returns enriched model.
                    // I'll leave name empty for now if not easy inject GetOrganizationUseCase here
                    // without constructor limits?
                    // No I can add it.
                    // But wait, constructing PageResponse requires total count.
                    return toResponseEnriched(doc);
                })
                .collectList()
                .zipWith(verificationUseCase.countPendingDocuments())
                .map(tuple -> {
                    List<VerificationDocumentResponse> content = tuple.getT1();
                    long total = tuple.getT2();
                    return new PageResponse<>(content, page, size, total, (int) Math.ceil((double) total / size));
                });
    }

    private Mono<VerificationDocumentResponse> toResponseEnriched(VerificationDocument doc) {
        return getOrganizationUseCase.getById(doc.getOrganizationId())
                .map(org -> {
                    VerificationDocumentResponse response = toResponse(doc);
                    response.setOrganizationName(org.getLongName());
                    response.setOrganizationSlug(org.getSlug());
                    return response;
                })
                .defaultIfEmpty(toResponse(doc));
    }

    @GetMapping("/admin/verifications/count")
    @Operation(summary = "Count pending verification documents (Admin)")
    public Mono<Long> countPendingDocuments() {
        return verificationUseCase.countPendingDocuments();
    }

    @PostMapping("/admin/verifications/{id}/approve")
    @Operation(summary = "Approve a verification document (Admin)")
    public Mono<VerificationDocumentResponse> approveDocument(
            @PathVariable UUID id,
            @RequestParam(required = false) String notes) {
        return verificationUseCase.approveDocument(id, notes)
                .map(this::toResponse);
    }

    @PostMapping("/admin/verifications/{id}/reject")
    @Operation(summary = "Reject a verification document (Admin)")
    public Mono<VerificationDocumentResponse> rejectDocument(
            @PathVariable UUID id,
            @RequestParam String reason) {
        return verificationUseCase.rejectDocument(id, reason)
                .map(this::toResponse);
    }

    private VerificationDocumentResponse toResponse(VerificationDocument doc) {
        return VerificationDocumentResponse.builder()
                .id(doc.getId())
                .organizationId(doc.getOrganizationId())
                .documentType(doc.getDocumentType())
                .documentNumber(doc.getDocumentNumber())
                .fileUrl(doc.getFileUrl())
                .fileName(doc.getFileName())
                .issueDate(doc.getIssueDate())
                .expiryDate(doc.getExpiryDate())
                .issuingAuthority(doc.getIssuingAuthority())
                .status(doc.getStatus())
                .notes(doc.getNotes())
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }
}
