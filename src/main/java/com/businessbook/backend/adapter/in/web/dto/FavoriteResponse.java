package com.businessbook.backend.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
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
public class FavoriteResponse {
    private UUID id;
    private String favoritableType;
    private UUID favoritableId;
    private String notes;
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant createdAt;
}
