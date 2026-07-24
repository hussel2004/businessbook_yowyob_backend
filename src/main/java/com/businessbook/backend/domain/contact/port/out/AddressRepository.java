package com.businessbook.backend.domain.contact.port.out;

import com.businessbook.backend.domain.contact.model.Address;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for address persistence.
 */
public interface AddressRepository {

    Mono<Address> findById(UUID id);

    Flux<Address> findByAddressableTypeAndAddressableId(String addressableType, UUID addressableId);

    Mono<Address> findDefaultByAddressableTypeAndAddressableId(String addressableType, UUID addressableId);

    Flux<Address> findByCity(String city);

    Mono<Address> save(Address address);

    Mono<Void> deleteById(UUID id);

    Mono<Void> deleteByAddressableTypeAndAddressableId(String addressableType, UUID addressableId);

    Mono<Void> clearDefaultForEntity(String addressableType, UUID addressableId);

    Mono<Long> countByAddressableTypeAndAddressableId(String addressableType, UUID addressableId);
}
