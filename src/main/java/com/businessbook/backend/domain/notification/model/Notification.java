package com.businessbook.backend.domain.notification.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a notification sent to a user.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    private UUID id;
    private UUID recipientId;

    // Notification content
    private String type; // review_received, promotion_active, inquiry_received, etc.
    private String title;
    private String body;
    private String actionUrl;

    // Reference to related entity
    private String referenceType; // review, promotion, inquiry, organization
    private UUID referenceId;

    // Delivery
    private String channel; // in_app, email, push
    private Boolean isRead;
    private Instant readAt;
    private Instant sentAt;

    // Audit
    private Instant createdAt;

    // Constants
    public static final String TYPE_REVIEW_RECEIVED = "review_received";
    public static final String TYPE_REVIEW_RESPONSE = "review_response";
    public static final String TYPE_PROMOTION_ACTIVE = "promotion_active";
    public static final String TYPE_INQUIRY_RECEIVED = "inquiry_received";
    public static final String TYPE_INQUIRY_REPLIED = "inquiry_replied";
    public static final String TYPE_VERIFICATION_APPROVED = "verification_approved";
    public static final String TYPE_VERIFICATION_REJECTED = "verification_rejected";
    public static final String TYPE_MEMBER_INVITED = "member_invited";
    public static final String TYPE_MEMBER_JOINED = "member_joined";
    public static final String TYPE_POST_PUBLISHED = "post_published";
    public static final String TYPE_SUGGESTION_RECEIVED = "suggestion_received";
    public static final String TYPE_ORGANIZATION_STATUS = "organization_status";
    public static final String TYPE_REVIEW_MODERATED = "review_moderated";
    public static final String TYPE_ORDER_RECEIVED = "order_received";
    public static final String TYPE_ORDER_STATUS = "order_status";

    public static final String CHANNEL_IN_APP = "in_app";
    public static final String CHANNEL_EMAIL = "email";
    public static final String CHANNEL_PUSH = "push";

    public boolean isUnread() {
        return !Boolean.TRUE.equals(isRead);
    }
}
