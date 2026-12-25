package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.suggestion.model.Suggestion;
import com.businessbook.backend.domain.suggestion.port.in.SuggestionUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * REST controller for Suggestion operations.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Suggestions", description = "Suggestion management operations")
public class SuggestionController {

    private final SuggestionUseCase suggestionUseCase;
    private final Notifier notifier;

    // ---- Request / Response DTOs ----

    record CreateSuggestionRequest(
            @NotBlank String senderName,
            String senderEmail,
            String category,
            @NotBlank @Size(min = 10, max = 2000) String content
    ) {}

    @Data
    @Builder
    static class SuggestionResponse {
        private UUID id;
        private UUID organizationId;
        private String senderName;
        private String senderEmail;
        private String category;
        private String content;
        private String status;
        private Instant createdAt;
    }

    // ---- Endpoints ----

    @PostMapping("/organizations/{organizationId}/suggestions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a suggestion to an organization (public, no auth required)")
    public Mono<SuggestionResponse> createSuggestion(
            @PathVariable UUID organizationId,
            @Valid @RequestBody CreateSuggestionRequest request) {
        Suggestion suggestion = Suggestion.builder()
                .organizationId(organizationId)
                .senderName(request.senderName())
                .senderEmail(request.senderEmail())
                .category(request.category())
                .content(request.content())
                .build();
        return suggestionUseCase.createSuggestion(suggestion)
                .flatMap(saved -> notifier.entreprise(organizationId, "/suggestions", new Notifier.Message(
                        Notification.TYPE_SUGGESTION_RECEIVED, "Nouvelle suggestion de " + saved.getSenderName(),
                        null, "suggestion", saved.getId())).thenReturn(saved))
                .map(this::toResponse);
    }

    @GetMapping("/organizations/{organizationId}/suggestions")
    @Operation(summary = "List suggestions for an organization (owner only)")
    public Flux<SuggestionResponse> getSuggestions(
            @PathVariable UUID organizationId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return suggestionUseCase.getSuggestionsByOrganization(organizationId, status, page, size)
                .map(this::toResponse);
    }

    @GetMapping("/organizations/{organizationId}/suggestions/count")
    @Operation(summary = "Count new suggestions for an organization")
    public Mono<java.util.Map<String, Long>> countNewSuggestions(@PathVariable UUID organizationId) {
        return suggestionUseCase.countByOrganization(organizationId, Suggestion.STATUS_NEW)
                .map(count -> java.util.Collections.singletonMap("count", count));
    }

    @PostMapping("/suggestions/{id}/read")
    @Operation(summary = "Mark a suggestion as read")
    public Mono<SuggestionResponse> markAsRead(@PathVariable UUID id) {
        return suggestionUseCase.markAsRead(id)
                .map(this::toResponse);
    }

    @PostMapping("/suggestions/{id}/noted")
    @Operation(summary = "Mark a suggestion as noted (pris en compte)")
    public Mono<SuggestionResponse> markAsNoted(@PathVariable UUID id) {
        return suggestionUseCase.markAsNoted(id)
                .map(this::toResponse);
    }

    @PostMapping("/suggestions/{id}/done")
    @Operation(summary = "Mark a suggestion as done (traitée)")
    public Mono<SuggestionResponse> markAsDone(@PathVariable UUID id) {
        return suggestionUseCase.markAsDone(id)
                .map(this::toResponse);
    }

    @DeleteMapping("/suggestions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a suggestion")
    public Mono<Void> deleteSuggestion(@PathVariable UUID id) {
        return suggestionUseCase.deleteSuggestion(id);
    }

    private SuggestionResponse toResponse(Suggestion s) {
        return SuggestionResponse.builder()
                .id(s.getId())
                .organizationId(s.getOrganizationId())
                .senderName(s.getSenderName())
                .senderEmail(s.getSenderEmail())
                .category(s.getCategory())
                .content(s.getContent())
                .status(s.getStatus())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
