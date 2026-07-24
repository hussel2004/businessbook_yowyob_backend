package com.businessbook.backend.adapter.out.persistence.notification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for notification table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("notification")
public class NotificationEntity {

    @Id
    private UUID id;

    @Column("recipient_id")
    private UUID recipientId;

    private String type;
    private String title;
    private String body;

    @Column("action_url")
    private String actionUrl;

    @Column("reference_type")
    private String referenceType;

    @Column("reference_id")
    private UUID referenceId;

    private String channel;

    @Column("is_read")
    private Boolean isRead;

    @Column("read_at")
    private Instant readAt;

    @Column("sent_at")
    private Instant sentAt;

    @Column("created_at")
    private Instant createdAt;
}
