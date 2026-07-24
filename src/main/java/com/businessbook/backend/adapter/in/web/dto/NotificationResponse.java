package com.businessbook.backend.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for a notification.
 */
@Data
@Builder
public class NotificationResponse {

    private UUID id;
    private String type;
    private String title;
    private String body;
    private String actionUrl;
    private String referenceType;
    private UUID referenceId;
    private String channel;
    private Boolean isRead;
    private Instant readAt;
    private Instant createdAt;
}
