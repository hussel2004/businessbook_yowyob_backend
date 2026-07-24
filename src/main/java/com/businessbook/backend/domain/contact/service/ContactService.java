package com.businessbook.backend.domain.contact.service;

import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.contact.port.in.AddressUseCase;
import com.businessbook.backend.domain.contact.port.in.ContactInfoUseCase;
import com.businessbook.backend.domain.contact.port.out.AddressRepository;
import com.businessbook.backend.domain.contact.port.out.ContactInfoRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for address and contact info operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContactService implements AddressUseCase, ContactInfoUseCase {

    private final AddressRepository addressRepository;
    private final ContactInfoRepository contactInfoRepository;

    // ============ AddressUseCase Implementation ============

    @Override
    public Flux<Address> getAddresses(String addressableType, UUID addressableId) {
        log.debug("Fetching addresses for {}: {}", addressableType, addressableId);
        return addressRepository.findByAddressableTypeAndAddressableId(addressableType, addressableId);
    }

    @Override
    public Mono<Address> getAddressById(UUID id) {
        log.debug("Fetching address by ID: {}", id);
        return addressRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Address not found: " + id)));
    }

    @Override
    @Transactional
    public Mono<Address> createAddress(CreateAddressCommand command) {
        log.info("Creating address for {}: {}", command.addressableType(), command.addressableId());

        Mono<Void> clearDefault = Boolean.TRUE.equals(command.isDefault())
                ? addressRepository.clearDefaultForEntity(command.addressableType(), command.addressableId())
                : Mono.empty();

        return clearDefault.then(Mono.defer(() -> {
            Address address = Address.builder()
                    .id(UUID.randomUUID())
                    .addressableType(command.addressableType())
                    .addressableId(command.addressableId())
                    .addressType(command.addressType() != null ? command.addressType() : "main")
                    .label(command.label())
                    .streetLine1(command.streetLine1())
                    .streetLine2(command.streetLine2())
                    .neighborhood(command.neighborhood())
                    .city(command.city())
                    .stateProvince(command.stateProvince())
                    .postalCode(command.postalCode())
                    .poBox(command.poBox())
                    .countryCode(command.countryCode() != null ? command.countryCode() : "CM")
                    .latitude(command.latitude())
                    .longitude(command.longitude())
                    .landmark(command.landmark())
                    .directions(command.directions())
                    .isDefault(command.isDefault() != null ? command.isDefault() : false)
                    .isPublic(command.isPublic() != null ? command.isPublic() : true)
                    .createdAt(Instant.now())
                    .build();

            return addressRepository.save(address);
        }));
    }

    @Override
    @Transactional
    public Mono<Address> updateAddress(UUID addressId, UpdateAddressCommand command) {
        log.info("Updating address: {}", addressId);

        return addressRepository.findById(addressId)
                .switchIfEmpty(Mono.error(new NotFoundException("Address not found: " + addressId)))
                .flatMap(existing -> {
                    Mono<Void> clearDefault = Boolean.TRUE.equals(command.isDefault())
                            && !Boolean.TRUE.equals(existing.getIsDefault())
                                    ? addressRepository.clearDefaultForEntity(existing.getAddressableType(),
                                            existing.getAddressableId())
                                    : Mono.empty();

                    return clearDefault.then(Mono.defer(() -> {
                        if (command.addressType() != null)
                            existing.setAddressType(command.addressType());
                        if (command.label() != null)
                            existing.setLabel(command.label());
                        if (command.streetLine1() != null)
                            existing.setStreetLine1(command.streetLine1());
                        if (command.streetLine2() != null)
                            existing.setStreetLine2(command.streetLine2());
                        if (command.neighborhood() != null)
                            existing.setNeighborhood(command.neighborhood());
                        if (command.city() != null)
                            existing.setCity(command.city());
                        if (command.stateProvince() != null)
                            existing.setStateProvince(command.stateProvince());
                        if (command.postalCode() != null)
                            existing.setPostalCode(command.postalCode());
                        if (command.poBox() != null)
                            existing.setPoBox(command.poBox());
                        if (command.countryCode() != null)
                            existing.setCountryCode(command.countryCode());
                        if (command.latitude() != null)
                            existing.setLatitude(command.latitude());
                        if (command.longitude() != null)
                            existing.setLongitude(command.longitude());
                        if (command.landmark() != null)
                            existing.setLandmark(command.landmark());
                        if (command.directions() != null)
                            existing.setDirections(command.directions());
                        if (command.isDefault() != null)
                            existing.setIsDefault(command.isDefault());
                        if (command.isPublic() != null)
                            existing.setIsPublic(command.isPublic());
                        existing.setUpdatedAt(Instant.now());

                        return addressRepository.save(existing);
                    }));
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteAddress(UUID addressId) {
        log.info("Deleting address: {}", addressId);
        return addressRepository.deleteById(addressId);
    }

    @Override
    @Transactional
    public Mono<Void> setDefaultAddress(String addressableType, UUID addressableId, UUID addressId) {
        log.info("Setting default address {} for {}: {}", addressId, addressableType, addressableId);

        return addressRepository.clearDefaultForEntity(addressableType, addressableId)
                .then(addressRepository.findById(addressId))
                .switchIfEmpty(Mono.error(new NotFoundException("Address not found: " + addressId)))
                .flatMap(address -> {
                    address.setIsDefault(true);
                    address.setUpdatedAt(Instant.now());
                    return addressRepository.save(address);
                })
                .then();
    }

    // ============ ContactInfoUseCase Implementation ============

    @Override
    public Flux<ContactInfo> getContacts(String contactableType, UUID contactableId) {
        log.debug("Fetching contacts for {}: {}", contactableType, contactableId);
        return contactInfoRepository.findByContactableTypeAndContactableId(contactableType, contactableId);
    }

    @Override
    public Mono<ContactInfo> getContactById(UUID id) {
        log.debug("Fetching contact by ID: {}", id);
        return contactInfoRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Contact not found: " + id)));
    }

    @Override
    @Transactional
    public Mono<ContactInfo> createContact(CreateContactCommand command) {
        log.info("Creating contact for {}: {}", command.contactableType(), command.contactableId());

        Mono<Void> clearPrimary = Boolean.TRUE.equals(command.isPrimary())
                ? contactInfoRepository.clearPrimaryForEntityAndType(
                        command.contactableType(), command.contactableId(), command.contactType())
                : Mono.empty();

        return clearPrimary.then(contactInfoRepository.countByContactableTypeAndContactableId(
                command.contactableType(), command.contactableId()))
                .flatMap(count -> {
                    ContactInfo contact = ContactInfo.builder()
                            .id(UUID.randomUUID())
                            .contactableType(command.contactableType())
                            .contactableId(command.contactableId())
                            .contactType(command.contactType())
                            .label(command.label())
                            .value(command.value())
                            .isPrimary(command.isPrimary() != null ? command.isPrimary() : false)
                            .isPublic(command.isPublic() != null ? command.isPublic() : true)
                            .isVerified(false)
                            .displayOrder(count.intValue())
                            .createdAt(Instant.now())
                            .build();

                    return contactInfoRepository.save(contact);
                });
    }

    @Override
    @Transactional
    public Mono<ContactInfo> updateContact(UUID contactId, UpdateContactCommand command) {
        log.info("Updating contact: {}", contactId);

        return contactInfoRepository.findById(contactId)
                .switchIfEmpty(Mono.error(new NotFoundException("Contact not found: " + contactId)))
                .flatMap(existing -> {
                    Mono<Void> clearPrimary = Boolean.TRUE.equals(command.isPrimary())
                            && !Boolean.TRUE.equals(existing.getIsPrimary())
                                    ? contactInfoRepository.clearPrimaryForEntityAndType(
                                            existing.getContactableType(), existing.getContactableId(),
                                            existing.getContactType())
                                    : Mono.empty();

                    return clearPrimary.then(Mono.defer(() -> {
                        if (command.contactType() != null)
                            existing.setContactType(command.contactType());
                        if (command.label() != null)
                            existing.setLabel(command.label());
                        if (command.value() != null)
                            existing.setValue(command.value());
                        if (command.isPrimary() != null)
                            existing.setIsPrimary(command.isPrimary());
                        if (command.isPublic() != null)
                            existing.setIsPublic(command.isPublic());
                        if (command.displayOrder() != null)
                            existing.setDisplayOrder(command.displayOrder());
                        existing.setUpdatedAt(Instant.now());

                        return contactInfoRepository.save(existing);
                    }));
                });
    }

    @Override
    @Transactional
    public Mono<Void> deleteContact(UUID contactId) {
        log.info("Deleting contact: {}", contactId);
        return contactInfoRepository.deleteById(contactId);
    }

    @Override
    @Transactional
    public Mono<Void> setPrimaryContact(String contactableType, UUID contactableId, UUID contactId) {
        log.info("Setting primary contact {} for {}: {}", contactId, contactableType, contactableId);

        return contactInfoRepository.findById(contactId)
                .switchIfEmpty(Mono.error(new NotFoundException("Contact not found: " + contactId)))
                .flatMap(contact -> contactInfoRepository.clearPrimaryForEntityAndType(
                        contactableType, contactableId, contact.getContactType())
                        .then(Mono.defer(() -> {
                            contact.setIsPrimary(true);
                            contact.setUpdatedAt(Instant.now());
                            return contactInfoRepository.save(contact);
                        })))
                .then();
    }

    @Override
    public Mono<ContactInfo> getPrimaryContact(String contactableType, UUID contactableId, String contactType) {
        log.debug("Fetching primary {} contact for {}: {}", contactType, contactableType, contactableId);
        return contactInfoRepository.findPrimaryByContactableTypeAndContactableIdAndContactType(
                contactableType, contactableId, contactType);
    }
}
