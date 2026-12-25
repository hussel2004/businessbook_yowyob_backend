package com.businessbook.backend.domain.actor.service;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.actor.port.out.KernelActorSyncPort;
import com.businessbook.backend.domain.user.model.AccountType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActorServiceTest {

    @Mock
    private ActorRepository actorRepository;

    @Mock
    private KernelActorSyncPort kernelSyncPort;

    @InjectMocks
    private ActorService actorService;

    @Test
    @DisplayName("la première connexion reprend le nom et le type de compte choisis à l'inscription")
    void premiereConnexion() {
        UUID userId = UUID.randomUUID();
        Actor actor = Actor.builder().id(UUID.randomUUID()).userId(userId).accountType(AccountType.VISITOR)
                .kernelBusinessActorId(UUID.randomUUID()).build();
        when(actorRepository.findByUserId(userId)).thenReturn(Mono.just(actor));
        when(actorRepository.save(any(Actor.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(kernelSyncPort.currentAccount()).thenReturn(Mono.just(new KernelActorSyncPort.KernelAccount("awa@exemple.cm", "awa")));
        when(kernelSyncPort.relaxTenantApprovalRequirements()).thenReturn(Mono.empty());
        when(actorRepository.takeSignUp("awa@exemple.cm"))
                .thenReturn(Mono.just(new ActorRepository.SignUp("Awa", "Ngono", null, true)));

        StepVerifier.create(actorService.getOrCreateActor(userId))
                .expectNextMatches(a -> a.getAccountType() == AccountType.BUSINESS && "Awa".equals(a.getFirstName())
                        && "awa".equals(a.getDisplayName()))
                .verifyComplete();
    }

    @Nested
    @DisplayName("updateMyProfile")
    class UpdateMyProfile {
        @Test
        @DisplayName("Should update allowed fields")
        void update_success() {
            UUID userId = UUID.randomUUID();
            Actor existing = Actor.builder().id(UUID.randomUUID()).userId(userId).displayName("Old").build();

            when(actorRepository.findByUserId(userId)).thenReturn(Mono.just(existing));
            when(actorRepository.save(any(Actor.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

            Actor update = Actor.builder().displayName("New Name").build();

            StepVerifier.create(actorService.updateMyProfile(userId, update))
                    .expectNextMatches(a -> a.getDisplayName().equals("New Name"))
                    .verifyComplete();
        }
    }
}
