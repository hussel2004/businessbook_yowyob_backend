package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.dto.SubmitVerificationRequest;
import com.businessbook.backend.adapter.in.web.dto.VerificationDocumentResponse;
import com.businessbook.backend.adapter.in.web.support.WebLinks;
import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.in.UpdateOrganizationUseCase;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.domain.verification.model.VerificationDocument;
import com.businessbook.backend.domain.verification.port.in.VerificationUseCase;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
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
    private final UpdateOrganizationUseCase updateOrganizationUseCase;
    private final OrganizationRepository organizationRepository;
    private final CurrentActor currentActor;
    private final Notifier notifier;

    @PostMapping("/organizations/{organizationId}/verification")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a verification document")
    public Mono<VerificationDocumentResponse> submitDocument(
            @PathVariable UUID organizationId,
            @Valid @RequestBody SubmitVerificationRequest request) {
        return currentActor.requireId()
                .flatMap(actorId -> {
                    VerificationDocument document = VerificationDocument.builder()
                            .organizationId(organizationId)
                            .documentType(request.getDocumentType())
                            .documentNumber(request.getDocumentNumber())
                            .fileUrl(WebLinks.fichier(request.getFileUrl()))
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

    // ==================== Administration ====================

    public record ApproveRequest(String notes) {
    }

    public record RejectRequest(@NotBlank String reason) {
    }

    @GetMapping("/admin/verifications")
    @Operation(summary = "List verification documents, pending first (Admin)")
    public Mono<PageResponse<VerificationDocumentResponse>> getDocuments(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String filtre = status == null || "ALL".equalsIgnoreCase(status) ? "" : status.trim().toLowerCase();
        return Mono.zip(
                        verificationUseCase.getDocuments(filtre, page, size).collectList().flatMap(this::avecEntreprise),
                        verificationUseCase.countDocuments(filtre))
                .map(r -> new PageResponse<>(r.getT1(), page, size, r.getT2(),
                        (int) Math.ceil((double) r.getT2() / Math.max(size, 1))));
    }

    @GetMapping("/admin/verifications/count")
    @Operation(summary = "Count pending verification documents (Admin)")
    public Mono<Map<String, Long>> countPendingDocuments() {
        return verificationUseCase.countPendingDocuments().map(nombre -> Map.of("count", nombre));
    }

    @GetMapping("/admin/verifications/{id}")
    @Operation(summary = "Get a verification document (Admin)")
    public Mono<VerificationDocumentResponse> getDocumentForAdmin(@PathVariable UUID id) {
        return verificationUseCase.getDocumentById(id)
                .flatMap(doc -> avecEntreprise(List.of(doc)))
                .map(liste -> liste.get(0));
    }

    @PostMapping("/admin/verifications/{id}/approve")
    @Operation(summary = "Approve a document and grant the verified badge (Admin)")
    public Mono<VerificationDocumentResponse> approveDocument(
            @PathVariable UUID id,
            @RequestBody(required = false) ApproveRequest request) {
        return verificationUseCase.approveDocument(id, request == null ? null : request.notes())
                .flatMap(doc -> updateOrganizationUseCase.verify(doc.getOrganizationId())
                        .then(prevenir(doc, Notification.TYPE_VERIFICATION_APPROVED, "Votre entreprise est vérifiée"))
                        .then(avecEntreprise(List.of(doc))))
                .map(liste -> liste.get(0));
    }

    @PostMapping("/admin/verifications/{id}/reject")
    @Operation(summary = "Reject a verification document (Admin)")
    public Mono<VerificationDocumentResponse> rejectDocument(
            @PathVariable UUID id,
            @Valid @RequestBody RejectRequest request) {
        return verificationUseCase.rejectDocument(id, request.reason())
                .flatMap(doc -> prevenir(doc, Notification.TYPE_VERIFICATION_REJECTED, "Votre document n'a pas été accepté")
                        .then(avecEntreprise(List.of(doc))))
                .map(liste -> liste.get(0));
    }

    private Mono<Void> prevenir(VerificationDocument doc, String type, String titre) {
        return notifier.entreprise(doc.getOrganizationId(), "/verification",
                new Notifier.Message(type, titre, doc.getNotes(), "verification_document", doc.getId()));
    }

    private Mono<List<VerificationDocumentResponse>> avecEntreprise(List<VerificationDocument> documents) {
        return organizationRepository
                .findByIds(documents.stream().map(VerificationDocument::getOrganizationId).distinct().toList())
                .collectMap(Organization::getId)
                .map(entreprises -> documents.stream().map(doc -> {
                    VerificationDocumentResponse response = toResponse(doc);
                    Organization org = entreprises.get(doc.getOrganizationId());
                    if (org != null) {
                        response.setOrganizationName(org.getLongName());
                        response.setOrganizationSlug(org.getSlug());
                    }
                    return response;
                }).toList());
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
