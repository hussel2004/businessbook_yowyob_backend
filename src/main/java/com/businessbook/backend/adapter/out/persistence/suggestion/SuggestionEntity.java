package com.businessbook.backend.adapter.out.persistence.suggestion;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the suggestion table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("suggestion")
public class SuggestionEntity implements org.springframework.data.domain.Persistable<UUID> {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    @Column("sender_name")
    private String senderName;

    @Column("sender_email")
    private String senderEmail;

    private String category;

    private String content;

    private String status;

    @Column("created_at")
    private Instant createdAt;

    @Transient
    @Builder.Default
    private boolean isNew = false;

    @Override
    public boolean isNew() {
        return isNew;
    }
}
