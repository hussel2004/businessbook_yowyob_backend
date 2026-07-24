package com.businessbook.backend.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Standardized document format for YowYob Search integration.
 * Matches the contract defined in communication.service_yowyob.tex
 */
@Data
@Builder
public class SearchDocumentDTO {

    /**
     * Unique identifier for the document (prefixed with entity type)
     * Example: "org_9812abc-..."
     */
    private String id;

    /**
     * Entity type (e.g., "Organization", "Agency", "Service")
     */
    private String entity;

    /**
     * Short title for display in search results
     */
    private String title;

    /**
     * Textual description for full-text indexing
     */
    private String description;

    /**
     * Business-specific metadata
     * Contains flexible structure: category, location, contacts, etc.
     */
    private Map<String, Object> content;

    /**
     * Keywords/tags for improved search relevance
     */
    private List<String> tags;

    /**
     * Creation timestamp in ISO-8601 format
     */
    @JsonProperty("createdAt")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private Instant createdAt;

    /**
     * Last modification timestamp in ISO-8601 format
     */
    @JsonProperty("updatedAt")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private Instant updatedAt;
}
