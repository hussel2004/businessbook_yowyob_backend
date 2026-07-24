package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PasswordResetContext(
        String contextId,
        String tenantId,
        String userId,
        String actorId,
        String username,
        String email
) {}
