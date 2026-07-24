package com.businessbook.backend.adapter.out.persistence.notification;

import com.businessbook.backend.domain.notification.model.Notification;
import com.businessbook.backend.domain.notification.port.out.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing NotificationRepository port.
 */
@Component
@RequiredArgsConstructor
public class NotificationPersistenceAdapter implements NotificationRepository {

    private final NotificationR2dbcRepository notificationR2dbcRepository;
    private final NotificationMapper notificationMapper;

    @Override
    public Mono<Notification> save(Notification notification) {
        return notificationR2dbcRepository.save(notificationMapper.toEntity(notification))
                .map(notificationMapper::toDomain);
    }

    @Override
    public Mono<Notification> findById(UUID id) {
        return notificationR2dbcRepository.findById(id)
                .map(notificationMapper::toDomain);
    }

    @Override
    public Flux<Notification> findByRecipientId(UUID recipientId, boolean unreadOnly, int offset, int limit) {
        return notificationR2dbcRepository.findByRecipientId(recipientId, unreadOnly, offset, limit)
                .map(notificationMapper::toDomain);
    }

    @Override
    public Mono<Long> countUnreadByRecipientId(UUID recipientId) {
        return notificationR2dbcRepository.countUnreadByRecipientId(recipientId);
    }

    @Override
    public Mono<Long> markAllAsReadByRecipientId(UUID recipientId) {
        return notificationR2dbcRepository.markAllAsReadByRecipientId(recipientId);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return notificationR2dbcRepository.deleteById(id);
    }
}
