package com.businessbook.backend.domain.notification.service;

import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.notification.port.out.NotificationRepository;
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
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Nested
    @DisplayName("createNotification")
    class CreateNotification {
        @Test
        @DisplayName("Should create notification properly")
        void create_success() {
            when(notificationRepository.save(any(Notification.class)))
                    .thenAnswer(i -> Mono.just(i.getArgument(0)));

            Notification input = Notification.builder()
                    .recipientId(UUID.randomUUID())
                    .type("TEST_TYPE")
                    .build();

            StepVerifier.create(notificationService.createNotification(input))
                    .expectNextMatches(n -> n.getId() != null &&
                            n.getCreatedAt() != null &&
                            !n.getIsRead())
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("sendNotification")
    class SendNotification {
        @Test
        @DisplayName("Should send notification and default to IN_APP channel")
        void send_defaultChannel() {
            when(notificationRepository.save(any(Notification.class)))
                    .thenAnswer(i -> Mono.just(i.getArgument(0)));

            Notification input = Notification.builder()
                    .recipientId(UUID.randomUUID())
                    .type("ALERT")
                    .build();

            StepVerifier.create(notificationService.sendNotification(input))
                    .expectNextMatches(n -> n.getChannel().equals(Notification.CHANNEL_IN_APP))
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("markAsRead")
    class MarkAsRead {
        @Test
        @DisplayName("Should mark notification as read")
        void markAsRead_success() {
            UUID id = UUID.randomUUID();
            Notification existing = Notification.builder().id(id).isRead(false).build();

            when(notificationRepository.findById(id)).thenReturn(Mono.just(existing));
            when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

            StepVerifier.create(notificationService.markAsRead(id))
                    .expectNextMatches(n -> n.getIsRead() && n.getReadAt() != null)
                    .verifyComplete();
        }
    }
}
