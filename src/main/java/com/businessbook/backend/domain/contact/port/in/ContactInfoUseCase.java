package com.businessbook.backend.domain.contact.port.in;

import com.businessbook.backend.domain.contact.model.ContactInfo;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for contact info operations.
 */
public interface ContactInfoUseCase {

    /**
     * Get all contact info for a contactable entity.
     */
    Flux<ContactInfo> getContacts(String contactableType, UUID contactableId);

    /**
     * Get contact info by ID.
     */
    Mono<ContactInfo> getContactById(UUID id);

    /**
     * Create new contact info.
     */
    Mono<ContactInfo> createContact(CreateContactCommand command);

    /**
     * Update contact info.
     */
    Mono<ContactInfo> updateContact(UUID contactId, UpdateContactCommand command);

    /**
     * Delete contact info.
     */
    Mono<Void> deleteContact(UUID contactId);

    /**
     * Set a contact as primary for the entity.
     */
    Mono<Void> setPrimaryContact(String contactableType, UUID contactableId, UUID contactId);

    /**
     * Get primary contact of a specific type.
     */
    Mono<ContactInfo> getPrimaryContact(String contactableType, UUID contactableId, String contactType);

    /**
     * Command for creating contact info.
     */
    record CreateContactCommand(
            String contactableType,
            UUID contactableId,
            String contactType,
            String label,
            String value,
            Boolean isPrimary,
            Boolean isPublic) {
    }

    /**
     * Command for updating contact info.
     */
    record UpdateContactCommand(
            String contactType,
            String label,
            String value,
            Boolean isPrimary,
            Boolean isPublic,
            Integer displayOrder) {
    }
}
