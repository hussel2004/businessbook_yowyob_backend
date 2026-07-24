package com.businessbook.backend.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

public record OrganizationMemberResponse(
                UUID id,
                UUID organizationId,
                UUID userId,
                UUID agencyId,
                String role,
                String status,
                String invitedEmail,
                Instant joinedAt,
                Instant invitedAt) {
}
