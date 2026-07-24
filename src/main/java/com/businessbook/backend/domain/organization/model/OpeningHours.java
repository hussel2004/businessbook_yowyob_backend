package com.businessbook.backend.domain.organization.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.UUID;

/**
 * Domain model representing opening hours for an agency.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpeningHours {

    private UUID id;
    private UUID agencyId;

    // Day (0=Sunday, 1=Monday, ..., 6=Saturday)
    private Integer dayOfWeek;

    // Hours
    private LocalTime opensAt;
    private LocalTime closesAt;
    private Boolean isClosed;
    private Boolean is24h;

    // Second shift
    private LocalTime opensAt2;
    private LocalTime closesAt2;

    private String notes;

    /**
     * Check if this day is open.
     */
    public boolean isOpen() {
        return !Boolean.TRUE.equals(isClosed);
    }
}
