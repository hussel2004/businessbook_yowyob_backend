package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.InquiryResponse;
import com.businessbook.backend.adapter.in.web.dto.ReplyInquiryRequest;
import com.businessbook.backend.adapter.in.web.dto.SendInquiryRequest;
import com.businessbook.backend.domain.inquiry.model.Inquiry;
import com.businessbook.backend.domain.inquiry.port.in.InquiryUseCase;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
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
        private final ActorRepository actorRepository;

        @PostMapping("/organizations/{organizationId}/inquiries")
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Send an inquiry to an organization")
        public Mono<InquiryResponse> sendInquiry(
                        @PathVariable UUID organizationId,
                        @Valid @RequestBody SendInquiryRequest request) {
                return SecurityContextUtils.getActorId()
                                .flatMap(userId -> actorRepository.findByUserId(userId)
                                                .map(actor -> Inquiry.builder()
                                                                .organizationId(organizationId)
                                                                .agencyId(request.getAgencyId())
                                                                .senderId(actor.getId())
                                                                .senderName(request.getName())
                                                                .senderEmail(request.getEmail())
                                                                .senderPhone(request.getPhone())
                                                                .subject(request.getSubject())
                                                                .message(request.getMessage())
                                                                .inquiryType(request.getInquiryType())
                                                                .build()))
                                .switchIfEmpty(Mono.just(Inquiry.builder()
                                                .organizationId(organizationId)
                                                .agencyId(request.getAgencyId())
                                                .senderName(request.getName())
                                                .senderEmail(request.getEmail())
                                                .senderPhone(request.getPhone())
                                                .subject(request.getSubject())
                                                .message(request.getMessage())
                                                .inquiryType(request.getInquiryType())
                                                .build()))
                                .flatMap(inquiryUseCase::createInquiry)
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
