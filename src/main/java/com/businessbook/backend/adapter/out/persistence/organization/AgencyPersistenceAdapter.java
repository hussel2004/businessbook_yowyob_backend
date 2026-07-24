package com.businessbook.backend.adapter.out.persistence.organization;

import com.businessbook.backend.domain.organization.model.Agency;
import com.businessbook.backend.domain.organization.port.out.AgencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter implementing the BranchRepository port.
 */
@Component
@RequiredArgsConstructor
public class AgencyPersistenceAdapter implements AgencyRepository {

    private final AgencyR2dbcRepository repository;
    private final AgencyMapper mapper;
    private final OpeningHoursR2dbcRepository openingHoursRepository;
    private final OpeningHoursMapper openingHoursMapper;

    @Override
    public Mono<Agency> findById(UUID id) {
        return repository.findById(id)
                .flatMap(this::enrichWithHours);
    }

    @Override
    public Mono<Agency> findByOrganizationIdAndSlug(UUID organizationId, String slug) {
        return repository.findByOrganizationIdAndSlug(organizationId, slug)
                .flatMap(this::enrichWithHours);
    }

    @Override
    public Flux<Agency> findByOrganizationId(UUID organizationId) {
        return repository.findByOrganizationId(organizationId)
                .flatMap(this::enrichWithHours);
    }

    @Override
    public Mono<Boolean> existsByOrganizationIdAndSlug(UUID organizationId, String slug) {
        return repository.existsByOrganizationIdAndSlug(organizationId, slug);
    }

    @Override
    public Mono<Agency> save(Agency agency) {
        AgencyEntity entity = mapper.toEntity(agency);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        entity.setUpdatedAt(Instant.now());
        return repository.save(entity)
                .flatMap(this::enrichWithHours)
                .doOnError(e -> org.slf4j.LoggerFactory.getLogger(AgencyPersistenceAdapter.class)
                        .error("Error saving agency: ", e));
    }

    @Override
    public Mono<Void> softDelete(UUID id) {
        Instant now = Instant.now();
        return repository.softDelete(id, now, now)
                .doOnError(e -> org.slf4j.LoggerFactory.getLogger(AgencyPersistenceAdapter.class)
                        .error("Error soft deleting agency: ", e));
    }

    private Mono<Agency> enrichWithHours(AgencyEntity entity) {
        return openingHoursRepository.findByAgencyId(entity.getId())
                .map(openingHoursMapper::toDomain)
                .collectList()
                .map(hours -> {
                    Agency agency = mapper.toDomain(entity);
                    if (agency != null) {
                        agency.setOpeningHours(hours);
                    }
                    return agency;
                })
                .doOnError(e -> org.slf4j.LoggerFactory.getLogger(AgencyPersistenceAdapter.class)
                        .error("Error enriching agency with hours: ", e));
    }
}
