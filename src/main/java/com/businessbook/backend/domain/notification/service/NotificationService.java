package com.businessbook.backend.domain.notification.service;

import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.notification.port.in.NotificationUseCase;
import com.businessbook.backend.domain.notification.port.out.NotificationRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for Notification operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService implements NotificationUseCase {

    private final NotificationRepository notificationRepository;

    @Override
    public Mono<Notification> createNotification(Notification notification) {
        log.info("Creating notification for recipient: {}", notification.getRecipientId());
        notification.setId(UUID.randomUUID());
        notification.setCreatedAt(Instant.now());
        notification.setIsRead(false);
        return notificationRepository.save(notification);
    }

    @Override
    public Mono<Notification> getNotificationById(UUID id) {
        return notificationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Notification not found: " + id)));
    }

    @Override
    public Flux<Notification> getNotificationsByRecipient(UUID recipientId, boolean unreadOnly, int page, int size) {
        int offset = page * size;
        return notificationRepository.findByRecipientId(recipientId, unreadOnly, offset, size);
    }

    @Override
    public Mono<Long> countUnread(UUID recipientId) {
        return notificationRepository.countUnreadByRecipientId(recipientId);
    }

    @Override
    public Mono<Notification> markAsRead(UUID id) {
        return notificationRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Notification not found: " + id)))
                .flatMap(notification -> {
                    notification.setIsRead(true);
                    notification.setReadAt(Instant.now());
                    return notificationRepository.save(notification);
                });
    }

    @Override
    public Mono<Long> markAllAsRead(UUID recipientId) {
        return notificationRepository.markAllAsReadByRecipientId(recipientId);
    }

    @Override
    public Mono<Void> deleteNotification(UUID id) {
        return notificationRepository.deleteById(id);
    }

    @Override
    public Mono<Notification> sendNotification(Notification notification) {
        // Set channel to in_app by default if not specified
        if (notification.getChannel() == null) {
            notification.setChannel(Notification.CHANNEL_IN_APP);
        }

        return createNotification(notification)
                .doOnNext(saved -> {
                    // In a real implementation, this would trigger email/push notifications
                    // based on user preferences and notification channel
                    log.info("Notification sent: {} to recipient {}",
                            saved.getType(), saved.getRecipientId());
                });
    }
}
