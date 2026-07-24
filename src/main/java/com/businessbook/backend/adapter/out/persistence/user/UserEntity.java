package com.businessbook.backend.adapter.out.persistence.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the user table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("\"user\"")
public class UserEntity {

    @Id
    private UUID id;

    private String email;

    @Column("account_type")
    private String accountType;

    @Column("password_hash")
    private String passwordHash;

    @Column("email_verified_at")
    private Instant emailVerifiedAt;

    @Column("phone_number")
    private String phoneNumber;

    @Column("phone_verified_at")
    private Instant phoneVerifiedAt;

    @Column("is_active")
    private Boolean isActive;

    @Column("is_super_admin")
    private Boolean isSuperAdmin;

    @Column("failed_login_attempts")
    private Integer failedLoginAttempts;

    @Column("locked_until")
    private Instant lockedUntil;

    @Column("last_login_at")
    private Instant lastLoginAt;

    @Column("last_login_ip")
    private String lastLoginIp;

    @Column("password_reset_token")
    private String passwordResetToken;

    @Column("password_reset_expires_at")
    private Instant passwordResetExpiresAt;

    @Column("email_verification_token")
    private String emailVerificationToken;

    @Column("oauth_provider")
    private String oauthProvider;

    @Column("oauth_id")
    private String oauthId;

    @Column("oauth_access_token")
    private String oauthAccessToken;

    @Column("oauth_refresh_token")
    private String oauthRefreshToken;

    @Column("oauth_expires_at")
    private Instant oauthExpiresAt;

    @Column("is_suspended")
    private Boolean isSuspended;

    @Column("suspended_at")
    private Instant suspendedAt;

    @Column("suspended_by")
    private UUID suspendedBy;

    @Column("suspension_reason")
    private String suspensionReason;

    @Column("suspension_expires_at")
    private Instant suspensionExpiresAt;

    @Column("is_banned")
    private Boolean isBanned;

    @Column("banned_at")
    private Instant bannedAt;

    @Column("banned_by")
    private UUID bannedBy;

    @Column("ban_reason")
    private String banReason;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Column("deleted_at")
    private Instant deletedAt;
}
