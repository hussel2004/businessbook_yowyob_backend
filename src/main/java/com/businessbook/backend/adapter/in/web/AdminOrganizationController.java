package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.application.admin.AdminQueries;
import com.businessbook.backend.application.admin.AdminQueries.Entreprise;
import com.businessbook.backend.application.admin.ModerationService;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/organizations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BUSINESSBOOK_PLATFORM_ADMIN') or hasRole('BUSINESSBOOK_PLATFORM_SUPER_ADMIN')")
@Tag(name = "Admin", description = "Administration endpoints")
public class AdminOrganizationController {

    private static final int JOURS_PAR_DEFAUT = 30;

    private final AdminQueries queries;
    private final ModerationService moderation;

    public record SuspendRequest(String reason) {
    }

    public record BoostRequest(Integer days) {
    }

    @GetMapping
    @Operation(summary = "List organizations")
    public Mono<PageResponse<Entreprise>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean verified,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return queries.entreprises(search, status, verified, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an organization")
    public Mono<Entreprise> get(@PathVariable UUID id) {
        return queries.entreprise(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Entreprise introuvable")));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend an organization", description = "It disappears from every public page")
    public Mono<Entreprise> suspend(@PathVariable UUID id, @RequestBody SuspendRequest request) {
        return moderation.suspendreEntreprise(id, request.reason()).then(get(id));
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactivate an organization")
    public Mono<Entreprise> reactivate(@PathVariable UUID id) {
        return moderation.reactiverEntreprise(id).then(get(id));
    }

    @PostMapping("/{id}/verify")
    @Operation(summary = "Grant the verified badge")
    public Mono<Entreprise> verify(@PathVariable UUID id) {
        return moderation.verifierEntreprise(id).then(get(id));
    }

    @DeleteMapping("/{id}/verify")
    @Operation(summary = "Remove the verified badge")
    public Mono<Entreprise> unverify(@PathVariable UUID id) {
        return moderation.retirerVerification(id).then(get(id));
    }

    @PostMapping("/{id}/boost")
    @Operation(summary = "Offer a boost", description = "Extends the current one if any")
    public Mono<Entreprise> boost(@PathVariable UUID id, @RequestBody BoostRequest request) {
        return moderation.mettreEnAvant(id, request.days() == null ? JOURS_PAR_DEFAUT : request.days()).then(get(id));
    }
}
