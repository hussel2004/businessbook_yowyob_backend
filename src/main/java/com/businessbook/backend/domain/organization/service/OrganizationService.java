package com.businessbook.backend.domain.organization.service;

import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.actor.port.out.KernelActorSyncPort;
import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.model.ContactInfo;
import com.businessbook.backend.domain.contact.port.out.AddressRepository;
import com.businessbook.backend.domain.contact.port.out.ContactInfoRepository;
import com.businessbook.backend.domain.organization.model.Agency;
import com.businessbook.backend.domain.organization.model.OpeningHours;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.in.AgencyUseCase;
import com.businessbook.backend.domain.organization.port.in.CreateOrganizationUseCase;
import com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase;
import com.businessbook.backend.domain.organization.port.in.SearchOrganizationsUseCase;
import com.businessbook.backend.domain.organization.port.in.UpdateOrganizationUseCase;
import com.businessbook.backend.domain.organization.port.out.AgencyRepository;
import com.businessbook.backend.domain.organization.port.out.OpeningHoursRepository;
import com.businessbook.backend.domain.organization.port.out.OrganizationMemberRepository;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Service implementing organization-related use cases.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationService implements
        CreateOrganizationUseCase,
        GetOrganizationUseCase,
        UpdateOrganizationUseCase,
        AgencyUseCase,
        SearchOrganizationsUseCase {

    private final OrganizationRepository organizationRepository;
    private final AgencyRepository agencyRepository;
    private final OpeningHoursRepository openingHoursRepository;
    private final ActorRepository actorRepository;
    private final OrganizationMemberRepository memberRepository;
    private final AddressRepository addressRepository;
    private final ContactInfoRepository contactInfoRepository;
    private final KernelActorSyncPort kernelSyncPort;

    // ==================== CreateOrganizationUseCase ====================

    @Override
    public Mono<Organization> createOrganization(UUID ownerId, Organization organization) {
        // Business owners can now create unlimited organizations
        String slug = generateSlug(organization.getLongName());
        return ensureUniqueSlug(slug)
                .flatMap(uniqueSlug -> {
                    organization.setOwnerId(ownerId);
                    organization.setSlug(uniqueSlug);
                    organization.setStatus("pending");
                    organization.setIsVerified(false);
                    organization.setIsFeatured(false);
                    organization.setProfileCompletionPct(calculateProfileCompletion(organization));
                    organization.setCreatedAt(Instant.now());
                    organization.setUpdatedAt(Instant.now());

                    log.info("Creating organization '{}' with slug '{}' for owner {}",
                            organization.getLongName(), uniqueSlug, ownerId);

                    return organizationRepository.save(organization)
                            .flatMap(savedOrg -> saveContacts(savedOrg, organization.getContacts()))
                            .flatMap(savedOrg -> syncOrgToKernel(ownerId, savedOrg)
                                    .onErrorResume(e -> {
                                        // Le sync kernel peut échouer pour des raisons transitoires côté
                                        // kernel (ex. BUSINESS_ACTOR_NOT_APPROVED tant que l'actor n'est
                                        // pas approuvé) — l'organisation reste valide localement (status
                                        // "pending", kernelOrgId null) et sera resynchronisée plus tard par
                                        // syncPendingOrganizations (appelé à chaque GET /api/auth/me). Ne
                                        // pas faire échouer toute la création pour un problème de sync.
                                        log.error("Kernel sync failed for new org {} (owner {}) — org kept locally, will retry: {}",
                                                savedOrg.getId(), ownerId, e.getMessage());
                                        return Mono.just(savedOrg);
                                    }));
                });
    }

    // ==================== GetOrganizationUseCase ====================

    @Override
    public Mono<Organization> getById(UUID id) {
        return organizationRepository.findById(id)
                .filter(org -> org.getDeletedAt() == null)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .flatMap(this::enrichOrganization);
    }

    @Override
    public Mono<Organization> getBySlug(String slug) {
        return organizationRepository.findBySlug(slug)
                .filter(org -> org.getDeletedAt() == null)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + slug)))
                .flatMap(this::enrichOrganization);
    }

    @Override
    public Flux<Organization> getByOwnerId(UUID ownerId) {
        return organizationRepository.findByOwnerId(ownerId)
                .filter(org -> org.getDeletedAt() == null)
                .flatMap(this::enrichOrganization);
    }

    @Override
    public Flux<Organization> getAll() {
        // Admin can see deleted? Maybe. For now returning all active/inactive but not
        // soft deleted?
        // Admin usually wants to see everything unless archived is separate.
        // Repository findAll likely returns everything including soft deleted if not
        // filtered.
        // If soft delete logic is in WHERE not in DB, I get all rows.
        // Usually findAll returns everything.
        return organizationRepository.findAll();
    }

    @Override
    public Mono<Long> countByOwnerId(UUID ownerId) {
        return organizationRepository.countByOwnerId(ownerId);
    }

    // ==================== UpdateOrganizationUseCase ====================

    @Override
    public Mono<Organization> updateOrganization(UUID id, UUID requesterId, Organization update) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .filter(org -> org.getDeletedAt() == null)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .flatMap(existing -> checkCanEdit(existing, requesterId))
                .flatMap(existing -> {
                    // Update allowed fields
                    if (update.getLongName() != null) {
                        existing.setLongName(update.getLongName());
                    }
                    if (update.getShortName() != null) {
                        existing.setShortName(update.getShortName());
                    }
                    if (update.getTagline() != null) {
                        existing.setTagline(update.getTagline());
                    }
                    if (update.getDescription() != null) {
                        existing.setDescription(update.getDescription());
                    }
                    if (update.getLogoUrl() != null) {
                        existing.setLogoUrl(update.getLogoUrl());
                    }
                    if (update.getLogoThumbnailUrl() != null) {
                        existing.setLogoThumbnailUrl(update.getLogoThumbnailUrl());
                    }
                    if (update.getCoverImageUrl() != null) {
                        existing.setCoverImageUrl(update.getCoverImageUrl());
                    }
                    if (update.getLegalForm() != null) {
                        existing.setLegalForm(update.getLegalForm());
                    }
                    if (update.getRegistrationNumber() != null) {
                        existing.setRegistrationNumber(update.getRegistrationNumber());
                    }
                    if (update.getTaxNumber() != null) {
                        existing.setTaxNumber(update.getTaxNumber());
                    }
                    if (update.getYearFounded() != null) {
                        existing.setYearFounded(update.getYearFounded());
                    }
                    if (update.getEmployeeCountRange() != null) {
                        existing.setEmployeeCountRange(update.getEmployeeCountRange());
                    }
                    if (update.getAnnualRevenueRange() != null) {
                        existing.setAnnualRevenueRange(update.getAnnualRevenueRange());
                    }
                    if (update.getCapital() != null) {
                        existing.setCapital(update.getCapital());
                    }
                    if (update.getWebsiteUrl() != null) {
                        existing.setWebsiteUrl(update.getWebsiteUrl());
                    }
                    if (update.getSpokenLanguages() != null) {
                        existing.setSpokenLanguages(update.getSpokenLanguages());
                    }
                    if (update.getAcceptedPaymentMethods() != null) {
                        existing.setAcceptedPaymentMethods(update.getAcceptedPaymentMethods());
                    }
                    if (update.getKeywords() != null) {
                        existing.setKeywords(update.getKeywords());
                    }

                    existing.setProfileCompletionPct(calculateProfileCompletion(existing));
                    existing.setUpdatedAt(Instant.now());

                    log.info("Updating organization '{}' ({})", existing.getLongName(), id);

                    return organizationRepository.save(existing)
                            .flatMap(saved -> updateContacts(saved, update.getContacts()));
                });
    }

    @Override
    public Mono<Void> deleteOrganization(UUID id, UUID requesterId) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .flatMap(existing -> checkOwnership(existing, requesterId))
                .flatMap(existing -> {
                    log.info("Soft-deleting organization '{}' ({})", existing.getLongName(), id);
                    Mono<Void> kernelDelete = Mono.empty();
                    if (existing.getKernelOrgId() != null) {
                        kernelDelete = kernelSyncPort.deleteOrganization(existing.getKernelOrgId())
                                .onErrorResume(e -> {
                                    log.warn("Kernel delete failed for org {}: {}", existing.getKernelOrgId(), e.getMessage());
                                    return Mono.empty();
                                });
                    }
                    return organizationRepository.softDelete(id).then(kernelDelete);
                });
    }

    @Override
    public Mono<Organization> updateStatus(UUID id, String status) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .flatMap(org -> {
                    org.setStatus(status);
                    org.setUpdatedAt(Instant.now());
                    return organizationRepository.save(org);
                });
    }

    @Override
    public Mono<Organization> verify(UUID id) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .flatMap(org -> {
                    org.setIsVerified(true);
                    if (!"suspended".equals(org.getStatus())) {
                        org.setStatus("active");
                    }
                    org.setVerifiedAt(Instant.now());
                    org.setUpdatedAt(Instant.now());
                    return organizationRepository.save(org);
                });
    }

    @Override
    public Mono<Organization> unverify(UUID id) {
        return organizationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + id)))
                .flatMap(org -> {
                    org.setIsVerified(false);
                    org.setVerifiedAt(null);
                    org.setUpdatedAt(Instant.now());
                    return organizationRepository.save(org);
                });
    }

    // ==================== AgencyUseCase ====================

    @Override
    public Mono<Agency> getAgencyById(UUID agencyId) {
        return agencyRepository.findById(agencyId)
                .filter(agency -> agency.getDeletedAt() == null)
                .switchIfEmpty(Mono.error(new NotFoundException("Agency not found: " + agencyId)))
                .flatMap(this::enrichAgency);
    }

    @Override
    public Flux<Agency> getAgenciesByOrganizationId(UUID organizationId) {
        return agencyRepository.findByOrganizationId(organizationId)
                .filter(agency -> agency.getDeletedAt() == null)
                .flatMap(this::enrichAgency);
    }

    @Override
    public Mono<Agency> createAgency(UUID organizationId, UUID requesterId, Agency agency) {
        return organizationRepository.findById(organizationId)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found: " + organizationId)))
                .flatMap(org -> checkCanEdit(org, requesterId))
                .flatMap(org -> {
                    String slug = generateSlug(agency.getName());
                    return ensureUniqueAgencySlug(organizationId, slug)
                            .flatMap(uniqueSlug -> {
                                agency.setOrganizationId(organizationId);
                                agency.setSlug(uniqueSlug);
                                agency.setIsActive(true);
                                agency.setIsPublic(true);
                                agency.setCreatedAt(Instant.now());
                                agency.setUpdatedAt(Instant.now());

                                log.info("Creating agency '{}' for organization {}", agency.getName(), organizationId);

                                return agencyRepository.save(agency)
                                        .flatMap(savedAgency -> saveAgencyAddressAndContacts(savedAgency,
                                                agency.getAddress(), agency.getContacts()));
                            });
                });
    }

    @Override
    public Mono<Agency> updateAgency(UUID agencyId, UUID requesterId, Agency update) {
        return agencyRepository.findById(agencyId)
                .switchIfEmpty(Mono.error(new NotFoundException("Agency not found: " + agencyId)))
                .flatMap(existing -> organizationRepository.findById(existing.getOrganizationId())
                        .flatMap(org -> checkCanEdit(org, requesterId))
                        .thenReturn(existing))
                .flatMap(existing -> {
                    if (update.getName() != null) {
                        existing.setName(update.getName());
                    }
                    if (update.getDescription() != null) {
                        existing.setDescription(update.getDescription());
                    }
                    if (update.getAgencyType() != null) {
                        existing.setAgencyType(update.getAgencyType());
                    }
                    if (update.getIsHeadquarters() != null) {
                        existing.setIsHeadquarters(update.getIsHeadquarters());
                    }
                    // Note: city, neighborhood, lat, lng moved to Address - updated via
                    // saveAgencyAddressAndContacts
                    if (update.getLogoUrl() != null) {
                        existing.setLogoUrl(update.getLogoUrl());
                    }
                    if (update.getCoverImageUrl() != null) {
                        existing.setCoverImageUrl(update.getCoverImageUrl());
                    }
                    if (update.getIsActive() != null) {
                        existing.setIsActive(update.getIsActive());
                    }
                    if (update.getIsPublic() != null) {
                        existing.setIsPublic(update.getIsPublic());
                    }

                    existing.setUpdatedAt(Instant.now());

                    return agencyRepository.save(existing)
                            .flatMap(saved -> updateAgencyAddressAndContacts(saved, update.getAddress(),
                                    update.getContacts()));
                });
    }

    @Override
    public Mono<Void> deleteAgency(UUID agencyId, UUID requesterId) {
        return agencyRepository.findById(agencyId)
                .switchIfEmpty(Mono.error(new NotFoundException("Agency not found: " + agencyId)))
                .flatMap(existing -> organizationRepository.findById(existing.getOrganizationId())
                        .flatMap(org -> checkCanEdit(org, requesterId))
                        .thenReturn(existing))
                .flatMap(existing -> {
                    log.info("Soft-deleting agency '{}' ({})", existing.getName(), agencyId);
                    return agencyRepository.softDelete(agencyId);
                });
    }

    @Override
    public Flux<OpeningHours> getOpeningHours(UUID agencyId) {
        return openingHoursRepository.findByAgencyId(agencyId);
    }

    @Override
    public Flux<OpeningHours> setOpeningHours(UUID agencyId, UUID requesterId, List<OpeningHours> openingHours) {
        return agencyRepository.findById(agencyId)
                .switchIfEmpty(Mono.error(new NotFoundException("Agency not found: " + agencyId)))
                .flatMap(agency -> organizationRepository.findById(agency.getOrganizationId())
                        .flatMap(org -> checkCanEdit(org, requesterId))
                        .thenReturn(agency))
                .flatMapMany(agency ->
                // Delete existing hours and save new ones
                openingHoursRepository.deleteByAgencyId(agencyId)
                        .thenMany(Flux.fromIterable(openingHours)
                                .map(hours -> {
                                    hours.setAgencyId(agencyId);
                                    return hours;
                                })
                                .flatMap(openingHoursRepository::save)));
    }

    // ==================== SearchOrganizationsUseCase ====================

    @Override
    public Flux<Organization> searchOrganizations(
            com.businessbook.backend.domain.search.model.SearchOrganizationCriteria criteria) {
        return organizationRepository.search(criteria)
                // flatMapSequential : l'ordre du classement (mise en avant, distance, note) doit être conservé
                .flatMapSequential(this::enrichOrganization);
    }

    public Flux<Organization> findSimilar(UUID organizationId, int limit) {
        return organizationRepository.findSimilar(organizationId, limit);
    }

    @Override
    public Mono<Long> countSearchOrganizations(
            com.businessbook.backend.domain.search.model.SearchOrganizationCriteria criteria) {
        return organizationRepository.countSearch(criteria);
    }

    @Override
    public Mono<Void> importFromKernel(UUID actorId) {
        return actorRepository.findById(actorId)
                .filter(actor -> actor.getKernelBusinessActorId() != null)
                .flatMapMany(actor -> kernelSyncPort.listOrganizations(actor.getKernelBusinessActorId())
                        .flatMap(snapshot -> organizationRepository.findByKernelOrgId(snapshot.kernelOrgId())
                                .hasElement()
                                .flatMap(exists -> {
                                    if (exists) return Mono.empty();
                                    Organization org = new Organization();
                                    org.setLongName(snapshot.longName());
                                    org.setShortName(snapshot.shortName());
                                    org.setCode(snapshot.code());
                                    org.setOwnerId(actorId);
                                    org.setStatus("active");
                                    org.setIsVerified(false);
                                    org.setIsFeatured(false);
                                    org.setKernelOrgId(snapshot.kernelOrgId());
                                    org.setCreatedAt(Instant.now());
                                    org.setUpdatedAt(Instant.now());
                                    String slug = generateSlug(snapshot.longName());
                                    return ensureUniqueSlug(slug).flatMap(uniqueSlug -> {
                                        org.setSlug(uniqueSlug);
                                        org.setProfileCompletionPct(calculateProfileCompletion(org));
                                        log.info("Importing kernel org {} ('{}') for actor {}",
                                                snapshot.kernelOrgId(), snapshot.longName(), actorId);
                                        return organizationRepository.save(org);
                                    });
                                })))
                .then()
                .onErrorResume(e -> {
                    log.warn("Kernel org import failed for actor {}: {}", actorId, e.getMessage());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Void> syncPendingOrganizations(UUID ownerId) {
        return organizationRepository.findByOwnerId(ownerId)
                .filter(org -> org.getKernelOrgId() == null && org.getDeletedAt() == null)
                .flatMap(org -> syncOrgToKernel(ownerId, org)
                        .onErrorResume(e -> {
                            log.error("Failed to sync org {} to kernel: {}", org.getId(), e.getMessage());
                            return Mono.just(org);
                        }))
                .then();
    }

    // ==================== Helper Methods ====================

    private Mono<Organization> syncOrgToKernel(UUID ownerId, Organization savedOrg) {
        return actorRepository.findById(ownerId)
                .flatMap(actor -> {
                    if (actor.getKernelBusinessActorId() == null) {
                        log.warn("Actor {} has no kernelBusinessActorId — skipping kernel org sync for org {}",
                                ownerId, savedOrg.getId());
                        return Mono.just(savedOrg);
                    }
                    String code = savedOrg.getCode() != null ? savedOrg.getCode() : deriveCode(savedOrg);
                    String shortName = savedOrg.getShortName() != null ? savedOrg.getShortName() : savedOrg.getLongName();
                    return kernelSyncPort.registerOrganization(
                                    actor.getKernelBusinessActorId(), code, savedOrg.getLongName(), shortName)
                            .flatMap(kernelOrgId -> {
                                savedOrg.setKernelOrgId(kernelOrgId);
                                savedOrg.setUpdatedAt(Instant.now());
                                return organizationRepository.save(savedOrg);
                            });
                })
                .defaultIfEmpty(savedOrg);
    }

    private String deriveCode(Organization org) {
        String base = org.getSlug() != null ? org.getSlug() : org.getLongName();
        String clean = base.toUpperCase().replaceAll("[^A-Z0-9]", "");
        return clean.isEmpty() ? "ORG" : clean.substring(0, Math.min(10, clean.length()));
    }

    private Mono<Organization> checkOwnership(Organization organization, UUID requesterId) {
        if (!organization.getOwnerId().equals(requesterId)) {
            return Mono.error(new ForbiddenException("You don't have permission to perform this action"));
        }
        return Mono.just(organization);
    }

    private Mono<Organization> checkCanEdit(Organization organization, UUID requesterId) {
        if (organization.getOwnerId().equals(requesterId)) {
            return Mono.just(organization);
        }

        // requesterId est déjà un identifiant d'acteur, pas d'utilisateur
        return memberRepository.findByOrganizationIdAndActorId(organization.getId(), requesterId)
                .filter(member -> Boolean.TRUE.equals(member.getCanEdit()) && member.isActive())
                .map(member -> organization)
                .switchIfEmpty(
                        Mono.error(new ForbiddenException("You don't have permission to modify this organization")));
    }

    private String generateSlug(String name) {
        if (name == null || name.isBlank()) {
            return UUID.randomUUID().toString().substring(0, 8);
        }

        // Normalize and convert to lowercase
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("[\\p{InCombiningDiacriticalMarks}]", "")
                .toLowerCase(Locale.ROOT);

        // Replace non-alphanumeric characters with hyphens
        String slug = normalized.replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "")
                .replaceAll("-+", "-");

        // Limit length
        if (slug.length() > 100) {
            slug = slug.substring(0, 100);
        }

        return slug.isEmpty() ? UUID.randomUUID().toString().substring(0, 8) : slug;
    }

    private Mono<String> ensureUniqueSlug(String slug) {
        return organizationRepository.existsBySlug(slug)
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        // Add random suffix to make unique
                        String uniqueSlug = slug + "-" + UUID.randomUUID().toString().substring(0, 4);
                        return ensureUniqueSlug(uniqueSlug);
                    }
                    return Mono.just(slug);
                });
    }

    private Mono<String> ensureUniqueAgencySlug(UUID organizationId, String slug) {
        return agencyRepository.existsByOrganizationIdAndSlug(organizationId, slug)
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        String uniqueSlug = slug + "-" + UUID.randomUUID().toString().substring(0, 4);
                        return ensureUniqueAgencySlug(organizationId, uniqueSlug);
                    }
                    return Mono.just(slug);
                });
    }

    private Integer calculateProfileCompletion(Organization org) {
        int score = 0;
        int maxScore = 10;

        if (org.getLongName() != null && !org.getLongName().isBlank())
            score++;
        if (org.getDescription() != null && !org.getDescription().isBlank())
            score++;
        if (org.getLogoUrl() != null)
            score++;
        if (org.getCoverImageUrl() != null)
            score++;
        if (org.getLegalForm() != null)
            score++;
        if (org.getYearFounded() != null)
            score++;
        if (org.getWebsiteUrl() != null)
            score++;
        if (org.getTagline() != null)
            score++;
        if (org.getEmployeeCountRange() != null)
            score++;
        if (org.getKeywords() != null)
            score++;

        return (score * 100) / maxScore;
    }

    // ==================== Private Helpers for Enrichment & Persistence
    // ====================

    private Mono<Organization> enrichOrganization(Organization org) {
        Mono<List<ContactInfo>> contactsMono = contactInfoRepository
                .findByContactableTypeAndContactableId("organization", org.getId())
                .collectList();

        return contactsMono.map(contacts -> {
            org.setContacts(contacts);
            return org;
        });
    }

    private Mono<Agency> enrichAgency(Agency agency) {
        Mono<java.util.Optional<Address>> addressMono = addressRepository
                .findByAddressableTypeAndAddressableId("agency", agency.getId())
                .next()
                .map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty());

        Mono<List<ContactInfo>> contactsMono = contactInfoRepository
                .findByContactableTypeAndContactableId("agency", agency.getId())
                .collectList();

        return Mono.zip(addressMono, contactsMono)
                .map(tuple -> {
                    tuple.getT1().ifPresent(agency::setAddress);
                    agency.setContacts(tuple.getT2());
                    return agency;
                });
    }

    private Mono<Organization> saveContacts(Organization org, List<ContactInfo> contacts) {
        Mono<Void> contactsMono = Mono.empty();
        if (contacts != null && !contacts.isEmpty()) {
            contacts.forEach(c -> {
                c.setContactableId(org.getId());
                c.setContactableType("organization");
            });
            contactsMono = Flux.fromIterable(contacts).flatMap(contactInfoRepository::save).then();
        }

        return contactsMono.thenReturn(org)
                .flatMap(x -> {
                    if (contacts != null)
                        org.setContacts(contacts);
                    return Mono.just(org);
                });
    }

    private Mono<Organization> updateContacts(Organization org, List<ContactInfo> contactsUpdate) {
        Mono<Void> contactsMono = Mono.empty();
        if (contactsUpdate != null) {
            contactsMono = contactInfoRepository.deleteByContactableTypeAndContactableId("organization", org.getId())
                    .then(Flux.fromIterable(contactsUpdate)
                            .flatMap(c -> {
                                c.setId(null);
                                c.setContactableId(org.getId());
                                c.setContactableType("organization");
                                return contactInfoRepository.save(c);
                            }).then());
        }

        return contactsMono.then(enrichOrganization(org));
    }

    private Mono<Agency> saveAgencyAddressAndContacts(Agency agency, Address address, List<ContactInfo> contacts) {
        Mono<Void> addressMono = Mono.empty();
        if (address != null) {
            address.setAddressableId(agency.getId());
            address.setAddressableType("agency");
            addressMono = addressRepository.save(address).then();
        }

        Mono<Void> contactsMono = Mono.empty();
        if (contacts != null && !contacts.isEmpty()) {
            contacts.forEach(c -> {
                c.setContactableId(agency.getId());
                c.setContactableType("agency");
            });
            contactsMono = Flux.fromIterable(contacts).flatMap(contactInfoRepository::save).then();
        }

        return Mono.when(addressMono, contactsMono).thenReturn(agency)
                .doOnNext(b -> {
                    if (address != null)
                        b.setAddress(address);
                    if (contacts != null)
                        b.setContacts(contacts);
                });
    }

    private Mono<Agency> updateAgencyAddressAndContacts(Agency agency, Address addressUpdate,
            List<ContactInfo> contactsUpdate) {
        Mono<Void> addressMono = Mono.empty();
        if (addressUpdate != null) {
            addressMono = addressRepository.deleteByAddressableTypeAndAddressableId("agency", agency.getId())
                    .then(Mono.defer(() -> {
                        addressUpdate.setAddressableId(agency.getId());
                        addressUpdate.setAddressableType("agency");
                        addressUpdate.setId(null);
                        return addressRepository.save(addressUpdate);
                    })).then();
        }

        Mono<Void> contactsMono = Mono.empty();
        if (contactsUpdate != null) {
            contactsMono = contactInfoRepository.deleteByContactableTypeAndContactableId("agency", agency.getId())
                    .then(Flux.fromIterable(contactsUpdate)
                            .flatMap(c -> {
                                c.setId(null);
                                c.setContactableId(agency.getId());
                                c.setContactableType("agency");
                                return contactInfoRepository.save(c);
                            }).then());
        }

        return Mono.when(addressMono, contactsMono).then(enrichAgency(agency));
    }
}
