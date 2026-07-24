package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.NotBlank;

public record IssuePasswordResetRequest(
        @NotBlank String selectionToken,
        @NotBlank String contextId
) {}
