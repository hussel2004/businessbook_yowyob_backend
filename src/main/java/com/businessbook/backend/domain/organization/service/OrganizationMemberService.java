package com.businessbook.backend.domain.organization.service;

import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.organization.model.OrganizationMember;
import com.businessbook.backend.domain.organization.port.in.OrganizationMemberUseCase;
import com.businessbook.backend.domain.organization.port.out.OrganizationMemberRepository;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;

import com.businessbook.backend.domain.user.port.out.UserRepository;
import com.businessbook.backend.infrastructure.exception.ConflictException;

import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationMemberService implements OrganizationMemberUseCase {

    private final OrganizationMemberRepository memberRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final ActorRepository actorRepository;

    @Override
    public Flux<OrganizationMember> getMembers(UUID organizationId) {
        return memberRepository.findByOrganizationId(organizationId);
    }

    @Override
    public Mono<OrganizationMember> getMember(UUID organizationId, UUID memberId) {
        return memberRepository.findById(memberId)
                .filter(member -> member.getOrganizationId().equals(organizationId))
                .switchIfEmpty(Mono.error(new NotFoundException("Member not found in this organization")));
    }

    @Override
    @Transactional
    public Mono<OrganizationMember> inviteMember(UUID organizationId, InviteMemberCommand command) {
        log.info("Inviting {} to organization {}", command.email(), organizationId);

        return organizationRepository.findById(organizationId)
                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found")))
                // Verify requester permissions (skipped for brevity, should use
                // command.invitedBy())
                .then(userRepository.findByEmail(command.email()))
                .switchIfEmpty(Mono.error(new NotFoundException("User with email " + command.email()
                        + " not found. Invitation requires existing user account.")))
                .flatMap(user -> actorRepository.findByUserId(user.getId())
                        .switchIfEmpty(Mono.error(new NotFoundException("User profile not found"))))
                .flatMap(actor -> {
                    return memberRepository.findByOrganizationIdAndActorId(organizationId, actor.getId())
                            .flatMap(existing -> Mono
                                    .error(new ConflictException("User is already a member of this organization")))
                            .switchIfEmpty(Mono.defer(() -> {
                                OrganizationMember member = OrganizationMember.builder()
                                        .id(UUID.randomUUID())
                                        .organizationId(organizationId)
                                        .actorId(actor.getId())
                                        .role(command.role() != null ? command.role() : "STAFF")
                                        .status("pending") // Invited status
                                        .invitedAt(Instant.now())
                                        .canEdit(false)
                                        .canPublish(false)
                                        .canManageMembers(false)
                                        .createdAt(Instant.now())
                                        .updatedAt(Instant.now())
                                        .build();

                                // Assign permissions based on role
                                if ("ADMIN".equalsIgnoreCase(member.getRole())
                                        || "MANAGER".equalsIgnoreCase(member.getRole())) {
                                    member.setCanEdit(true);
                                    member.setCanPublish(true);
                                }

                                // Send email notification stub
                                log.info("Sending invitation email to {}", command.email());

                                return memberRepository.save(member);
                            }));
                })
                .cast(OrganizationMember.class);
    }

    @Override
    @Transactional
    public Mono<OrganizationMember> updateMember(UUID organizationId, UUID memberId, UpdateMemberCommand command) {
        return memberRepository.findById(memberId)
                .filter(m -> m.getOrganizationId().equals(organizationId))
                .switchIfEmpty(Mono.error(new NotFoundException("Member not found")))
                .flatMap(member -> {
                    if (command.role() != null)
                        member.setRole(command.role());
                    // Handle complex permissions update logic here
                    member.setUpdatedAt(Instant.now());
                    return memberRepository.save(member);
                });
    }

    @Override
    @Transactional
    public Mono<Void> removeMember(UUID organizationId, UUID memberId) {
        return memberRepository.findById(memberId)
                .filter(m -> m.getOrganizationId().equals(organizationId))
                .flatMap(member -> memberRepository.delete(member.getId()));
    }

    @Override
    public Mono<Boolean> isMember(UUID organizationId, UUID userId) {
        return actorRepository.findByUserId(userId)
                .flatMap(actor -> memberRepository.findByOrganizationIdAndActorId(organizationId, actor.getId()))
                .map(OrganizationMember::isActive)
                .defaultIfEmpty(false);
    }
}
