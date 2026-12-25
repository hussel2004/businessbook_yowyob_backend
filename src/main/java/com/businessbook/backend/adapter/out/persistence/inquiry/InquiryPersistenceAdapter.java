package com.businessbook.backend.adapter.out.persistence.inquiry;

import com.businessbook.backend.domain.inquiry.model.Inquiry;
import com.businessbook.backend.domain.inquiry.port.out.InquiryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing InquiryRepository port.
 */
@Component
@RequiredArgsConstructor
public class InquiryPersistenceAdapter implements InquiryRepository {

    private final InquiryR2dbcRepository inquiryR2dbcRepository;
    private final InquiryMapper inquiryMapper;

    @Override
    public Mono<Inquiry> create(Inquiry inquiry) {
        InquiryEntity entity = inquiryMapper.toEntity(inquiry);
        entity.setNew(true); // Force INSERT
        return inquiryR2dbcRepository.save(entity)
                .map(inquiryMapper::toDomain);
    }

    @Override
    public Mono<Inquiry> update(Inquiry inquiry) {
        InquiryEntity entity = inquiryMapper.toEntity(inquiry);
        entity.setNew(false); // Force UPDATE
        return inquiryR2dbcRepository.save(entity)
                .map(inquiryMapper::toDomain);
    }

    @Override
    public Mono<Inquiry> findById(UUID id) {
        return inquiryR2dbcRepository.findById(id)
                .map(inquiryMapper::toDomain);
    }

    @Override
    public Flux<Inquiry> findByOrganizationId(UUID organizationId, String status, int offset, int limit) {
        return inquiryR2dbcRepository.findByOrganizationId(organizationId, status, offset, limit)
                .map(inquiryMapper::toDomain);
    }

    @Override
    public Flux<Inquiry> findBySenderId(UUID senderId, int offset, int limit) {
        return inquiryR2dbcRepository.findBySenderId(senderId, offset, limit)
                .map(inquiryMapper::toDomain);
    }

    @Override
    public Mono<Long> countByOrganizationId(UUID organizationId, String status) {
        return inquiryR2dbcRepository.countByOrganizationId(organizationId, status);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return inquiryR2dbcRepository.deleteById(id);
    }
}
