package com.businessbook.backend.adapter.in.web.dto.kernel;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * tenantId doit avoir été découvert au préalable via POST /api/auth/forgot-password (même
 * mécanisme de découverte de comptes par principal — voir ForgotPasswordResponse.contexts).
 */
public record ResendEmailVerificationRequest(
        @NotBlank @Email String email,
        @NotBlank String tenantId
) {}
