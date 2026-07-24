package com.businessbook.backend.domain.notification.port.in;

import com.businessbook.backend.domain.notification.model.Notification;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for Notification operations.
 */
public interface NotificationUseCase {

    Mono<Notification> createNotification(Notification notification);

    Mono<Notification> getNotificationById(UUID id);

    Flux<Notification> getNotificationsByRecipient(UUID recipientId, boolean unreadOnly, int page, int size);

    Mono<Long> countUnread(UUID recipientId);

    Mono<Notification> markAsRead(UUID id);

    Mono<Long> markAllAsRead(UUID recipientId);

    Mono<Void> deleteNotification(UUID id);

    /**
     * Send notification through configured channels (in-app, email, push).
     */
    Mono<Notification> sendNotification(Notification notification);
}
