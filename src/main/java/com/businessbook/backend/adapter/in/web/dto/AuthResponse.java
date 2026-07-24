package com.businessbook.backend.adapter.in.web.dto;

/**
 * Response DTO for authentication operations (login/register).
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresIn,
        UserInfoResponse user) {
    public static AuthResponse of(String accessToken, String refreshToken, long expiresIn, UserInfoResponse user) {
        return new AuthResponse(accessToken, refreshToken, expiresIn, user);
    }
}
