package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.NotBlank;

public record ConfirmEmailVerificationRequest(
        @NotBlank String verificationToken
) {}
