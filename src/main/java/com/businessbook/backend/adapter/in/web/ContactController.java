package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.contact.port.in.AddressUseCase;
import com.businessbook.backend.domain.contact.port.in.ContactInfoUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Contacts & Addresses", description = "Management of addresses and contact channels")
public class ContactController {

    private final AddressUseCase addressUseCase;
    private final ContactInfoUseCase contactInfoUseCase;

    // ============ Addresses ============

    @GetMapping("/organizations/{organizationId}/addresses")
    @Operation(summary = "List organization addresses")
    public Flux<AddressResponse> getOrganizationAddresses(@PathVariable UUID organizationId) {
        return addressUseCase.getAddresses("organization", organizationId)
                .map(this::toAddressResponse);
    }

    @PostMapping("/organizations/{organizationId}/addresses")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add address to organization")
    public Mono<AddressResponse> createOrganizationAddress(
            @PathVariable UUID organizationId,
            @RequestBody CreateAddressRequest request) {
        var command = new AddressUseCase.CreateAddressCommand(
                "organization", organizationId,
                request.addressType(), request.label(), request.streetLine1(), request.streetLine2(),
                request.neighborhood(), request.city(), request.stateProvince(), request.postalCode(),
                request.poBox(), request.countryCode(), request.latitude(), request.longitude(),
                request.landmark(), request.directions(), request.isDefault(), request.isPublic());
        return addressUseCase.createAddress(command)
                .map(this::toAddressResponse);
    }

    @GetMapping("/addresses/{id}")
    public Mono<AddressResponse> getAddress(@PathVariable UUID id) {
        return addressUseCase.getAddressById(id).map(this::toAddressResponse);
    }

    @PutMapping("/addresses/{id}")
    @PreAuthorize("isAuthenticated()")
    public Mono<AddressResponse> updateAddress(
            @PathVariable UUID id,
            @RequestBody UpdateAddressRequest request) {
        var command = new AddressUseCase.UpdateAddressCommand(
                request.addressType(), request.label(), request.streetLine1(), request.streetLine2(),
                request.neighborhood(), request.city(), request.stateProvince(), request.postalCode(),
                request.poBox(), request.countryCode(), request.latitude(), request.longitude(),
                request.landmark(), request.directions(), request.isDefault(), request.isPublic());
        return addressUseCase.updateAddress(id, command)
                .map(this::toAddressResponse);
    }

    @DeleteMapping("/addresses/{id}")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteAddress(@PathVariable UUID id) {
        return addressUseCase.deleteAddress(id);
    }

    // ============ Contact Info ============

    @GetMapping("/organizations/{organizationId}/contacts")
    @Operation(summary = "List organization contacts")
    public Flux<ContactInfoResponse> getOrganizationContacts(@PathVariable UUID organizationId) {
        return contactInfoUseCase.getContacts("organization", organizationId)
                .map(this::toContactResponse);
    }

    @PostMapping("/organizations/{organizationId}/contacts")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add contact to organization")
    public Mono<ContactInfoResponse> createOrganizationContact(
            @PathVariable UUID organizationId,
            @RequestBody CreateContactInfoRequest request) {
        var command = new ContactInfoUseCase.CreateContactCommand(
                "organization", organizationId,
                request.contactType(), request.label(), request.value(),
                request.isPrimary(), request.isPublic());
        return contactInfoUseCase.createContact(command)
                .map(this::toContactResponse);
    }

    @PutMapping("/contacts/{id}")
    @PreAuthorize("isAuthenticated()")
    public Mono<ContactInfoResponse> updateContact(
            @PathVariable UUID id,
            @RequestBody UpdateContactInfoRequest request) {
        var command = new ContactInfoUseCase.UpdateContactCommand(
                request.contactType(), request.label(), request.value(),
                request.isPrimary(), request.isPublic(), request.displayOrder());
        return contactInfoUseCase.updateContact(id, command)
                .map(this::toContactResponse);
    }

    @DeleteMapping("/contacts/{id}")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteContact(@PathVariable UUID id) {
        return contactInfoUseCase.deleteContact(id);
    }

    // ============ Mappers ============

    private AddressResponse toAddressResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getAddressableType(),
                address.getAddressableId(),
                address.getAddressType(),
                address.getLabel(),
                address.getStreetLine1(),
                address.getStreetLine2(),
                address.getNeighborhood(),
                address.getCity(),
                address.getStateProvince(),
                address.getPostalCode(),
                address.getPoBox(),
                address.getCountryCode(),
                address.getLatitude(),
                address.getLongitude(),
                address.getLandmark(),
                address.getDirections(),
                address.getIsDefault(),
                address.getIsPublic(),
                address.getFormattedAddress());
    }

    private ContactInfoResponse toContactResponse(ContactInfo contact) {
        return new ContactInfoResponse(
                contact.getId(),
                contact.getContactableType(),
                contact.getContactableId(),
                contact.getContactType(),
                contact.getLabel(),
                contact.getValue(),
                contact.getIsPrimary(),
                contact.getIsPublic(),
                contact.getIsVerified(),
                contact.getDisplayOrder());
    }
}
