package com.businessbook.backend.domain.favorite.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class Favorite {
    private UUID id;
    private UUID actorId;
    private String favoritableType;
    private UUID favoritableId;
    private String notes;
    private Instant createdAt;
}
