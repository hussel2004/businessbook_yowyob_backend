package com.businessbook.backend.domain.inquiry.service;

import com.businessbook.backend.domain.inquiry.model.Inquiry;
import com.businessbook.backend.domain.inquiry.port.in.InquiryUseCase;
import com.businessbook.backend.domain.inquiry.port.out.InquiryRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for Inquiry operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InquiryService implements InquiryUseCase {

    private final InquiryRepository inquiryRepository;

    @Override
    public Mono<Inquiry> createInquiry(Inquiry inquiry) {
        log.info("Creating inquiry for organization: {}", inquiry.getOrganizationId());
        inquiry.setId(UUID.randomUUID());
        inquiry.setCreatedAt(Instant.now());
        inquiry.setStatus(Inquiry.STATUS_NEW);
        return inquiryRepository.create(inquiry);
    }

    @Override
    public Mono<Inquiry> getInquiryById(UUID id) {
        return inquiryRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Inquiry not found: " + id)));
    }

    @Override
    public Flux<Inquiry> getInquiriesByOrganization(UUID organizationId, String status, int page, int size) {
        int offset = page * size;
        return inquiryRepository.findByOrganizationId(organizationId, status, offset, size);
    }

    @Override
    public Flux<Inquiry> getInquiriesBySender(UUID senderId, int page, int size) {
        return inquiryRepository.findBySenderId(senderId, page * size, size);
    }

    @Override
    public Mono<Long> countByOrganization(UUID organizationId, String status) {
        return inquiryRepository.countByOrganizationId(organizationId, status);
    }

    @Override
    public Mono<Inquiry> markAsRead(UUID id) {
        return inquiryRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Inquiry not found: " + id)))
                .flatMap(inquiry -> {
                    if (Inquiry.STATUS_NEW.equals(inquiry.getStatus())) {
                        inquiry.setStatus(Inquiry.STATUS_READ);
                    }
                    inquiry.setReadAt(Instant.now());
                    return inquiryRepository.update(inquiry);
                });
    }

    @Override
    public Mono<Inquiry> replyToInquiry(UUID id, String replyMessage) {
        return inquiryRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Inquiry not found: " + id)))
                .flatMap(inquiry -> {
                    inquiry.setStatus(Inquiry.STATUS_REPLIED);
                    inquiry.setReplyMessage(replyMessage);
                    inquiry.setRepliedAt(Instant.now());
                    return inquiryRepository.update(inquiry);
                });
    }

    @Override
    public Mono<Inquiry> markAsSpam(UUID id) {
        return inquiryRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Inquiry not found: " + id)))
                .flatMap(inquiry -> {
                    inquiry.setStatus(Inquiry.STATUS_SPAM);
                    return inquiryRepository.update(inquiry);
                });
    }

    @Override
    public Mono<Inquiry> closeInquiry(UUID id) {
        return inquiryRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Inquiry not found: " + id)))
                .flatMap(inquiry -> {
                    inquiry.setStatus(Inquiry.STATUS_CLOSED);
                    return inquiryRepository.update(inquiry);
                });
    }

    @Override
    public Mono<Void> deleteInquiry(UUID id) {
        return inquiryRepository.deleteById(id);
    }
}
