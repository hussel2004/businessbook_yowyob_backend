package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * Request DTO for uploading media.
 */
@Data
public class UploadMediaRequest {

    @NotBlank(message = "Mediable type is required")
    private String mediableType;

    @NotNull(message = "Mediable ID is required")
    private UUID mediableId;

    @NotBlank(message = "File URL is required")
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
    private Boolean isCover;
    private Boolean isPublic;
}
