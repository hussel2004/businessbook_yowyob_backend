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
 * R2DBC entity for the review_response table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("review_response")
public class ReviewResponseEntity {

    @Id
    private UUID id;

    @Column("review_id")
    private UUID reviewId;

    @Column("author_id")
    private UUID authorId;

    private String content;
    private String status;

    @Column("is_edited")
    private Boolean isEdited;

    @Column("edited_at")
    private Instant editedAt;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
