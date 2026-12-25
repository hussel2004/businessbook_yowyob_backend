package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.InviteMemberRequest;
import com.businessbook.backend.adapter.in.web.dto.UpdateMemberRoleRequest;
import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.application.team.TeamQueries;
import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase;
import com.businessbook.backend.domain.organization.port.in.OrganizationMemberUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Équipe d'une entreprise. Les droits sont vérifiés en amont par OrganizationAccessFilter. */
@RestController
@RequestMapping("/api/organizations/{organizationId}/members")
@RequiredArgsConstructor
@Tag(name = "Members", description = "Organization team")
public class OrganizationMemberController {

    private final OrganizationMemberUseCase memberUseCase;
    private final GetOrganizationUseCase organizations;
    private final TeamQueries teamQueries;
    private final Notifier notifier;

    @GetMapping
    @Operation(summary = "List members, owner first")
    public Flux<TeamQueries.Membre> getMembers(@PathVariable UUID organizationId) {
        return teamQueries.membres(organizationId);
    }

    @PostMapping("/invite")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Invite someone who already has an account")
    public Mono<TeamQueries.Membre> inviteMember(
            @PathVariable UUID organizationId,
            @Valid @RequestBody InviteMemberRequest request) {
        return organizations.getById(organizationId)
                .flatMap(org -> memberUseCase.inviteMember(organizationId, request.email(), request.role())
                        .flatMap(member -> notifier.acteur(member.getActorId(), "/organizations", new Notifier.Message(
                                        Notification.TYPE_MEMBER_INVITED,
                                        org.getLongName() + " vous invite à rejoindre son équipe",
                                        null, "organization_member", member.getId()))
                                .then(teamQueries.membre(organizationId, member.getId()))));
    }

    @PutMapping("/{memberId}")
    @Operation(summary = "Change a member's role")
    public Mono<TeamQueries.Membre> updateMember(
            @PathVariable UUID organizationId,
            @PathVariable UUID memberId,
            @Valid @RequestBody UpdateMemberRoleRequest request) {
        return memberUseCase.updateMember(organizationId, memberId, request.role())
                .then(teamQueries.membre(organizationId, memberId));
    }

    @DeleteMapping("/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a member or cancel an invitation")
    public Mono<Void> removeMember(
            @PathVariable UUID organizationId,
            @PathVariable UUID memberId) {
        return memberUseCase.removeMember(organizationId, memberId);
    }
}
