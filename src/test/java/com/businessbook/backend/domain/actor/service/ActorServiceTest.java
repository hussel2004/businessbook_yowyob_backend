package com.businessbook.backend.domain.actor.service;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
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

    @InjectMocks
    private ActorService actorService;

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
