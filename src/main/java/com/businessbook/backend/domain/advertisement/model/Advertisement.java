package com.businessbook.backend.domain.advertisement.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Advertisement {
    private UUID id;
    private UUID organizationId;
    private String title;
    private String description;
    private String imageUrl;
    private String targetUrl;
    private AdType adType;
    private Instant startDate;
    private Instant endDate;
    private Boolean isActive;
    private Long impressions;
    private Long clicks;
    private Instant createdAt;
    private Instant updatedAt;

    public boolean isCurrentlyActive() {
        if (!Boolean.TRUE.equals(isActive))
            return false;
        Instant now = Instant.now();
        if (startDate != null && now.isBefore(startDate))
            return false;
        if (endDate != null && now.isAfter(endDate))
            return false;
        return true;
    }
}
