package com.businessbook.backend.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for media.
 */
@Data
@Builder
public class MediaResponse {

    private UUID id;
    private String mediableType;
    private UUID mediableId;
    private String fileUrl;
    private String fileName;
    private String fileType;
    private String mimeType;
    private Long fileSizeBytes;
    private String thumbnailUrl;
    private String mediumUrl;
    private String altText;
    private String caption;
    private Integer width;
    private Integer height;
    private Integer durationSeconds;
    private Integer displayOrder;
    private Boolean isCover;
    private Boolean isPublic;
    private Instant createdAt;
}
