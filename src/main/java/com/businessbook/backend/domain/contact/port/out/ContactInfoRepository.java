package com.businessbook.backend.domain.contact.port.out;

import com.businessbook.backend.domain.contact.model.ContactInfo;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for contact info persistence.
 */
public interface ContactInfoRepository {

    Mono<ContactInfo> findById(UUID id);

    Flux<ContactInfo> findByContactableTypeAndContactableId(String contactableType, UUID contactableId);

    Flux<ContactInfo> findByContactableTypeAndContactableIdAndContactType(
            String contactableType, UUID contactableId, String contactType);

    Mono<ContactInfo> findPrimaryByContactableTypeAndContactableIdAndContactType(
            String contactableType, UUID contactableId, String contactType);

    Mono<ContactInfo> save(ContactInfo contactInfo);

    Mono<Void> deleteById(UUID id);

    Mono<Void> deleteByContactableTypeAndContactableId(String contactableType, UUID contactableId);

    Mono<Void> clearPrimaryForEntityAndType(String contactableType, UUID contactableId, String contactType);

    Mono<Long> countByContactableTypeAndContactableId(String contactableType, UUID contactableId);
}
