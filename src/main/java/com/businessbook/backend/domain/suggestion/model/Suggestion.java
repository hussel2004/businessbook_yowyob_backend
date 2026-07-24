package com.businessbook.backend.domain.suggestion.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a suggestion submitted by a visitor on an organization page.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Suggestion {

    private UUID id;
    private UUID organizationId;

    // Sender info (anonymous or identified)
    private String senderName;
    private String senderEmail;

    // Suggestion content
    private String category; // amelioration, produit, service, autre
    private String content;

    // Status lifecycle
    private String status; // new, read, noted, done

    // Audit
    private Instant createdAt;

    // Constants
    public static final String CATEGORY_AMELIORATION = "amelioration";
    public static final String CATEGORY_PRODUIT = "produit";
    public static final String CATEGORY_SERVICE = "service";
    public static final String CATEGORY_AUTRE = "autre";

    public static final String STATUS_NEW = "new";
    public static final String STATUS_READ = "read";
    public static final String STATUS_NOTED = "noted";
    public static final String STATUS_DONE = "done";

    public boolean isNew() {
        return STATUS_NEW.equals(status);
    }
}
