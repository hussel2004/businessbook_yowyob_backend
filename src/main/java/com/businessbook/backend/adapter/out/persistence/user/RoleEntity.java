package com.businessbook.backend.adapter.out.persistence.user;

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
 * R2DBC entity for the role table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("\"role\"")
public class RoleEntity {

    @Id
    private UUID id;

    private String name;

    private String description;

    private String permissions;

    @Column("is_system")
    private Boolean isSystem;

    @Column("created_at")
    private Instant createdAt;
}
