package com.businessbook.backend.adapter.out.persistence.contact;

import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.port.out.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for Address.
 */
@Component
@RequiredArgsConstructor
public class AddressPersistenceAdapter implements AddressRepository {

    private final AddressR2dbcRepository repository;
    private final AddressMapper mapper;

    @Override
    public Mono<Address> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Flux<Address> findByAddressableTypeAndAddressableId(String addressableType, UUID addressableId) {
        return repository.findByAddressableTypeAndAddressableIdOrderByIsDefaultDesc(addressableType, addressableId)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Address> findDefaultByAddressableTypeAndAddressableId(String addressableType, UUID addressableId) {
        return repository.findByAddressableTypeAndAddressableIdAndIsDefaultTrue(addressableType, addressableId)
                .map(mapper::toDomain);
    }

    @Override
    public Flux<Address> findByCity(String city) {
        return repository.findByCity(city).map(mapper::toDomain);
    }

    @Override
    public Mono<Address> save(Address address) {
        return repository.save(mapper.toEntity(address)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Void> deleteByAddressableTypeAndAddressableId(String addressableType, UUID addressableId) {
        return repository.deleteByAddressableTypeAndAddressableId(addressableType, addressableId);
    }

    @Override
    public Mono<Void> clearDefaultForEntity(String addressableType, UUID addressableId) {
        return repository.clearDefaultForEntity(addressableType, addressableId);
    }

    @Override
    public Mono<Long> countByAddressableTypeAndAddressableId(String addressableType, UUID addressableId) {
        return repository.countByAddressableTypeAndAddressableId(addressableType, addressableId);
    }
}
