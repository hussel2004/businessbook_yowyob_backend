package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.*;
import com.businessbook.backend.domain.organization.model.OrganizationMember;
import com.businessbook.backend.domain.organization.port.in.OrganizationMemberUseCase;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/organizations/{organizationId}/members")
@RequiredArgsConstructor
@Tag(name = "Organization Members", description = "Manage organization team members")
public class OrganizationMemberController {

    private final OrganizationMemberUseCase memberUseCase;
    private final SecurityContextUtils securityContextUtils;

    @GetMapping
    @Operation(summary = "List members")
    public Flux<OrganizationMemberResponse> getMembers(@PathVariable UUID organizationId) {
        return memberUseCase.getMembers(organizationId)
                .map(this::toResponse);
    }

    @PostMapping("/invite")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Invite member")
    public Mono<OrganizationMemberResponse> inviteMember(
            @PathVariable UUID organizationId,
            @RequestBody InviteMemberRequest request) {
        return securityContextUtils.getCurrentUserId()
                .flatMap(userId -> {
                    var command = new OrganizationMemberUseCase.InviteMemberCommand(
                            request.email(), request.role(), request.agencyId(), userId);
                    return memberUseCase.inviteMember(organizationId, command);
                })
                .map(this::toResponse);
    }

    @PutMapping("/{memberId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update member role")
    public Mono<OrganizationMemberResponse> updateMember(
            @PathVariable UUID organizationId,
            @PathVariable UUID memberId,
            @RequestBody UpdateMemberRoleRequest request) {
        return securityContextUtils.getCurrentUserId()
                .flatMap(userId -> {
                    var command = new OrganizationMemberUseCase.UpdateMemberCommand(
                            request.role(), request.agencyId(), userId);
                    return memberUseCase.updateMember(organizationId, memberId, command);
                })
                .map(this::toResponse);
    }

    @DeleteMapping("/{memberId}")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove member")
    public Mono<Void> removeMember(
            @PathVariable UUID organizationId,
            @PathVariable UUID memberId) {
        return memberUseCase.removeMember(organizationId, memberId);
    }

    private OrganizationMemberResponse toResponse(OrganizationMember member) {
        return new OrganizationMemberResponse(
                member.getId(),
                member.getOrganizationId(),
                null, // userId not directly available in member model, normally fetched via join
                null, // agencyId not in base member model? check if needed
                member.getRole(),
                member.getStatus(),
                null, // invitedEmail
                member.getJoinedAt(),
                member.getInvitedAt());
    }
}
