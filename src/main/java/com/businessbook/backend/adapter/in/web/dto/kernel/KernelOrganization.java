package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelOrganization(
        String id,
        String code,
        String displayName,
        String organizationType,
        String status
) {}
