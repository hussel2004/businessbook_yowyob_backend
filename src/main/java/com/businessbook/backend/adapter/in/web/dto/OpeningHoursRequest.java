package com.businessbook.backend.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/**
 * Request DTO for setting opening hours.
 */
public record OpeningHoursRequest(
                @NotNull(message = "Day of week is required") @Min(value = 1, message = "Day of week must be between 1 and 7") @Max(value = 7, message = "Day of week must be between 1 and 7") Integer dayOfWeek,

                @JsonFormat(pattern = "HH:mm") LocalTime opensAt,

                @JsonFormat(pattern = "HH:mm") LocalTime closesAt,

                Boolean isClosed,

                Boolean is24h,

                @JsonFormat(pattern = "HH:mm") LocalTime opensAt2,

                @JsonFormat(pattern = "HH:mm") LocalTime closesAt2,

                String notes) {
}
