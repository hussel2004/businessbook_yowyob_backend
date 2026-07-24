package com.businessbook.backend.adapter.out.persistence.inquiry;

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
 * R2DBC entity for inquiry table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("inquiry")
public class InquiryEntity implements org.springframework.data.domain.Persistable<UUID> {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    @Column("agency_id")
    private UUID agencyId;

    @Column("sender_id")
    private UUID senderId;

    @Column("sender_name")
    private String senderName;

    @Column("sender_email")
    private String senderEmail;

    @Column("sender_phone")
    private String senderPhone;

    private String subject;
    private String message;

    @Column("inquiry_type")
    private String inquiryType;

    private String status;

    @Column("read_at")
    private Instant readAt;

    @Column("replied_at")
    private Instant repliedAt;

    @Column("reply_message")
    private String replyMessage;

    @Column("created_at")
    private Instant createdAt;

    @org.springframework.data.annotation.Transient
    @Builder.Default
    private boolean isNew = false;

    @Override
    public boolean isNew() {
        return isNew; // controlled by persistence adapter
    }
}
