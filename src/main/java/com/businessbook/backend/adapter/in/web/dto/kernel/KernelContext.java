package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KernelContext(
        String contextId,
        String tenantId,
        String userId,
        String actorId,
        List<KernelOrganization> organizations
) {}
