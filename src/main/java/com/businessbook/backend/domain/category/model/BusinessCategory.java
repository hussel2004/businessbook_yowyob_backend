package com.businessbook.backend.domain.category.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a business category.
 * Supports hierarchical structure with parent-child relationships.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusinessCategory {

    private UUID id;
    private UUID parentId;

    // Identity
    private String code;
    private String name;
    private String slug;
    private String description;

    // Visual
    private String icon;
    private String color;
    private String imageUrl;

    // Hierarchy
    private Integer level;
    private String path;

    // Display
    private Integer displayOrder;
    private Boolean isActive;
    private Boolean isFeatured;

    // Stats
    private Integer organizationCount;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Check if this is a root category.
     */
    public boolean isRoot() {
        return parentId == null;
    }

    /**
     * Check if this category has children.
     */
    public boolean hasChildren() {
        return path != null && !path.isEmpty();
    }
}
