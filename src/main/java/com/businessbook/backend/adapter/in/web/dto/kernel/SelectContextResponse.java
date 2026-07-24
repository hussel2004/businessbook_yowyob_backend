package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SelectContextResponse(
        String selectedTenantId,
        String selectedOrganizationId,
        KernelSession session
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record KernelSession(
            String accessToken,
            Long expiresInSeconds
    ) {}
}
