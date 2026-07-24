package com.businessbook.backend.adapter.out.persistence.review;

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
 * R2DBC entity for the quick_rating table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("quick_rating")
public class QuickRatingEntity {

    @Id
    private UUID id;

    @Column("ratable_type")
    private String ratableType;

    @Column("ratable_id")
    private UUID ratableId;

    @Column("actor_id")
    private UUID actorId;

    private Short rating;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
