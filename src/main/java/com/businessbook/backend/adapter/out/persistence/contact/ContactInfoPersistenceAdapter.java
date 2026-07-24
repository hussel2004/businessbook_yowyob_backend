package com.businessbook.backend.adapter.out.persistence.contact;

import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.contact.port.out.ContactInfoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for ContactInfo.
 */
@Component
@RequiredArgsConstructor
public class ContactInfoPersistenceAdapter implements ContactInfoRepository {

    private final ContactInfoR2dbcRepository repository;
    private final ContactInfoMapper mapper;

    @Override
    public Mono<ContactInfo> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Flux<ContactInfo> findByContactableTypeAndContactableId(String contactableType, UUID contactableId) {
        return repository.findByContactableTypeAndContactableIdOrderByDisplayOrderAsc(contactableType, contactableId)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<ContactInfo> findByContactableTypeAndContactableIdAndContactType(String contactableType,
            UUID contactableId, String contactType) {
        return repository
                .findByContactableTypeAndContactableIdAndContactType(contactableType, contactableId, contactType)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<ContactInfo> findPrimaryByContactableTypeAndContactableIdAndContactType(String contactableType,
            UUID contactableId, String contactType) {
        return repository
                .findByContactableTypeAndContactableIdAndContactTypeAndIsPrimaryTrue(contactableType, contactableId,
                        contactType)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<ContactInfo> save(ContactInfo contactInfo) {
        ContactInfoEntity entity = mapper.toEntity(contactInfo);

        // If ID is null, this is definitively a new entity
        if (contactInfo.getId() == null) {
            entity.setNewEntity(true);
            return repository.save(entity)
                    .map(mapper::toDomain);
        }

        // Check if entity exists to determine if this is an insert or update
        return repository.existsById(contactInfo.getId())
                .flatMap(exists -> {
                    entity.setNewEntity(!exists);
                    return repository.save(entity);
                })
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> deleteByContactableTypeAndContactableId(String contactableType, UUID contactableId) {
        return repository.deleteByContactableTypeAndContactableId(contactableType, contactableId);
    }

    @Override
    public Mono<Void> clearPrimaryForEntityAndType(String contactableType, UUID contactableId, String contactType) {
        return repository.clearPrimaryForEntityAndType(contactableType, contactableId, contactType);
    }

    @Override
    public Mono<Long> countByContactableTypeAndContactableId(String contactableType, UUID contactableId) {
        return repository.countByContactableTypeAndContactableId(contactableType, contactableId);
    }
}
