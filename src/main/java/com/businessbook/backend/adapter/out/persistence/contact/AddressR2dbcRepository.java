package com.businessbook.backend.adapter.out.persistence.contact;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for address table.
 */
@Repository
public interface AddressR2dbcRepository extends ReactiveCrudRepository<AddressEntity, UUID> {

    Flux<AddressEntity> findByAddressableTypeAndAddressableIdOrderByIsDefaultDesc(
            String addressableType, UUID addressableId);

    Mono<AddressEntity> findByAddressableTypeAndAddressableIdAndIsDefaultTrue(
            String addressableType, UUID addressableId);

    Flux<AddressEntity> findByCity(String city);

    Mono<Void> deleteByAddressableTypeAndAddressableId(String addressableType, UUID addressableId);

    @Modifying
    @Query("UPDATE address SET is_default = false WHERE addressable_type = :addressableType AND addressable_id = :addressableId")
    Mono<Void> clearDefaultForEntity(String addressableType, UUID addressableId);

    Mono<Long> countByAddressableTypeAndAddressableId(String addressableType, UUID addressableId);
}
