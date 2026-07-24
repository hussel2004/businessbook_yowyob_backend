package com.businessbook.backend.adapter.out.persistence.category;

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
 * R2DBC entity for the business_category table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("business_category")
public class BusinessCategoryEntity {

    @Id
    private UUID id;

    @Column("parent_id")
    private UUID parentId;

    private String code;
    private String name;
    private String slug;
    private String description;

    // Visual
    private String icon;
    private String color;

    @Column("image_url")
    private String imageUrl;

    // Hierarchy
    private Integer level;
    private String path;

    // Display
    @Column("display_order")
    private Integer displayOrder;

    @Column("is_active")
    private Boolean isActive;

    @Column("is_featured")
    private Boolean isFeatured;

    // Stats
    @Column("organization_count")
    private Integer organizationCount;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
