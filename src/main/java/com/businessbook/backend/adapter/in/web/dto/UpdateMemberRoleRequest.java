package com.businessbook.backend.adapter.in.web.dto;

import java.util.UUID;

public record UpdateMemberRoleRequest(
                String role,
                UUID agencyId) {
}
