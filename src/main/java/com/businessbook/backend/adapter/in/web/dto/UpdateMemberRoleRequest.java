package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/** @param role ADMIN, MANAGER ou STAFF */
public record UpdateMemberRoleRequest(
        @NotBlank String role) {
}
