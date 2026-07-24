package com.businessbook.backend.domain.user.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a user in the system.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    private UUID id;
    private String email;
    private String passwordHash;

    // Verification
    private Instant emailVerifiedAt;
    private String phoneNumber;
    private Instant phoneVerifiedAt;

    // Account
    private AccountType accountType;

    // Status
    private Boolean isActive;
    private Boolean isSuperAdmin;

    // Security
    private Integer failedLoginAttempts;
    private Instant lockedUntil;
    private Instant lastLoginAt;
    private String lastLoginIp;

    // Tokens
    private String passwordResetToken;
    private Instant passwordResetExpiresAt;
    private String emailVerificationToken;

    // OAuth
    private String oauthProvider;
    private String oauthId;
    private String oauthAccessToken;
    private String oauthRefreshToken;
    private Instant oauthExpiresAt;

    // Moderation
    private Boolean isSuspended;
    private Instant suspendedAt;
    private UUID suspendedBy;
    private String suspensionReason;
    private Instant suspensionExpiresAt;
    private Boolean isBanned;
    private Instant bannedAt;
    private UUID bannedBy;
    private String banReason;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    /**
     * Check if the user account is currently locked.
     */
    public boolean isLocked() {
        return lockedUntil != null && Instant.now().isBefore(lockedUntil);
    }

    /**
     * Check if the user can login (not banned, not suspended, is active).
     */
    public boolean canLogin() {
        if (Boolean.TRUE.equals(isBanned)) {
            return false;
        }
        if (Boolean.TRUE.equals(isSuspended) &&
                (suspensionExpiresAt == null || Instant.now().isBefore(suspensionExpiresAt))) {
            return false;
        }
        return Boolean.TRUE.equals(isActive);
    }

    /**
     * Check if user's email is verified.
     */
    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public Boolean getIsSuperAdmin() {
        return isSuperAdmin;
    }
}
