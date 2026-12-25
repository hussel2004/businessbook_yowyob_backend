package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.InquiryResponse;
import com.businessbook.backend.adapter.in.web.dto.ReplyInquiryRequest;
import com.businessbook.backend.adapter.in.web.dto.SendInquiryRequest;
import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.domain.inquiry.model.Inquiry;
import com.businessbook.backend.domain.inquiry.port.in.InquiryUseCase;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for Inquiry operations.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Inquiries", description = "Inquiry management operations")
public class InquiryController {

        private final InquiryUseCase inquiryUseCase;
        private final OrganizationRepository organizationRepository;
        private final CurrentActor currentActor;
        private final Notifier notifier;

        @PostMapping("/organizations/{organizationId}/inquiries")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Send an inquiry to an organization")
        public Mono<InquiryResponse> sendInquiry(
                        @PathVariable UUID organizationId,
                        @Valid @RequestBody SendInquiryRequest request) {
                return currentActor.requireId()
                                .flatMap(actorId -> inquiryUseCase.createInquiry(Inquiry.builder()
                                                .organizationId(organizationId)
                                                .agencyId(request.getAgencyId())
                                                .senderId(actorId)
                                                .senderName(request.getName())
                                                .senderEmail(request.getEmail())
                                                .senderPhone(request.getPhone())
                                                .subject(request.getSubject())
                                                .message(request.getMessage())
                                                .inquiryType(request.getInquiryType())
                                                .build()))
                                .flatMap(inquiry -> notifier.entreprise(organizationId, "/inquiries", new Notifier.Message(
                                                Notification.TYPE_INQUIRY_RECEIVED,
                                                "Nouveau message de " + inquiry.getSenderName(),
                                                inquiry.getSubject(), "inquiry", inquiry.getId())).thenReturn(inquiry))
                                .map(this::toResponse);
        }

        @GetMapping("/organizations/{organizationId}/inquiries")
        @Operation(summary = "List inquiries for an organization")
        public Flux<InquiryResponse> getInquiriesByOrganization(
                        @PathVariable UUID organizationId,
                        @RequestParam(required = false) String status,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                return inquiryUseCase.getInquiriesByOrganization(organizationId, status, page, size)
                                .map(this::toResponse);
        }

        @GetMapping("/organizations/{organizationId}/inquiries/unread/count")
        @Operation(summary = "Get unread inquiries count")
        public Mono<java.util.Map<String, Long>> getUnreadInquiriesCount(@PathVariable UUID organizationId) {
                return inquiryUseCase.countByOrganization(organizationId, Inquiry.STATUS_NEW)
                                .map(count -> java.util.Collections.singletonMap("count", count));
        }

        /** Côté client : ce que j'ai écrit aux entreprises, avec leurs réponses. */
        @GetMapping("/inquiries/sent")
        @Operation(summary = "List the inquiries I sent, with their replies")
        public Flux<InquiryResponse> getSentInquiries(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {
                return currentActor.find()
                                .flatMapMany(actor -> inquiryUseCase.getInquiriesBySender(actor.getId(), page, size))
                                .collectList()
                                .flatMapMany(envoyes -> organizationRepository
                                                .findByIds(envoyes.stream().map(Inquiry::getOrganizationId).distinct().toList())
                                                .collectMap(Organization::getId)
                                                .flatMapIterable(entreprises -> envoyes.stream().map(inquiry -> {
                                                        InquiryResponse response = toResponse(inquiry);
                                                        Organization org = entreprises.get(inquiry.getOrganizationId());
                                                        if (org != null) {
                                                                response.setOrganizationName(org.getLongName());
                                                                response.setOrganizationSlug(org.getSlug());
                                                        }
                                                        return response;
                                                }).toList()));
        }

        @GetMapping("/inquiries/{id}")
        @Operation(summary = "Get an inquiry by ID")
        public Mono<InquiryResponse> getInquiryById(@PathVariable UUID id) {
                return inquiryUseCase.getInquiryById(id)
                                .map(this::toResponse);
        }

        @PostMapping("/inquiries/{id}/read")
        @Operation(summary = "Mark an inquiry as read")
        public Mono<InquiryResponse> markAsRead(@PathVariable UUID id) {
                return inquiryUseCase.markAsRead(id)
                                .map(this::toResponse);
        }

        @PostMapping("/inquiries/{id}/reply")
        @Operation(summary = "Reply to an inquiry")
        public Mono<InquiryResponse> replyToInquiry(
                        @PathVariable UUID id,
                        @Valid @RequestBody ReplyInquiryRequest request) {
                return inquiryUseCase.replyToInquiry(id, request.getReplyMessage())
                                .flatMap(inquiry -> notifier.acteur(inquiry.getSenderId(), "/inquiries", new Notifier.Message(
                                                Notification.TYPE_INQUIRY_REPLIED,
                                                "Réponse à votre message « " + inquiry.getSubject() + " »",
                                                inquiry.getReplyMessage(), "inquiry", id)).thenReturn(inquiry))
                                .map(this::toResponse);
        }

        @PostMapping("/inquiries/{id}/spam")
        @Operation(summary = "Mark an inquiry as spam")
        public Mono<InquiryResponse> markAsSpam(@PathVariable UUID id) {
                return inquiryUseCase.markAsSpam(id)
                                .map(this::toResponse);
        }

        @PostMapping("/inquiries/{id}/close")
        @Operation(summary = "Close an inquiry")
        public Mono<InquiryResponse> closeInquiry(@PathVariable UUID id) {
                return inquiryUseCase.closeInquiry(id)
                                .map(this::toResponse);
        }

        @DeleteMapping("/inquiries/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete an inquiry")
        public Mono<Void> deleteInquiry(@PathVariable UUID id) {
                return inquiryUseCase.deleteInquiry(id);
        }

        private InquiryResponse toResponse(Inquiry inquiry) {
                return InquiryResponse.builder()
                                .id(inquiry.getId())
                                .organizationId(inquiry.getOrganizationId())
                                .agencyId(inquiry.getAgencyId())
                                .senderId(inquiry.getSenderId())
                                .senderName(inquiry.getSenderName())
                                .senderEmail(inquiry.getSenderEmail())
                                .senderPhone(inquiry.getSenderPhone())
                                .subject(inquiry.getSubject())
                                .message(inquiry.getMessage())
                                .inquiryType(inquiry.getInquiryType())
                                .status(inquiry.getStatus())
                                .readAt(inquiry.getReadAt())
                                .repliedAt(inquiry.getRepliedAt())
                                .replyMessage(inquiry.getReplyMessage())
                                .createdAt(inquiry.getCreatedAt())
                                .build();
        }
}
