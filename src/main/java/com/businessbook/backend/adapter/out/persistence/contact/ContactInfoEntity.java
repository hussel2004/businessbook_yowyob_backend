package com.businessbook.backend.adapter.out.persistence.contact;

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
 * R2DBC entity for the contact_info table (polymorphic).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("contact_info")
public class ContactInfoEntity implements org.springframework.data.domain.Persistable<UUID> {

    @Id
    private UUID id;

    // Polymorphism
    @Column("contactable_type")
    private String contactableType;

    @Column("contactable_id")
    private UUID contactableId;

    // Contact details
    @Column("contact_type")
    private String contactType;

    private String label;
    private String value;

    // Flags
    @Column("is_primary")
    private Boolean isPrimary;

    @Column("is_public")
    private Boolean isPublic;

    @Column("is_verified")
    private Boolean isVerified;

    // Display
    @Column("display_order")
    private Integer displayOrder;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @org.springframework.data.annotation.Transient
    private boolean isNewEntity;

    @Override
    public boolean isNew() {
        return isNewEntity || id == null;
    }

    public void setNewEntity(boolean newEntity) {
        this.isNewEntity = newEntity;
    }
}
