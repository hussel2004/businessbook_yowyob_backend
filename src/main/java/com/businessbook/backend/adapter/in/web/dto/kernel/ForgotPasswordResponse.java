package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ForgotPasswordResponse(
        String principal,
        Long matchingAccountCount,
        String selectionToken,
        Long selectionTokenExpiresInSeconds,
        List<PasswordResetContext> contexts
) {}
