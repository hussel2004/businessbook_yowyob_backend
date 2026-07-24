package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DiscoverContextsResponse(
        String selectionToken,
        Long expiresInSeconds,
        List<KernelContext> contexts
) {}
