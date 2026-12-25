package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** @param role ADMIN, MANAGER ou STAFF */
public record InviteMemberRequest(
        @NotBlank @Email String email,
        @NotBlank String role) {
}
