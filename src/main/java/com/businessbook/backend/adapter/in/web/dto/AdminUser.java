package com.businessbook.backend.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;
import lombok.extern.jackson.Jacksonized;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@Jacksonized
public class AdminUser {
    private UUID id;
    private String email;
    private String name;
    private String role;
    private boolean isActive;
    private boolean isSuspended;
    private boolean emailVerified;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant lastLoginAt;

    private int organizationCount;
    private int reviewCount;
}
