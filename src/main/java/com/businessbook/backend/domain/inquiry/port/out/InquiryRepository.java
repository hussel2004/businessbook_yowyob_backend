package com.businessbook.backend.domain.inquiry.port.out;

import com.businessbook.backend.domain.inquiry.model.Inquiry;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for Inquiry persistence.
 */
public interface InquiryRepository {

    Mono<Inquiry> create(Inquiry inquiry);

    Mono<Inquiry> update(Inquiry inquiry);

    Mono<Inquiry> findById(UUID id);

    Flux<Inquiry> findByOrganizationId(UUID organizationId, String status, int offset, int limit);

    Mono<Long> countByOrganizationId(UUID organizationId, String status);

    Flux<Inquiry> findBySenderId(UUID senderId, int offset, int limit);

    Mono<Void> deleteById(UUID id);
}
