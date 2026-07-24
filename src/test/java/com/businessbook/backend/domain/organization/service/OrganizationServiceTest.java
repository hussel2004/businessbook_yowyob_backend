package com.businessbook.backend.domain.organization.service;

import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.*;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.actor.port.out.KernelActorSyncPort;
import com.businessbook.backend.domain.contact.port.out.AddressRepository;
import com.businessbook.backend.domain.contact.port.out.ContactInfoRepository;
import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class OrganizationServiceTest {

        @Mock
        private OrganizationRepository organizationRepository;
        @Mock
        private AgencyRepository agencyRepository;
        @Mock
        private OpeningHoursRepository openingHoursRepository;
        @Mock
        private ActorRepository actorRepository;
        @Mock
        private OrganizationMemberRepository memberRepository;
        @Mock
        private AddressRepository addressRepository;
        @Mock
        private ContactInfoRepository contactInfoRepository;
        @Mock
        private KernelActorSyncPort kernelSyncPort;

        @InjectMocks
        private OrganizationService organizationService;

        @Test
        void createOrganization_Success() {
                UUID ownerId = UUID.randomUUID();
                Organization org = new Organization();
                org.setLongName("Test Corp");

                lenient().when(organizationRepository.countByOwnerId(ownerId)).thenReturn(Mono.just(0L));
                when(organizationRepository.existsBySlug(anyString())).thenReturn(Mono.just(false));
                when(organizationRepository.save(any(Organization.class))).thenAnswer(invocation -> {
                        Organization saved = invocation.getArgument(0);
                        saved.setId(UUID.randomUUID());
                        return Mono.just(saved);
                });
                // syncOrgToKernel falls back gracefully when actor not found
                when(actorRepository.findById(ownerId)).thenReturn(Mono.empty());

                StepVerifier.create(organizationService.createOrganization(ownerId, org))
                                .expectNextMatches(savedOrg -> savedOrg.getId() != null &&
                                                savedOrg.getSlug() != null &&
                                                "pending".equals(savedOrg.getStatus()) &&
                                                savedOrg.getOwnerId().equals(ownerId))
                                .verifyComplete();
        }

        @Test
        void getById_Success() {
                UUID orgId = UUID.randomUUID();
                Organization org = new Organization();
                org.setId(orgId);
                org.setLongName("Test Corp");

                when(organizationRepository.findById(orgId)).thenReturn(Mono.just(org));
                when(contactInfoRepository.findByContactableTypeAndContactableId(anyString(), any(UUID.class)))
                                .thenReturn(reactor.core.publisher.Flux.empty());

                StepVerifier.create(organizationService.getById(orgId))
                                .expectNextMatches(found -> found.getId().equals(orgId))
                                .verifyComplete();
        }

        @Test
        void getById_NotFound() {
                UUID orgId = UUID.randomUUID();
                when(organizationRepository.findById(orgId)).thenReturn(Mono.empty());

                StepVerifier.create(organizationService.getById(orgId))
                                .expectError(NotFoundException.class)
                                .verify();
        }

        @Test
        void getBySlug_Success() {
                String slug = "test-corp";
                Organization org = new Organization();
                org.setId(UUID.randomUUID());
                org.setSlug(slug);
                org.setLongName("Test Corp");

                when(organizationRepository.findBySlug(slug)).thenReturn(Mono.just(org));
                when(contactInfoRepository.findByContactableTypeAndContactableId(anyString(), any(UUID.class)))
                                .thenReturn(reactor.core.publisher.Flux.empty());

                StepVerifier.create(organizationService.getBySlug(slug))
                                .expectNextMatches(found -> slug.equals(found.getSlug()))
                                .verifyComplete();
        }

        @Test
        void getBySlug_NotFound() {
                when(organizationRepository.findBySlug("unknown")).thenReturn(Mono.empty());

                StepVerifier.create(organizationService.getBySlug("unknown"))
                                .expectError(NotFoundException.class)
                                .verify();
        }

        @Test
        void deleteOrganization_Success() {
                UUID orgId = UUID.randomUUID();
                UUID ownerId = UUID.randomUUID();
                Organization org = new Organization();
                org.setId(orgId);
                org.setOwnerId(ownerId);

                when(organizationRepository.findById(orgId)).thenReturn(Mono.just(org));
                when(organizationRepository.softDelete(orgId)).thenReturn(Mono.empty());

                StepVerifier.create(organizationService.deleteOrganization(orgId, ownerId))
                                .verifyComplete();

                verify(organizationRepository).softDelete(orgId);
        }

        @Test
        void deleteOrganization_Forbidden() {
                UUID orgId = UUID.randomUUID();
                UUID ownerId = UUID.randomUUID();
                UUID otherUserId = UUID.randomUUID();
                Organization org = new Organization();
                org.setId(orgId);
                org.setOwnerId(ownerId);

                when(organizationRepository.findById(orgId)).thenReturn(Mono.just(org));

                StepVerifier.create(organizationService.deleteOrganization(orgId, otherUserId))
                                .expectError(ForbiddenException.class)
                                .verify();
        }
}
