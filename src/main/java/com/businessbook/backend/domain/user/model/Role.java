package com.businessbook.backend.domain.user.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a role in the system.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role {

    private UUID id;
    private String name;
    private String description;
    private String permissions;
    private Boolean isSystem;
    private Instant createdAt;

    // Common role names
    public static final String USER = "user";
    public static final String VISITOR = "visitor";
    public static final String BUSINESS_OWNER = "business_owner";
    public static final String ADMIN = "admin";
    public static final String SUPER_ADMIN = "super_admin";
}
