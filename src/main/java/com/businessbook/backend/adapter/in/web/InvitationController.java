package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.application.team.TeamQueries;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.organization.port.in.OrganizationMemberUseCase;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Invitations reçues par l'utilisateur connecté pour rejoindre l'équipe d'une entreprise. */
@RestController
@RequestMapping("/api/invitations")
@RequiredArgsConstructor
@Tag(name = "Members", description = "Organization team")
public class InvitationController {

    private final TeamQueries teamQueries;
    private final OrganizationMemberUseCase members;
    private final CurrentActor currentActor;
    private final Notifier notifier;

    @GetMapping
    @Operation(summary = "List the invitations I received")
    public Flux<TeamQueries.Invitation> list() {
        return currentActor.requireId().flatMapMany(teamQueries::invitations);
    }

    @PostMapping("/{id}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Join the team")
    public Mono<Void> accept(@PathVariable UUID id) {
        return currentActor.require()
                .flatMap(actor -> members.acceptInvitation(id, actor.getId())
                        .flatMap(member -> notifier.entreprise(member.getOrganizationId(), "/team", new Notifier.Message(
                                Notification.TYPE_MEMBER_JOINED,
                                (actor.getFullName() == null ? "Un nouveau membre" : actor.getFullName()) + " a rejoint l'équipe",
                                null, "organization_member", id))));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Decline an invitation")
    public Mono<Void> decline(@PathVariable UUID id) {
        return currentActor.requireId().flatMap(actorId -> members.declineInvitation(id, actorId));
    }
}
