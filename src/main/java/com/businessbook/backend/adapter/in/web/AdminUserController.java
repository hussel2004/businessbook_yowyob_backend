package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.application.admin.AdminQueries;
import com.businessbook.backend.application.admin.AdminQueries.Utilisateur;
import com.businessbook.backend.application.admin.ModerationService;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Utilisateurs vus depuis l'annuaire. Le compte lui-même (e-mail, mot de passe, permissions,
 * suppression) appartient au kernel : seule la participation à l'annuaire se modère ici.
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BUSINESSBOOK_PLATFORM_ADMIN') or hasRole('BUSINESSBOOK_PLATFORM_SUPER_ADMIN')")
@Tag(name = "Admin", description = "Administration endpoints")
public class AdminUserController {

    private final AdminQueries queries;
    private final ModerationService moderation;
    private final CurrentActor currentActor;

    public record SuspendRequest(String reason) {
    }

    @GetMapping
    @Operation(summary = "List users")
    public Mono<PageResponse<Utilisateur>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return queries.utilisateurs(search, role, status, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user")
    public Mono<Utilisateur> get(@PathVariable UUID id) {
        return queries.utilisateur(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Utilisateur introuvable")));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend a user", description = "The user can still read but every write is refused")
    public Mono<Utilisateur> suspend(@PathVariable UUID id, @RequestBody SuspendRequest request) {
        return currentActor.requireId()
                .flatMap(auteur -> moderation.suspendreUtilisateur(id, auteur, request.reason()))
                .then(get(id));
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactivate a user")
    public Mono<Utilisateur> reactivate(@PathVariable UUID id) {
        return moderation.reactiverUtilisateur(id).then(get(id));
    }
}
