package com.businessbook.backend.domain.notification.port.out;

import com.businessbook.backend.domain.notification.model.Notification;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for Notification persistence.
 */
public interface NotificationRepository {

    Mono<Notification> save(Notification notification);

    Mono<Notification> findById(UUID id);

    Flux<Notification> findByRecipientId(UUID recipientId, boolean unreadOnly, int offset, int limit);

    Mono<Long> countUnreadByRecipientId(UUID recipientId);

    Mono<Long> markAllAsReadByRecipientId(UUID recipientId);

    Mono<Void> deleteById(UUID id);
}
