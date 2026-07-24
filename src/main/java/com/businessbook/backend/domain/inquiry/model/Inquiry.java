package com.businessbook.backend.domain.inquiry.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing an inquiry/message sent to an organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inquiry {

    private UUID id;
    private UUID organizationId;
    private UUID agencyId; // Optional

    // Sender (can be authenticated or guest)
    private UUID senderId; // null if guest
    private String senderName;
    private String senderEmail;
    private String senderPhone;

    // Message
    private String subject;
    private String message;
    private String inquiryType; // general, quote, appointment, complaint, other

    // Status
    private String status; // new, read, replied, closed, spam
    private Instant readAt;
    private Instant repliedAt;
    private String replyMessage;

    // Audit
    private Instant createdAt;

    // Constants
    public static final String TYPE_GENERAL = "general";
    public static final String TYPE_QUOTE = "quote";
    public static final String TYPE_APPOINTMENT = "appointment";
    public static final String TYPE_COMPLAINT = "complaint";
    public static final String TYPE_OTHER = "other";

    public static final String STATUS_NEW = "new";
    public static final String STATUS_READ = "read";
    public static final String STATUS_REPLIED = "replied";
    public static final String STATUS_CLOSED = "closed";
    public static final String STATUS_SPAM = "spam";

    public boolean isNew() {
        return STATUS_NEW.equals(status);
    }

    public boolean hasBeenReplied() {
        return repliedAt != null && replyMessage != null;
    }
}
