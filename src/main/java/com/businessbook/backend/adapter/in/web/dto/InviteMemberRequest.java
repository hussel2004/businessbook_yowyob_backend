package com.businessbook.backend.adapter.in.web.dto;

import java.util.UUID;

public record InviteMemberRequest(
                String email,
                String role,
                UUID agencyId) {
}
