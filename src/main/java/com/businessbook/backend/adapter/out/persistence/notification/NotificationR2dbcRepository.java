package com.businessbook.backend.adapter.out.persistence.notification;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Notification entities.
 */
@Repository
public interface NotificationR2dbcRepository extends R2dbcRepository<NotificationEntity, UUID> {

    @Query("SELECT * FROM notification WHERE recipient_id = :recipientId " +
            "AND (:unreadOnly = false OR is_read = false) " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<NotificationEntity> findByRecipientId(UUID recipientId, boolean unreadOnly, int offset, int limit);

    @Query("SELECT COUNT(*) FROM notification WHERE recipient_id = :recipientId AND is_read = false")
    Mono<Long> countUnreadByRecipientId(UUID recipientId);

    @Modifying
    @Query("UPDATE notification SET is_read = true, read_at = NOW() WHERE recipient_id = :recipientId AND is_read = false")
    Mono<Long> markAllAsReadByRecipientId(UUID recipientId);
}
