package com.businessbook.backend.domain.media.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a media file (image, video, document).
 * Uses polymorphic pattern to support attachments to various entities.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Media {

    private UUID id;

    // Polymorphic owner (organization, branch, post, review, actor)
    private String mediableType;
    private UUID mediableId;

    // File information
    private String fileUrl;
    private String fileName;
    private String fileType; // image, video, document, audio
    private String mimeType;
    private Long fileSizeBytes;

    // Generated variants
    private String thumbnailUrl;
    private String mediumUrl;

    // Metadata
    private String altText;
    private String caption;
    private Integer width;
    private Integer height;
    private Integer durationSeconds; // For video/audio

    // Display options
    private Integer displayOrder;
    private Boolean isCover;
    private Boolean isPublic;

    // Storage
    private String storageProvider; // local, s3, cloudinary
    private String storagePath;

    // Uploader
    private UUID uploadedBy;

    // Audit
    private Instant createdAt;
    private Instant deletedAt;

    // Constants
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VIDEO = "video";
    public static final String TYPE_DOCUMENT = "document";
    public static final String TYPE_AUDIO = "audio";

    public static final String MEDIABLE_ORGANIZATION = "organization";
    public static final String MEDIABLE_BRANCH = "branch";
    public static final String MEDIABLE_POST = "post";
    public static final String MEDIABLE_REVIEW = "review";
    public static final String MEDIABLE_ACTOR = "actor";
    public static final String MEDIABLE_GALLERY = "gallery";

    public boolean isImage() {
        return TYPE_IMAGE.equals(fileType);
    }

    public boolean isVideo() {
        return TYPE_VIDEO.equals(fileType);
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
