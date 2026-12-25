package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.AwardRequest;
import com.businessbook.backend.adapter.in.web.dto.AwardResponse;
import com.businessbook.backend.adapter.out.persistence.organization.AwardEntity;
import com.businessbook.backend.adapter.out.persistence.organization.AwardR2dbcRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * REST controller for organization award endpoints.
 */
@RestController
@RequestMapping("/api/organizations/{organizationId}/awards")
@RequiredArgsConstructor
@Tag(name = "Awards", description = "Organization awards/rewards management")
public class AwardController {

    private final AwardR2dbcRepository awardRepository;

    /**
     * Get all awards for an organization.
     * GET /api/organizations/{organizationId}/awards
     */
    @GetMapping
    @Operation(summary = "Get awards", description = "Get all awards for an organization")
    public Flux<AwardResponse> getAwards(@PathVariable UUID organizationId) {
        return awardRepository.findByOrganizationIdOrderByDisplayOrderAsc(organizationId)
                .map(this::toResponse);
    }

    /**
     * Create a new award.
     * POST /api/organizations/{organizationId}/awards
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create award", description = "Create a new award for an organization")
    public Mono<AwardResponse> createAward(
            @PathVariable UUID organizationId,
            @Valid @RequestBody AwardRequest request) {

        return awardRepository.save(AwardEntity.builder()
                            .id(UUID.randomUUID())
                            .isNew(true)
                            .organizationId(organizationId)
                            .name(request.name())
                            .year(request.year())
                            .description(request.description())
                            .imageUrl(request.imageUrl())
                            .displayOrder(request.displayOrder() != null ? request.displayOrder() : 0)
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build())
                .map(this::toResponse);
    }

    /**
     * Update an award.
     * PUT /api/organizations/{organizationId}/awards/{awardId}
     */
    @PutMapping("/{awardId}")
    @Operation(summary = "Update award", description = "Update an existing award")
    public Mono<AwardResponse> updateAward(
            @PathVariable UUID organizationId,
            @PathVariable UUID awardId,
            @Valid @RequestBody AwardRequest request) {

        return awardRepository.findById(awardId)
                .filter(award -> organizationId.equals(award.getOrganizationId()))
                .switchIfEmpty(Mono.error(new NotFoundException("Award not found")))
                .flatMap(existing -> {
                    existing.setName(request.name());
                    existing.setYear(request.year());
                    existing.setDescription(request.description());
                    existing.setImageUrl(request.imageUrl());
                    if (request.displayOrder() != null) {
                        existing.setDisplayOrder(request.displayOrder());
                    }
                    existing.setUpdatedAt(Instant.now());
                    return awardRepository.save(existing);
                })
                .map(this::toResponse);
    }

    /**
     * Delete an award.
     * DELETE /api/organizations/{organizationId}/awards/{awardId}
     */
    @DeleteMapping("/{awardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete award", description = "Delete an award")
    public Mono<Void> deleteAward(
            @PathVariable UUID organizationId,
            @PathVariable UUID awardId) {

        return awardRepository.findById(awardId)
                .filter(award -> organizationId.equals(award.getOrganizationId()))
                .switchIfEmpty(Mono.error(new NotFoundException("Award not found")))
                .flatMap(awardRepository::delete);
    }

    private AwardResponse toResponse(AwardEntity entity) {
        return new AwardResponse(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getName(),
                entity.getYear(),
                entity.getDescription(),
                entity.getImageUrl(),
                entity.getDisplayOrder());
    }
}
