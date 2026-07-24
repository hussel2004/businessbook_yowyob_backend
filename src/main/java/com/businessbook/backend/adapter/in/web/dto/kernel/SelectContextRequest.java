package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.NotBlank;

public record SelectContextRequest(
        @NotBlank String selectionToken,
        @NotBlank String contextId,
        String organizationId
) {}
