package com.businessbook.backend.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * Paginated response wrapper for YowYob Search integration.
 * Matches the contract defined in communication.service_yowyob.tex
 */
@Data
@Builder
public class SearchDocumentPageResponse {

    /**
     * Service identifier (always "businessbook")
     */
    private String service;

    /**
     * Response generation timestamp in ISO-8601 format
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private Instant timestamp;

    /**
     * Pagination metadata
     */
    private PaginationInfo pagination;

    /**
     * Array of searchable documents
     */
    private List<SearchDocumentDTO> documents;

    /**
     * Pagination metadata
     */
    @Data
    @Builder
    public static class PaginationInfo {
        /**
         * Current page number (1-indexed)
         */
        private int page;

        /**
         * Number of items per page
         */
        private int size;

        /**
         * Total number of pages
         */
        @JsonProperty("totalPages")
        private int totalPages;

        /**
         * Total number of elements across all pages
         */
        @JsonProperty("totalElements")
        private long totalElements;
    }
}
