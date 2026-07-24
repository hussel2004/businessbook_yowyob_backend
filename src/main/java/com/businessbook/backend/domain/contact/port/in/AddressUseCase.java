package com.businessbook.backend.domain.contact.port.in;

import com.businessbook.backend.domain.contact.model.Address;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Use case interface for address operations.
 */
public interface AddressUseCase {

    /**
     * Get all addresses for an addressable entity.
     */
    Flux<Address> getAddresses(String addressableType, UUID addressableId);

    /**
     * Get an address by ID.
     */
    Mono<Address> getAddressById(UUID id);

    /**
     * Create a new address.
     */
    Mono<Address> createAddress(CreateAddressCommand command);

    /**
     * Update an address.
     */
    Mono<Address> updateAddress(UUID addressId, UpdateAddressCommand command);

    /**
     * Delete an address.
     */
    Mono<Void> deleteAddress(UUID addressId);

    /**
     * Set an address as default for the entity.
     */
    Mono<Void> setDefaultAddress(String addressableType, UUID addressableId, UUID addressId);

    /**
     * Command for creating an address.
     */
    record CreateAddressCommand(
            String addressableType,
            UUID addressableId,
            String addressType,
            String label,
            String streetLine1,
            String streetLine2,
            String neighborhood,
            String city,
            String stateProvince,
            String postalCode,
            String poBox,
            String countryCode,
            BigDecimal latitude,
            BigDecimal longitude,
            String landmark,
            String directions,
            Boolean isDefault,
            Boolean isPublic) {
    }

    /**
     * Command for updating an address.
     */
    record UpdateAddressCommand(
            String addressType,
            String label,
            String streetLine1,
            String streetLine2,
            String neighborhood,
            String city,
            String stateProvince,
            String postalCode,
            String poBox,
            String countryCode,
            BigDecimal latitude,
            BigDecimal longitude,
            String landmark,
            String directions,
            Boolean isDefault,
            Boolean isPublic) {
    }
}
