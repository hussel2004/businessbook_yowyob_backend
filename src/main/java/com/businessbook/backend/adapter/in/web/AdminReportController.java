package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.application.admin.AdminQueries;
import com.businessbook.backend.application.admin.AdminQueries.Signalement;
import com.businessbook.backend.application.admin.ModerationService;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BUSINESSBOOK_PLATFORM_ADMIN') or hasRole('BUSINESSBOOK_PLATFORM_SUPER_ADMIN')")
@Tag(name = "Admin", description = "Administration endpoints")
public class AdminReportController {

    private final AdminQueries queries;
    private final ModerationService moderation;
    private final CurrentActor currentActor;

    public record ResolveRequest(@NotNull ModerationService.Decision action, String notes) {
    }

    @GetMapping
    @Operation(summary = "List reported reviews, pending first")
    public Mono<PageResponse<Signalement>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return queries.signalements(status, page, size);
    }

    @GetMapping("/count")
    @Operation(summary = "Count pending reports")
    public Mono<Map<String, Long>> count() {
        return queries.signalementsEnAttente().map(nombre -> Map.of("count", nombre));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a report")
    public Mono<Signalement> get(@PathVariable UUID id) {
        return queries.signalement(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Signalement introuvable")));
    }

    @PostMapping("/{id}/resolve")
    @Operation(summary = "Decide on a reported review",
            description = "DELETE hides it, WARN keeps it and warns the author, DISMISS puts it back online")
    public Mono<Signalement> resolve(@PathVariable UUID id, @Valid @RequestBody ResolveRequest request) {
        return currentActor.requireId()
                .flatMap(moderateur -> moderation.traiterSignalement(id, moderateur, request.action(), request.notes()))
                .then(get(id));
    }
}
