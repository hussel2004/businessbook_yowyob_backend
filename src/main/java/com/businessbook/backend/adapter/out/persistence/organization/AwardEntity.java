package com.businessbook.backend.adapter.out.persistence.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the organization_award table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("organization_award")
public class AwardEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    private String name;

    private Integer year;

    private String description;

    @Column("image_url")
    private String imageUrl;

    @Column("display_order")
    private Integer displayOrder;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    /** L'identifiant est choisi par l'application : sans ce drapeau, l'ajout serait pris pour une modification. */
    @Transient
    @Builder.Default
    private boolean isNew = false;

    @Override
    public boolean isNew() {
        return isNew;
    }
}
