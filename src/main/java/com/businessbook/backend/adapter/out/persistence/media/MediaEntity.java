package com.businessbook.backend.adapter.out.persistence.media;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Persistable;
import org.springframework.data.annotation.Transient;

/**
 * R2DBC entity for media table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("media")
public class MediaEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column("mediable_type")
    private String mediableType;

    @Column("mediable_id")
    private UUID mediableId;

    @Column("file_url")
    private String fileUrl;

    @Column("file_name")
    private String fileName;

    @Column("file_type")
    private String fileType;

    @Column("mime_type")
    private String mimeType;

    @Column("file_size_bytes")
    private Long fileSizeBytes;

    @Column("thumbnail_url")
    private String thumbnailUrl;

    @Column("medium_url")
    private String mediumUrl;

    @Column("alt_text")
    private String altText;

    private String caption;
    private Integer width;
    private Integer height;

    @Column("duration_seconds")
    private Integer durationSeconds;

    @Column("display_order")
    private Integer displayOrder;

    @Column("is_cover")
    private Boolean isCover;

    @Column("is_public")
    private Boolean isPublic;

    @Column("storage_provider")
    private String storageProvider;

    @Column("storage_path")
    private String storagePath;

    @Column("uploaded_by")
    private UUID uploadedBy;

    @Column("created_at")
    private Instant createdAt;

    @Column("deleted_at")
    private Instant deletedAt;

    @Transient
    @Builder.Default
    private boolean newRecord = false;

    @Override
    public boolean isNew() {
        return this.newRecord || this.id == null;
    }
}
