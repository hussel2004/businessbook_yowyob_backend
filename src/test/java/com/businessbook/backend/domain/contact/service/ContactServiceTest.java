package com.businessbook.backend.domain.contact.service;

import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.contact.port.in.AddressUseCase.CreateAddressCommand;
import com.businessbook.backend.domain.contact.port.in.ContactInfoUseCase.CreateContactCommand;
import com.businessbook.backend.domain.contact.port.out.AddressRepository;
import com.businessbook.backend.domain.contact.port.out.ContactInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    @Mock
    private AddressRepository addressRepository;
    @Mock
    private ContactInfoRepository contactInfoRepository;

    private ContactService contactService;

    @BeforeEach
    void setUp() {
        contactService = new ContactService(addressRepository, contactInfoRepository);
    }

    @Test
    void createAddress_shouldSave() {
        CreateAddressCommand command = new CreateAddressCommand(
                "ORGANIZATION", UUID.randomUUID(), "main", "HQ", "Street 1", null, null, "City", null, null, null, "CM",
                null, null, null, null, true, true);

        Address address = Address.builder()
                .id(UUID.randomUUID())
                .streetLine1("Street 1")
                .build();

        when(addressRepository.clearDefaultForEntity(anyString(), any(UUID.class))).thenReturn(Mono.empty());
        when(addressRepository.save(any(Address.class))).thenReturn(Mono.just(address));

        StepVerifier.create(contactService.createAddress(command))
                .expectNext(address)
                .verifyComplete();
    }

    @Test
    void getAddresses_shouldReturnFlux() {
        Address addr1 = Address.builder().id(UUID.randomUUID()).build();
        when(addressRepository.findByAddressableTypeAndAddressableId(anyString(), any(UUID.class)))
                .thenReturn(Flux.just(addr1));

        StepVerifier.create(contactService.getAddresses("ORGANIZATION", UUID.randomUUID()))
                .expectNext(addr1)
                .verifyComplete();
    }

    @Test
    void createContact_shouldSave() {
        CreateContactCommand command = new CreateContactCommand(
                "ORGANIZATION", UUID.randomUUID(), "PHONE", "Work", "123456", true, true);

        ContactInfo contact = ContactInfo.builder()
                .id(UUID.randomUUID())
                .value("123456")
                .build();

        when(contactInfoRepository.clearPrimaryForEntityAndType(anyString(), any(UUID.class), anyString()))
                .thenReturn(Mono.empty());
        when(contactInfoRepository.countByContactableTypeAndContactableId(anyString(), any(UUID.class)))
                .thenReturn(Mono.just(0L));
        when(contactInfoRepository.save(any(ContactInfo.class))).thenReturn(Mono.just(contact));

        StepVerifier.create(contactService.createContact(command))
                .expectNext(contact)
                .verifyComplete();
    }

    @Test
    void getContacts_shouldReturnFlux() {
        ContactInfo c1 = ContactInfo.builder().id(UUID.randomUUID()).build();
        when(contactInfoRepository.findByContactableTypeAndContactableId(anyString(), any(UUID.class)))
                .thenReturn(Flux.just(c1));

        StepVerifier.create(contactService.getContacts("ORGANIZATION", UUID.randomUUID()))
                .expectNext(c1)
                .verifyComplete();
    }
}
