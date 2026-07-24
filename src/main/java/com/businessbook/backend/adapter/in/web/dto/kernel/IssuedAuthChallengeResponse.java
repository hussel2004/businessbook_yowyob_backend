package com.businessbook.backend.adapter.in.web.dto.kernel;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Réponse partagée par plusieurs endpoints kernel qui émettent un challenge envoyé par email/SMS
 * (password-reset/issue, email-verification/request, email-verification/resend) — même forme
 * que le IssuedAuthChallengeResponse du kernel lui-même.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record IssuedAuthChallengeResponse(
        String deliveryMode,
        String challengeTokenPreview,
        Long expiresInSeconds
) {}
