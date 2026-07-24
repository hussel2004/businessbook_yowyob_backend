package com.businessbook.backend.adapter.in.web.dto;

import java.time.LocalTime;
import java.util.UUID;

/**
 * Response DTO for opening hours.
 */
public record OpeningHoursResponse(
                UUID id,
                UUID agencyId,
                Integer dayOfWeek,
                LocalTime opensAt,
                LocalTime closesAt,
                Boolean isClosed,
                Boolean is24h,
                LocalTime opensAt2,
                LocalTime closesAt2,
                String notes) {
}
