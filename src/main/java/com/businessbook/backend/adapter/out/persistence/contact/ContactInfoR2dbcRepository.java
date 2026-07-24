package com.businessbook.backend.adapter.out.persistence.contact;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for contact_info table.
 */
@Repository
public interface ContactInfoR2dbcRepository extends ReactiveCrudRepository<ContactInfoEntity, UUID> {

    Flux<ContactInfoEntity> findByContactableTypeAndContactableIdOrderByDisplayOrderAsc(
            String contactableType, UUID contactableId);

    Flux<ContactInfoEntity> findByContactableTypeAndContactableIdAndContactType(
            String contactableType, UUID contactableId, String contactType);

    Mono<ContactInfoEntity> findByContactableTypeAndContactableIdAndContactTypeAndIsPrimaryTrue(
            String contactableType, UUID contactableId, String contactType);

    Mono<Void> deleteByContactableTypeAndContactableId(String contactableType, UUID contactableId);

    @Modifying
    @Query("UPDATE contact_info SET is_primary = false WHERE contactable_type = :contactableType AND contactable_id = :contactableId AND contact_type = :contactType")
    Mono<Void> clearPrimaryForEntityAndType(String contactableType, UUID contactableId, String contactType);

    Mono<Long> countByContactableTypeAndContactableId(String contactableType, UUID contactableId);
}
