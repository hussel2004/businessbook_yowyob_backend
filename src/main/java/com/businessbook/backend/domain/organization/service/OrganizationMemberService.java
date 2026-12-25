package com.businessbook.backend.domain.organization.service;

import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.organization.model.OrganizationMember;
import com.businessbook.backend.domain.organization.port.in.OrganizationMemberUseCase;
import com.businessbook.backend.domain.organization.port.out.OrganizationMemberRepository;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.infrastructure.exception.ConflictException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for organization member management.
 */
@Service
@RequiredArgsConstructor
public class OrganizationMemberService implements OrganizationMemberUseCase {

    private static final Set<String> ROLES = Set.of("ADMIN", "MANAGER", "STAFF");

    private final OrganizationMemberRepository memberRepository;
    private final OrganizationRepository organizationRepository;
    private final ActorRepository actorRepository;

    @Override
    public Mono<OrganizationMember> inviteMember(UUID organizationId, String email, String role) {
        return Mono.zip(
                        organizationRepository.findById(organizationId)
                                .switchIfEmpty(Mono.error(new NotFoundException("Organization not found"))),
                        actorRepository.findByEmail(email)
                                .switchIfEmpty(Mono.error(new NotFoundException("Personne n'utilise l'adresse " + email
                                        + " sur Business Book. Demandez à cette personne de s'inscrire et de se connecter"
                                        + " une première fois, puis invitez-la."))))
                .flatMap(r -> {
                    UUID actorId = r.getT2().getId();
                    if (actorId.equals(r.getT1().getOwnerId())) {
                        return Mono.error(new ConflictException("Cette personne est propriétaire de l'entreprise"));
                    }
                    return memberRepository.existsByOrganizationIdAndActorId(organizationId, actorId)
                            .flatMap(existe -> existe
                                    ? Mono.error(new ConflictException("Cette personne est déjà membre ou invitée"))
                                    : memberRepository.save(attribuer(OrganizationMember.builder()
                                            .id(UUID.randomUUID())
                                            .organizationId(organizationId)
                                            .actorId(actorId)
                                            .status("pending")
                                            .invitedAt(Instant.now())
                                            .createdAt(Instant.now())
                                            .build(), role)));
                });
    }

    @Override
    public Mono<OrganizationMember> updateMember(UUID organizationId, UUID memberId, String role) {
        return membre(organizationId, memberId).flatMap(member -> memberRepository.save(attribuer(member, role)));
    }

    @Override
    public Mono<Void> removeMember(UUID organizationId, UUID memberId) {
        return membre(organizationId, memberId).flatMap(member -> memberRepository.delete(member.getId()));
    }

    @Override
    public Mono<OrganizationMember> acceptInvitation(UUID memberId, UUID actorId) {
        return invitation(memberId, actorId).flatMap(member -> {
            member.setStatus("active");
            member.setJoinedAt(Instant.now());
            return memberRepository.save(member);
        });
    }

    @Override
    public Mono<Void> declineInvitation(UUID memberId, UUID actorId) {
        return invitation(memberId, actorId).flatMap(member -> memberRepository.delete(member.getId()));
    }

    private Mono<OrganizationMember> membre(UUID organizationId, UUID memberId) {
        return memberRepository.findById(memberId)
                .filter(member -> organizationId.equals(member.getOrganizationId()))
                .switchIfEmpty(Mono.error(new NotFoundException("Member not found in this organization")));
    }

    private Mono<OrganizationMember> invitation(UUID memberId, UUID actorId) {
        return memberRepository.findById(memberId)
                .filter(member -> actorId.equals(member.getActorId()) && "pending".equals(member.getStatus()))
                .switchIfEmpty(Mono.error(new NotFoundException("Invitation introuvable ou déjà traitée")));
    }

    /** Les droits découlent toujours du rôle : changer l'un change l'autre. */
    private static OrganizationMember attribuer(OrganizationMember member, String role) {
        String choisi = role.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(choisi)) {
            throw new ValidationException("Rôle inconnu : " + role + " (ADMIN, MANAGER ou STAFF)");
        }
        boolean gere = !"STAFF".equals(choisi);
        member.setRole(choisi);
        member.setCanEdit(gere);
        member.setCanPublish(gere);
        member.setCanManageMembers("ADMIN".equals(choisi));
        member.setUpdatedAt(Instant.now());
        return member;
    }
}
