package com.businessbook.backend.domain.inquiry.port.in;

import com.businessbook.backend.domain.inquiry.model.Inquiry;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for Inquiry operations.
 */
public interface InquiryUseCase {

    Mono<Inquiry> createInquiry(Inquiry inquiry);

    Mono<Inquiry> getInquiryById(UUID id);

    Flux<Inquiry> getInquiriesByOrganization(UUID organizationId, String status, int page, int size);

    Mono<Long> countByOrganization(UUID organizationId, String status);

    Flux<Inquiry> getInquiriesBySender(UUID senderId, int page, int size);

    Mono<Inquiry> markAsRead(UUID id);

    Mono<Inquiry> replyToInquiry(UUID id, String replyMessage);

    Mono<Inquiry> markAsSpam(UUID id);

    Mono<Inquiry> closeInquiry(UUID id);

    Mono<Void> deleteInquiry(UUID id);
}
